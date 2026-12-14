package com.smartexpense.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;
import com.google.firebase.firestore.PersistentCacheSettings;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.smartexpense.database.AppDatabase;
import com.smartexpense.database.CategoryBudgetDao;
import com.smartexpense.database.ExpenseDao;
import com.smartexpense.database.IncomeDao;
import com.smartexpense.database.SyncQueueDao;
import com.smartexpense.models.AdminDashboardMetrics;
import com.smartexpense.models.CategoryBudget;
import com.smartexpense.models.Expense;
import com.smartexpense.models.Income;
import com.smartexpense.models.SyncQueueItem;
import com.smartexpense.models.UserProfile;
import com.smartexpense.utils.PreferenceManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

/**
 * Handles Firebase Authentication, Cloud Firestore synchronization, User Profile management,
 * and Admin Custom-Claim verified operations.
 */
public class FirebaseSyncManager {

    private static final String TAG = "FirebaseSyncManager";
    private static volatile FirebaseSyncManager INSTANCE;

    public interface AuthCallback {
        void onSuccess(UserProfile profile);
        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess(String message);
        void onError(String message);
    }

    public interface AdminClaimCallback {
        void onResult(boolean isAdmin, String message);
    }

    public interface DataCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public static final String OTP_PURPOSE_REGISTER = "register";
    public static final String OTP_PURPOSE_LOGIN = "login";
    public static final String OTP_PURPOSE_FORGOT_PASSWORD = "forgot_password";

    private final Context context;
    private final AppDatabase database;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private boolean firestoreConfigured = false;

    public static synchronized FirebaseSyncManager getInstance(Context context) {
        if (INSTANCE == null) {
            INSTANCE = new FirebaseSyncManager(context.getApplicationContext());
        }
        return INSTANCE;
    }

    private FirebaseSyncManager(Context context) {
        this.context = context;
        this.database = AppDatabase.getInstance(context);
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
        configureFirestoreOfflinePersistence();
    }

    private void configureFirestoreOfflinePersistence() {
        if (firestoreConfigured || !isFirebaseAvailable()) return;
        try {
            FirebaseFirestore firestore = FirebaseFirestore.getInstance();
            FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build();
            firestore.setFirestoreSettings(settings);
            firestoreConfigured = true;
        } catch (Exception e) {
            // Firestore already initialized; ignore safely
            firestoreConfigured = true;
        }
    }

    public boolean isFirebaseAvailable() {
        try {
            return !FirebaseApp.getApps(context).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isOnline() {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network network = cm.getActiveNetwork();
            if (network == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(network);
            return caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        } catch (Exception e) {
            return false;
        }
    }

    public FirebaseUser getCurrentUser() {
        if (!isFirebaseAvailable()) return null;
        try {
            return FirebaseAuth.getInstance().getCurrentUser();
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isUserSignedIn() {
        return getCurrentUser() != null;
    }

    public String getCurrentUserId() {
        FirebaseUser user = getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    // ==================== AUTHENTICATION & REGISTRATION ====================

    public void registerUserWithEmail(String fullName, String email, String password,
                                      String mobileNumber, double monthlyIncome,
                                      double monthlyBudget, String occupation,
                                      AuthCallback callback) {
        if (!isFirebaseAvailable()) {
            postError(callback, "Firebase is not configured. Add app/google-services.json first.");
            return;
        }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        postError(callback, mapAuthException(task.getException(), "Registration failed."));
                        return;
                    }
                    AuthResult authResult = task.getResult();
                    FirebaseUser firebaseUser = authResult != null ? authResult.getUser() : auth.getCurrentUser();
                    if (firebaseUser == null) {
                        postError(callback, "Unable to retrieve newly created user.");
                        return;
                    }

                    UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                            .setDisplayName(fullName.trim())
                            .build();
                    firebaseUser.updateProfile(profileUpdates);

                    String uid = firebaseUser.getUid();
                    UserProfile userProfile = new UserProfile(
                            uid,
                            fullName.trim(),
                            email.trim(),
                            mobileNumber != null ? mobileNumber.trim() : "",
                            monthlyIncome,
                            monthlyBudget,
                            occupation
                    );

                    saveNewUserProfileToFirestore(userProfile, new AuthCallback() {
                        @Override
                        public void onSuccess(UserProfile profile) {
                            new PreferenceManager(context).saveUserProfile(profile);
                            postSuccess(callback, profile);
                        }

                        @Override
                        public void onError(String message) {
                            // Even if offline right after account creation, save locally and allow entry
                            new PreferenceManager(context).saveUserProfile(userProfile);
                            postError(callback, message);
                        }
                    });
                });
    }

    private void saveNewUserProfileToFirestore(UserProfile profile, AuthCallback callback) {
        configureFirestoreOfflinePersistence();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        Map<String, Object> data = new HashMap<>();
        data.put("uid", profile.getUid());
        data.put("fullName", profile.getFullName());
        data.put("email", profile.getEmail());
        data.put("mobileNumber", profile.getMobileNumber() != null ? profile.getMobileNumber() : "");
        data.put("monthlyIncome", profile.getMonthlyIncome());
        data.put("monthlyBudget", profile.getMonthlyBudget());
        data.put("occupation", profile.getOccupation());
        data.put("role", UserProfile.ROLE_USER);
        data.put("accountStatus", UserProfile.STATUS_ACTIVE);
        data.put("createdAt", profile.getCreatedAt());
        data.put("updatedAt", profile.getUpdatedAt());
        data.put("lastActiveAt", profile.getLastActiveAt());

        firestore.collection("users")
                .document(profile.getUid())
                .set(data)
                .addOnSuccessListener(unused -> postSuccess(callback, profile))
                .addOnFailureListener(e -> postError(callback, "Account created, but failed to save profile: " + e.getMessage()));
    }

    public void loginWithEmail(String email, String password, AuthCallback callback) {
        if (!isFirebaseAvailable()) {
            postError(callback, "Firebase is not configured. Add app/google-services.json first.");
            return;
        }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        postError(callback, mapAuthException(task.getException(), "Sign in failed."));
                        return;
                    }
                    FirebaseUser user = auth.getCurrentUser();
                    if (user == null) {
                        postError(callback, "Authentication failed.");
                        return;
                    }
                    fetchAndApplyUserProfile(user, callback);
                });
    }

    public void fetchAndApplyUserProfile(FirebaseUser user, AuthCallback callback) {
        if (user == null) {
            postError(callback, "User is not signed in.");
            return;
        }
        configureFirestoreOfflinePersistence();
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        String uid = user.getUid();

        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(snapshot -> {
                    UserProfile profile;
                    if (snapshot.exists()) {
                        profile = documentToUserProfile(snapshot);
                        if (profile.isDisabled()) {
                            FirebaseAuth.getInstance().signOut();
                            new PreferenceManager(context).clearUserSession();
                            postError(callback, "This account has been disabled by an administrator.");
                            return;
                        }
                        // Update lastActiveAt quietly
                        Map<String, Object> activeUpdate = new HashMap<>();
                        activeUpdate.put("lastActiveAt", System.currentTimeMillis());
                        firestore.collection("users").document(uid).set(activeUpdate, SetOptions.merge());
                    } else {
                        // Fallback profile if user was created outside registration screen (e.g. Google Sign-In)
                        profile = new UserProfile(
                                uid,
                                user.getDisplayName() != null ? user.getDisplayName() : "Smart Expense User",
                                user.getEmail() != null ? user.getEmail() : "",
                                "",
                                0.0,
                                new PreferenceManager(context).getMonthlyBudget(),
                                "Other"
                        );
                        saveNewUserProfileToFirestore(profile, new AuthCallback() {
                            @Override
                            public void onSuccess(UserProfile saved) {}
                            @Override
                            public void onError(String message) {}
                        });
                    }

                    new PreferenceManager(context).saveUserProfile(profile);
                    postSuccess(callback, profile);
                })
                .addOnFailureListener(e -> {
                    // Offline fallback: preserve existing cached UID if same user
                    PreferenceManager prefs = new PreferenceManager(context);
                    if (uid.equals(prefs.getActiveUserId())) {
                        UserProfile cached = new UserProfile(
                                uid,
                                prefs.getUserFullName(),
                                user.getEmail() != null ? user.getEmail() : prefs.getUserEmail(),
                                prefs.getUserMobile(),
                                prefs.getMonthlyIncome(),
                                prefs.getMonthlyBudget(),
                                prefs.getUserOccupation()
                        );
                        postSuccess(callback, cached);
                    } else {
                        prefs.setActiveUserId(uid);
                        UserProfile fallback = new UserProfile(
                                uid,
                                user.getDisplayName() != null ? user.getDisplayName() : "User",
                                user.getEmail() != null ? user.getEmail() : "",
                                "",
                                0.0,
                                prefs.getMonthlyBudget(),
                                "Other"
                        );
                        prefs.saveUserProfile(fallback);
                        postSuccess(callback, fallback);
                    }
                });
    }

    public void updateUserProfile(String fullName, String mobileNumber, String occupation,
                                  double monthlyIncome, double monthlyBudget, AuthCallback callback) {
        FirebaseUser user = getCurrentUser();
        if (!isFirebaseAvailable() || user == null) {
            postError(callback, "You must be signed in to update your profile.");
            return;
        }
        String uid = user.getUid();
        long now = System.currentTimeMillis();

        PreferenceManager prefs = new PreferenceManager(context);
        UserProfile updated = new UserProfile(
                uid,
                fullName.trim(),
                user.getEmail() != null ? user.getEmail() : prefs.getUserEmail(),
                mobileNumber != null ? mobileNumber.trim() : "",
                monthlyIncome,
                monthlyBudget,
                occupation
        );
        updated.setUpdatedAt(now);
        updated.setLastActiveAt(now);
        prefs.saveUserProfile(updated);

        UserProfileChangeRequest req = new UserProfileChangeRequest.Builder()
                .setDisplayName(fullName.trim())
                .build();
        user.updateProfile(req);

        Map<String, Object> map = new HashMap<>();
        map.put("fullName", updated.getFullName());
        map.put("mobileNumber", updated.getMobileNumber());
        map.put("occupation", updated.getOccupation());
        map.put("monthlyIncome", updated.getMonthlyIncome());
        map.put("monthlyBudget", updated.getMonthlyBudget());
        map.put("updatedAt", now);
        map.put("lastActiveAt", now);

        FirebaseFirestore.getInstance().collection("users").document(uid)
                .set(map, SetOptions.merge())
                .addOnSuccessListener(unused -> postSuccess(callback, updated))
                .addOnFailureListener(e -> postError(callback, "Saved locally; cloud sync will retry: " + e.getMessage()));
    }

    public void updateMonthlyBudgetInCloud(double monthlyBudget) {
        FirebaseUser user = getCurrentUser();
        if (!isFirebaseAvailable() || user == null) return;
        Map<String, Object> map = new HashMap<>();
        map.put("monthlyBudget", monthlyBudget);
        map.put("updatedAt", System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection("users").document(user.getUid())
                .set(map, SetOptions.merge());
    }

    public void sendPasswordResetEmail(String email, SimpleCallback callback) {
        if (!isFirebaseAvailable()) {
            mainHandler.post(() -> callback.onError("Firebase is not configured."));
            return;
        }
        FirebaseAuth.getInstance().sendPasswordResetEmail(email.trim())
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        mainHandler.post(() -> callback.onSuccess("Password reset link sent to " + email.trim()));
                    } else {
                        mainHandler.post(() -> callback.onError(mapAuthException(task.getException(), "Unable to send reset email.")));
                    }
                });
    }

    public void signOut() {
        if (isFirebaseAvailable()) {
            try {
                FirebaseAuth.getInstance().signOut();
            } catch (Exception ignored) {}
        }
        new PreferenceManager(context).clearUserSession();
    }

    // ==================== EMAIL OTP VERIFICATION FLOWS ====================

    public void sendEmailOtp(String email, String purpose, SimpleCallback callback) {
        if (!isFirebaseAvailable()) {
            mainHandler.post(() -> callback.onError("Firebase is not configured. Add app/google-services.json first."));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email.trim());
                body.put("purpose", purpose);
                JSONObject response = postJsonToBackend("/api/auth/send-otp", body, null);
                String msg = response.optString("message", "Verification code sent to " + email.trim());
                mainHandler.post(() -> callback.onSuccess(msg));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    public void verifyLoginOtp(String email, String otp, SimpleCallback callback) {
        if (!isFirebaseAvailable()) {
            mainHandler.post(() -> callback.onError("Firebase is not configured."));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email.trim());
                body.put("otp", otp.trim());
                body.put("purpose", OTP_PURPOSE_LOGIN);
                postJsonToBackend("/api/auth/verify-otp", body, null);

                String uid = getCurrentUserId();
                if (uid != null && !uid.isEmpty()) {
                    new PreferenceManager(context).setOtpVerifiedUid(uid);
                }
                mainHandler.post(() -> callback.onSuccess("Email verified successfully."));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    public void registerWithOtp(String fullName, String email, String password,
                                String mobileNumber, double monthlyIncome,
                                double monthlyBudget, String occupation,
                                String otp, AuthCallback callback) {
        if (!isFirebaseAvailable()) {
            postError(callback, "Firebase is not configured. Add app/google-services.json first.");
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("fullName", fullName.trim());
                body.put("email", email.trim());
                body.put("password", password);
                body.put("mobileNumber", mobileNumber != null ? mobileNumber.trim() : "");
                body.put("monthlyIncome", monthlyIncome);
                body.put("monthlyBudget", monthlyBudget);
                body.put("occupation", occupation);
                body.put("otp", otp.trim());

                postJsonToBackend("/api/auth/register-with-otp", body, null);

                // Account created and emailVerified=true on Firebase Auth; now sign in locally.
                mainHandler.post(() -> FirebaseAuth.getInstance()
                        .signInWithEmailAndPassword(email.trim(), password)
                        .addOnCompleteListener(task -> {
                            if (!task.isSuccessful()) {
                                postError(callback, mapAuthException(task.getException(), "Account created, please sign in."));
                                return;
                            }
                            FirebaseUser user = getCurrentUser();
                            if (user == null) {
                                postError(callback, "Account created, please sign in.");
                                return;
                            }
                            new PreferenceManager(context).setOtpVerifiedUid(user.getUid());
                            fetchAndApplyUserProfile(user, callback);
                        }));
            } catch (Exception e) {
                postError(callback, e.getMessage());
            }
        });
    }

    public void resetPasswordWithOtp(String email, String otp, String newPassword, SimpleCallback callback) {
        if (!isFirebaseAvailable()) {
            mainHandler.post(() -> callback.onError("Firebase is not configured."));
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("email", email.trim());
                body.put("otp", otp.trim());
                body.put("newPassword", newPassword);

                JSONObject response = postJsonToBackend("/api/auth/reset-password-with-otp", body, null);
                String msg = response.optString("message", "Password updated successfully.");
                mainHandler.post(() -> callback.onSuccess(msg));
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    private JSONObject postJsonToBackend(String path, JSONObject body, String bearerToken) throws Exception {
        String baseUrl = new PreferenceManager(context).getEffectiveBackendUrl();
        String endpoint = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1) + path
                : baseUrl + path;

        HttpURLConnection conn = null;
        try {
            URL url = new URL(endpoint);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(20000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            if (bearerToken != null && !bearerToken.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + bearerToken);
            }

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            StringBuilder respBuilder = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(
                    code >= 200 && code < 300 ? conn.getInputStream()
                            : (conn.getErrorStream() != null ? conn.getErrorStream() : conn.getInputStream()),
                    StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    respBuilder.append(line);
                }
            }

            String raw = respBuilder.toString();
            JSONObject json = raw.isEmpty() ? new JSONObject() : new JSONObject(raw);
            if (code >= 200 && code < 300) {
                return json;
            }
            String errMsg = json.optString("error", "Server returned error " + code);
            throw new Exception(errMsg);
        } catch (java.net.ConnectException | java.net.SocketTimeoutException | java.net.UnknownHostException netErr) {
            throw new Exception("Unable to reach OTP backend (" + baseUrl + "). Start firebase-admin server and verify Backend URL.");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // ==================== ADMIN CLAIM VERIFICATION & QUERIES ====================

    /**
     * Verifies admin privileges using Firebase Auth Custom Claims ONLY (`claims.get("admin") == true`).
     * Never trusts client-side Firestore role fields.
     */
    public void verifyAdminCustomClaim(boolean forceRefresh, AdminClaimCallback callback) {
        FirebaseUser user = getCurrentUser();
        if (!isFirebaseAvailable() || user == null) {
            mainHandler.post(() -> callback.onResult(false, "No authenticated user."));
            return;
        }

        user.getIdToken(forceRefresh)
                .addOnSuccessListener((GetTokenResult result) -> {
                    Map<String, Object> claims = result.getClaims();
                    boolean isAdmin = claims != null && Boolean.TRUE.equals(claims.get("admin"));
                    mainHandler.post(() -> callback.onResult(
                            isAdmin,
                            isAdmin ? "Admin claim verified." : "Access denied. This account does not have server-verified admin privileges."
                    ));
                })
                .addOnFailureListener(e -> mainHandler.post(() ->
                        callback.onResult(false, "Failed to verify security token: " + e.getMessage())));
    }

    public void loginAdminWithEmail(String email, String password, AdminClaimCallback callback) {
        if (!isFirebaseAvailable()) {
            mainHandler.post(() -> callback.onResult(false, "Firebase is not configured. Add app/google-services.json first."));
            return;
        }
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        mainHandler.post(() -> callback.onResult(false, mapAuthException(task.getException(), "Admin login failed.")));
                        return;
                    }
                    verifyAdminCustomClaim(true, (isAdmin, message) -> {
                        if (!isAdmin) {
                            auth.signOut();
                            new PreferenceManager(context).clearUserSession();
                        } else {
                            FirebaseUser current = auth.getCurrentUser();
                            if (current != null) {
                                new PreferenceManager(context).setAdminSessionUid(current.getUid());
                            }
                        }
                        callback.onResult(isAdmin, message);
                    });
                });
    }

    public void fetchAdminDashboardMetrics(DataCallback<AdminDashboardMetrics> callback) {
        verifyAdminCustomClaim(false, (isAdmin, message) -> {
            if (!isAdmin) {
                mainHandler.post(() -> callback.onError(message));
                return;
            }
            executor.execute(() -> {
                try {
                    FirebaseFirestore firestore = FirebaseFirestore.getInstance();
                    QuerySnapshot usersSnap = Tasks.await(
                            firestore.collection("users")
                                    .orderBy("createdAt", Query.Direction.DESCENDING)
                                    .get(),
                            20, TimeUnit.SECONDS
                    );

                    AdminDashboardMetrics metrics = new AdminDashboardMetrics();
                    long now = System.currentTimeMillis();
                    for (DocumentSnapshot doc : usersSnap.getDocuments()) {
                        UserProfile profile = documentToUserProfile(doc);
                        metrics.users.add(profile);
                        if (!profile.isDisabled()) {
                            metrics.activeAccountUsers++;
                        }
                        if (profile.isRecentlyActive(now)) {
                            metrics.recentlyActiveUsers30d++;
                        }
                    }
                    metrics.totalRegisteredUsers = metrics.users.size();

                    // Aggregate expenses across all users using Firestore collectionGroup query
                    try {
                        QuerySnapshot expensesSnap = Tasks.await(
                                firestore.collectionGroup("expenses").get(),
                                20, TimeUnit.SECONDS
                        );
                        metrics.totalExpenseCount = expensesSnap.size();
                        double sum = 0.0;
                        for (DocumentSnapshot expDoc : expensesSnap.getDocuments()) {
                            sum += numberDouble(expDoc.get("amount"));
                        }
                        metrics.totalExpenseAmount = sum;
                    } catch (Exception cgError) {
                        Log.w(TAG, "CollectionGroup query failed; falling back to per-user aggregation", cgError);
                        int count = 0;
                        double sum = 0.0;
                        for (UserProfile u : metrics.users) {
                            if (u.getUid() == null) continue;
                            QuerySnapshot uExp = Tasks.await(
                                    firestore.collection("users").document(u.getUid()).collection("expenses").get(),
                                    15, TimeUnit.SECONDS
                            );
                            count += uExp.size();
                            for (DocumentSnapshot d : uExp.getDocuments()) {
                                sum += numberDouble(d.get("amount"));
                            }
                        }
                        metrics.totalExpenseCount = count;
                        metrics.totalExpenseAmount = sum;
                    }

                    mainHandler.post(() -> callback.onSuccess(metrics));
                } catch (Exception e) {
                    mainHandler.post(() -> callback.onError("Failed to load admin metrics: " + e.getMessage()));
                }
            });
        });
    }

    public void fetchUserExpensesForAdmin(String targetUid, DataCallback<List<Expense>> callback) {
        verifyAdminCustomClaim(false, (isAdmin, message) -> {
            if (!isAdmin) {
                mainHandler.post(() -> callback.onError(message));
                return;
            }
            executor.execute(() -> {
                try {
                    QuerySnapshot snap = Tasks.await(
                            FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(targetUid)
                                    .collection("expenses")
                                    .orderBy("date", Query.Direction.DESCENDING)
                                    .get(),
                            20, TimeUnit.SECONDS
                    );
                    List<Expense> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        list.add(documentToExpense(doc, targetUid));
                    }
                    mainHandler.post(() -> callback.onSuccess(list));
                } catch (Exception e) {
                    mainHandler.post(() -> callback.onError("Failed to load user expenses: " + e.getMessage()));
                }
            });
        });
    }

    /**
     * Disables or enables a user account via a trusted backend endpoint (using Admin SDK) when configured,
     * and updates Firestore `accountStatus` (protected by `request.auth.token.admin == true` security rule).
     */
    public void updateUserAccountStatus(String targetUid, boolean disable, SimpleCallback callback) {
        verifyAdminCustomClaim(true, (isAdmin, message) -> {
            if (!isAdmin) {
                mainHandler.post(() -> callback.onError(message));
                return;
            }
            FirebaseUser adminUser = getCurrentUser();
            if (adminUser == null) {
                mainHandler.post(() -> callback.onError("Admin session expired."));
                return;
            }

            String backendUrl = new PreferenceManager(context).getAdminBackendUrl();
            String targetStatus = disable ? UserProfile.STATUS_DISABLED : UserProfile.STATUS_ACTIVE;

            executor.execute(() -> {
                if (backendUrl != null && !backendUrl.isEmpty()) {
                    try {
                        GetTokenResult tokenResult = Tasks.await(adminUser.getIdToken(true), 15, TimeUnit.SECONDS);
                        String idToken = tokenResult.getToken();
                        String endpoint = backendUrl.endsWith("/")
                                ? backendUrl + "api/admin/user-status"
                                : backendUrl + "/api/admin/user-status";

                        URL url = new URL(endpoint);
                        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                        conn.setRequestMethod("POST");
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(15000);
                        conn.setDoOutput(true);
                        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                        conn.setRequestProperty("Authorization", "Bearer " + idToken);

                        JSONObject body = new JSONObject();
                        body.put("uid", targetUid);
                        body.put("disabled", disable);

                        try (OutputStream os = conn.getOutputStream()) {
                            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                        }

                        int code = conn.getResponseCode();
                        if (code >= 200 && code < 300) {
                            mainHandler.post(() -> callback.onSuccess(
                                    disable ? "Account disabled via Admin Backend." : "Account enabled via Admin Backend."
                            ));
                            return;
                        } else {
                            StringBuilder err = new StringBuilder();
                            try (BufferedReader br = new BufferedReader(new InputStreamReader(
                                    conn.getErrorStream() != null ? conn.getErrorStream() : conn.getInputStream()))) {
                                String line;
                                while ((line = br.readLine()) != null) err.append(line);
                            }
                            mainHandler.post(() -> callback.onError("Backend error (" + code + "): " + err));
                            return;
                        }
                    } catch (Exception e) {
                        mainHandler.post(() -> callback.onError("Backend connection failed: " + e.getMessage()));
                        return;
                    }
                }

                // Fallback when self-hosted backend URL is not configured:
                // Update Firestore `accountStatus` directly under Admin Custom Claim security rule.
                try {
                    Map<String, Object> update = new HashMap<>();
                    update.put("accountStatus", targetStatus);
                    update.put("updatedAt", System.currentTimeMillis());

                    Tasks.await(
                            FirebaseFirestore.getInstance()
                                    .collection("users")
                                    .document(targetUid)
                                    .update(update),
                            15, TimeUnit.SECONDS
                    );
                    mainHandler.post(() -> callback.onSuccess(
                            (disable ? "Account disabled" : "Account enabled") +
                                    " in Firestore. Configure Admin Backend URL for Firebase Auth token revocation."
                    ));
                } catch (Exception e) {
                    mainHandler.post(() -> callback.onError("Failed to update status: " + e.getMessage()));
                }
            });
        });
    }

    // ==================== CLOUD SYNCHRONIZATION ====================

    /**
     * Synchronizes pending local operations for the active user to Firestore and pulls remote updates.
     */
    public void syncPendingOperations(Runnable onComplete) {
        if (!isFirebaseAvailable() || !isUserSignedIn()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        if (!isOnline()) {
            // Firestore offline cache queues writes automatically when online, or Room SyncQueue retries later.
            if (onComplete != null) onComplete.run();
            return;
        }

        executor.execute(() -> {
            try {
                String userId = getCurrentUserId();
                if (userId == null) return;

                SyncQueueDao queueDao = database.syncQueueDao();
                ExpenseDao expenseDao = database.expenseDao();
                IncomeDao incomeDao = database.incomeDao();
                CategoryBudgetDao budgetDao = database.categoryBudgetDao();
                FirebaseFirestore firestore = FirebaseFirestore.getInstance();

                List<SyncQueueItem> pending = queueDao.getPendingItems(100);
                for (SyncQueueItem item : pending) {
                    // Ensure we never push another user's queued items
                    if (item.getPayload() != null && !item.getPayload().isEmpty()
                            && !userId.equals(item.getPayload())) {
                        continue;
                    }
                    try {
                        if (SyncQueueItem.TYPE_EXPENSE.equals(item.getEntityType())) {
                            DocumentReference docRef = firestore.collection("users")
                                    .document(userId)
                                    .collection("expenses")
                                    .document(item.getEntityId());

                            if (SyncQueueItem.OP_DELETE.equals(item.getOperation())) {
                                Tasks.await(docRef.delete(), 15, TimeUnit.SECONDS);
                            } else {
                                Expense expense = expenseDao.getExpenseBySyncIdForUser(item.getEntityId(), userId);
                                if (expense != null) {
                                    Map<String, Object> data = expenseToFirestoreMap(expense, userId);
                                    Tasks.await(docRef.set(data, SetOptions.merge()), 15, TimeUnit.SECONDS);
                                    expenseDao.markExpenseSynced(expense.getId());
                                }
                            }
                        } else if (SyncQueueItem.TYPE_INCOME.equals(item.getEntityType())) {
                            DocumentReference docRef = firestore.collection("users")
                                    .document(userId)
                                    .collection("incomes")
                                    .document(item.getEntityId());

                            if (SyncQueueItem.OP_DELETE.equals(item.getOperation())) {
                                Tasks.await(docRef.delete(), 15, TimeUnit.SECONDS);
                            } else {
                                Income income = incomeDao.getIncomeBySyncIdForUser(item.getEntityId(), userId);
                                if (income != null) {
                                    Map<String, Object> data = new HashMap<>();
                                    data.put("id", income.getId());
                                    data.put("name", income.getName());
                                    data.put("amount", income.getAmount());
                                    data.put("category", income.getCategory());
                                    data.put("paymentMethod", income.getPaymentMethod());
                                    data.put("date", income.getDate());
                                    data.put("notes", income.getNotes());
                                    data.put("createdAt", income.getCreatedAt());
                                    data.put("updatedAt", income.getUpdatedAt());
                                    data.put("syncId", income.getSyncId());
                                    data.put("userId", userId);

                                    Tasks.await(docRef.set(data, SetOptions.merge()), 15, TimeUnit.SECONDS);
                                    incomeDao.markIncomeSynced(income.getId());
                                }
                            }
                        } else if (SyncQueueItem.TYPE_BUDGET.equals(item.getEntityType())) {
                            DocumentReference docRef = firestore.collection("users")
                                    .document(userId)
                                    .collection("budgets")
                                    .document(item.getEntityId());

                            CategoryBudget b = budgetDao.getCategoryBudget(item.getEntityId());
                            if (b != null) {
                                Map<String, Object> data = new HashMap<>();
                                data.put("category", b.getCategory());
                                data.put("budgetAmount", b.getBudgetAmount());
                                Tasks.await(docRef.set(data, SetOptions.merge()), 15, TimeUnit.SECONDS);
                            }
                        }

                        queueDao.delete(item.getId());
                    } catch (Exception e) {
                        Log.e(TAG, "Sync item failed: " + item.getId(), e);
                        queueDao.incrementRetry(item.getId());
                    }
                }

                syncRemoteTransactions(userId, firestore, expenseDao, incomeDao, budgetDao);
            } catch (Exception e) {
                Log.e(TAG, "Sync batch failed", e);
            } finally {
                if (onComplete != null) onComplete.run();
            }
        });
    }

    /**
     * Pulls remote expense, income, and budget records into Room, scoped by userId and deduplicated by syncId.
     */
    private void syncRemoteTransactions(String userId, FirebaseFirestore firestore,
                                        ExpenseDao expenseDao, IncomeDao incomeDao,
                                        CategoryBudgetDao budgetDao) throws Exception {
        QuerySnapshot expenses = Tasks.await(
                firestore.collection("users").document(userId).collection("expenses").get(),
                20, TimeUnit.SECONDS
        );
        for (DocumentSnapshot doc : expenses.getDocuments()) {
            String syncId = stringValue(doc.get("syncId"), doc.getString("expenseId"));
            if (syncId == null || syncId.trim().isEmpty()) {
                syncId = doc.getId();
            }
            if (syncId.trim().isEmpty()) continue;

            Expense local = expenseDao.getExpenseBySyncIdForUser(syncId, userId);
            long remoteUpdatedAt = numberValue(doc.get("updatedAt"));
            if (remoteUpdatedAt == 0L) {
                remoteUpdatedAt = numberValue(doc.get("createdAt"));
            }
            if (local != null && local.getUpdatedAt() > remoteUpdatedAt) continue;

            Expense expense = documentToExpense(doc, userId);
            expense.setSyncId(syncId);
            expense.setSyncStatus(0);
            if (local == null) {
                expenseDao.insertExpense(expense);
            } else {
                expense.setId(local.getId());
                expenseDao.updateExpense(expense);
            }
        }

        QuerySnapshot incomes = Tasks.await(
                firestore.collection("users").document(userId).collection("incomes").get(),
                20, TimeUnit.SECONDS
        );
        for (DocumentSnapshot doc : incomes.getDocuments()) {
            String syncId = doc.getString("syncId");
            if (syncId == null || syncId.trim().isEmpty()) syncId = doc.getId();
            if (syncId.trim().isEmpty()) continue;

            Income local = incomeDao.getIncomeBySyncIdForUser(syncId, userId);
            long remoteUpdatedAt = numberValue(doc.get("updatedAt"));
            if (local != null && local.getUpdatedAt() > remoteUpdatedAt) continue;

            Income income = local != null ? local : new Income();
            income.setName(stringValue(doc.get("name"), "Income"));
            income.setAmount(numberDouble(doc.get("amount")));
            income.setCategory(stringValue(doc.get("category"), "Other Income"));
            income.setPaymentMethod(stringValue(doc.get("paymentMethod"), "Bank Transfer"));
            income.setDate(numberValue(doc.get("date")));
            income.setNotes(stringValue(doc.get("notes"), ""));
            income.setCreatedAt(numberValue(doc.get("createdAt")));
            income.setUpdatedAt(remoteUpdatedAt);
            income.setSyncId(syncId);
            income.setUserId(userId);
            income.setSyncStatus(0);
            if (local == null) {
                incomeDao.insertIncome(income);
            } else {
                incomeDao.updateIncome(income);
            }
        }

        QuerySnapshot budgets = Tasks.await(
                firestore.collection("users").document(userId).collection("budgets").get(),
                15, TimeUnit.SECONDS
        );
        for (DocumentSnapshot doc : budgets.getDocuments()) {
            String category = stringValue(doc.get("category"), doc.getId());
            double amount = numberDouble(doc.get("budgetAmount"));
            if (category != null && !category.isEmpty() && amount > 0) {
                CategoryBudget existing = budgetDao.getCategoryBudget(category);
                long id = existing != null ? existing.getId() : 0;
                budgetDao.setCategoryBudget(new CategoryBudget(id, category, amount));
            }
        }
    }

    public static Map<String, Object> expenseToFirestoreMap(Expense expense, String userId) {
        Map<String, Object> data = new HashMap<>();
        String syncId = expense.getSyncId();
        data.put("expenseId", syncId);
        data.put("syncId", syncId);
        data.put("title", expense.getName());
        data.put("name", expense.getName());
        data.put("amount", expense.getAmount());
        data.put("category", expense.getCategory());
        data.put("paymentMethod", expense.getPaymentMethod());
        data.put("description", expense.getNotes() != null ? expense.getNotes() : "");
        data.put("notes", expense.getNotes() != null ? expense.getNotes() : "");
        data.put("date", expense.getDate());
        data.put("createdAt", expense.getCreatedAt());
        data.put("updatedAt", expense.getUpdatedAt());
        data.put("userId", userId);
        return data;
    }

    public static Expense documentToExpense(DocumentSnapshot doc, String userId) {
        Expense expense = new Expense();
        String syncId = stringValue(doc.get("syncId"), stringValue(doc.get("expenseId"), doc.getId()));
        String title = stringValue(doc.get("title"), stringValue(doc.get("name"), "Expense"));
        String desc = stringValue(doc.get("description"), stringValue(doc.get("notes"), ""));
        long createdAt = numberValue(doc.get("createdAt"));
        long updatedAt = numberValue(doc.get("updatedAt"));

        expense.setName(title);
        expense.setAmount(numberDouble(doc.get("amount")));
        expense.setCategory(stringValue(doc.get("category"), "Other"));
        expense.setPaymentMethod(stringValue(doc.get("paymentMethod"), "UPI"));
        expense.setDate(numberValue(doc.get("date")));
        expense.setNotes(desc);
        expense.setCreatedAt(createdAt > 0 ? createdAt : System.currentTimeMillis());
        expense.setUpdatedAt(updatedAt > 0 ? updatedAt : expense.getCreatedAt());
        expense.setSyncId(syncId);
        expense.setUserId(userId);
        expense.setSyncStatus(0);
        return expense;
    }

    public static UserProfile documentToUserProfile(DocumentSnapshot doc) {
        UserProfile profile = new UserProfile();
        profile.setUid(stringValue(doc.get("uid"), doc.getId()));
        profile.setFullName(stringValue(doc.get("fullName"), "Smart Expense User"));
        profile.setEmail(stringValue(doc.get("email"), ""));
        profile.setMobileNumber(stringValue(doc.get("mobileNumber"), ""));
        profile.setMonthlyIncome(numberDouble(doc.get("monthlyIncome")));
        profile.setMonthlyBudget(numberDouble(doc.get("monthlyBudget")));
        profile.setOccupation(stringValue(doc.get("occupation"), "Other"));
        profile.setRole(stringValue(doc.get("role"), UserProfile.ROLE_USER));
        profile.setAccountStatus(stringValue(doc.get("accountStatus"), UserProfile.STATUS_ACTIVE));
        profile.setCreatedAt(numberValue(doc.get("createdAt")));
        profile.setUpdatedAt(numberValue(doc.get("updatedAt")));
        profile.setLastActiveAt(numberValue(doc.get("lastActiveAt")));
        return profile;
    }

    private static long numberValue(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private static double numberDouble(Object value) {
        return value instanceof Number ? ((Number) value).doubleValue() : 0.0;
    }

    private static String stringValue(Object value, String fallback) {
        return value instanceof String ? (String) value : fallback;
    }

    private String mapAuthException(Exception exception, String fallback) {
        if (exception == null) return fallback;
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return "An account with this email address already exists.";
        }
        if (exception instanceof FirebaseAuthInvalidUserException) {
            String code = ((FirebaseAuthInvalidUserException) exception).getErrorCode();
            if ("ERROR_USER_DISABLED".equals(code)) {
                return "This account has been disabled by an administrator.";
            }
            return "No account found with this email address.";
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "Invalid email or password. Please check your credentials.";
        }
        String msg = exception.getMessage();
        return (msg != null && !msg.isEmpty()) ? msg : fallback;
    }

    private void postSuccess(AuthCallback callback, UserProfile profile) {
        if (callback != null) {
            mainHandler.post(() -> callback.onSuccess(profile));
        }
    }

    private void postError(AuthCallback callback, String message) {
        if (callback != null) {
            mainHandler.post(() -> callback.onError(message));
        }
    }

    public interface DeleteAccountCallback {
        void onSuccess();
        void onRequiresRecentLogin();
        void onError(String message);
    }

    public void reauthenticateWithPassword(String password, SimpleCallback callback) {
        FirebaseUser user = getCurrentUser();
        if (!isFirebaseAvailable() || user == null || user.getEmail() == null) {
            mainHandler.post(() -> callback.onError("No authenticated email session found."));
            return;
        }
        AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
        user.reauthenticate(credential)
                .addOnSuccessListener(unused -> mainHandler.post(() -> callback.onSuccess("Verified.")))
                .addOnFailureListener(e -> mainHandler.post(() ->
                        callback.onError(mapAuthException(e, "Password verification failed."))));
    }

    /**
     * Account Deletion workflow:
     * Removes user data in Firestore, clears local Room rows for the user, and deletes Firebase Auth user.
     */
    public void deleteUserAccount(Runnable onSuccess, Runnable onFailure) {
        deleteUserAccount(new DeleteAccountCallback() {
            @Override
            public void onSuccess() {
                if (onSuccess != null) onSuccess.run();
            }

            @Override
            public void onRequiresRecentLogin() {
                if (onFailure != null) onFailure.run();
            }

            @Override
            public void onError(String message) {
                if (onFailure != null) onFailure.run();
            }
        });
    }

    public void deleteUserAccount(DeleteAccountCallback callback) {
        if (!isFirebaseAvailable() || !isUserSignedIn()) {
            mainHandler.post(() -> callback.onError("You must be signed in to delete your account."));
            return;
        }

        FirebaseUser user = getCurrentUser();
        if (user == null) {
            mainHandler.post(() -> callback.onError("No active user found."));
            return;
        }

        String userId = user.getUid();
        executor.execute(() -> {
            try {
                // Preferred path: trusted backend deletes Firestore subcollections + Auth atomically
                boolean serverDeleted = false;
                try {
                    GetTokenResult tokenResult = Tasks.await(user.getIdToken(true), 15, TimeUnit.SECONDS);
                    String idToken = tokenResult.getToken();
                    if (idToken != null && !idToken.isEmpty()) {
                        postJsonToBackend("/api/auth/delete-self", new JSONObject(), idToken);
                        serverDeleted = true;
                    }
                } catch (Exception backendErr) {
                    Log.w(TAG, "Backend self-delete unavailable, falling back to client deletion: " + backendErr.getMessage());
                }

                if (!serverDeleted) {
                    FirebaseFirestore firestore = FirebaseFirestore.getInstance();
                    String[] collections = {"expenses", "incomes", "budgets", "categories", "paymentMethods"};
                    for (String collection : collections) {
                        QuerySnapshot snapshot = Tasks.await(firestore.collection("users").document(userId)
                                .collection(collection).get(), 15, TimeUnit.SECONDS);
                        List<DocumentSnapshot> docs = snapshot.getDocuments();
                        for (int start = 0; start < docs.size(); start += 500) {
                            WriteBatch batch = firestore.batch();
                            int end = Math.min(start + 500, docs.size());
                            for (int i = start; i < end; i++) batch.delete(docs.get(i).getReference());
                            Tasks.await(batch.commit(), 15, TimeUnit.SECONDS);
                        }
                    }
                    Tasks.await(firestore.collection("users").document(userId).delete(), 15, TimeUnit.SECONDS);
                    Tasks.await(user.delete(), 15, TimeUnit.SECONDS);
                }

                database.expenseDao().deleteExpensesForUser(userId);
                database.incomeDao().deleteIncomesForUser(userId);
                database.syncQueueDao().clearAll();
                database.categoryBudgetDao().deleteAllBudgets();
                try {
                    FirebaseAuth.getInstance().signOut();
                } catch (Exception ignored) {}
                new PreferenceManager(context).clearUserSession();
                mainHandler.post(callback::onSuccess);
            } catch (Exception e) {
                Log.e(TAG, "Failed account deletion", e);
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                if (cause instanceof FirebaseAuthRecentLoginRequiredException
                        || e instanceof FirebaseAuthRecentLoginRequiredException) {
                    mainHandler.post(callback::onRequiresRecentLogin);
                } else {
                    String msg = cause.getMessage() != null ? cause.getMessage() : "Unable to delete account.";
                    mainHandler.post(() -> callback.onError(msg));
                }
            }
        });
    }
}
