package com.smartexpense.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.smartexpense.R;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.AuthGuard;
import com.smartexpense.utils.PreferenceManager;

public class AuthActivity extends AppCompatActivity {

    private FirebaseSyncManager syncManager;
    private GoogleSignInClient googleSignInClient;

    private MaterialToolbar toolbar;
    private TextView tvUserName;
    private TextView tvUserEmail;
    private TextView tvUserUid;
    private TextView tvSyncStatus;
    private MaterialButton btnGoogleSignIn;
    private MaterialButton btnSyncNow;
    private MaterialButton btnSignOut;
    private MaterialButton btnDeleteAccount;

    private final ActivityResultLauncher<Intent> googleSignInLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                    try {
                        GoogleSignInAccount account = task.getResult(ApiException.class);
                        if (account != null) {
                            firebaseAuthWithGoogle(account.getIdToken());
                        }
                    } catch (ApiException e) {
                        Toast.makeText(this, "Sign in failed: " + e.getStatusCode(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AuthGuard.requireAuthenticatedUser(this)) return;
        setContentView(R.layout.activity_auth);

        syncManager = FirebaseSyncManager.getInstance(this);

        initViews();
        setupToolbar();
        setupGoogleClient();
        updateUiState();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar_auth);
        tvUserName = findViewById(R.id.tv_auth_user_name);
        tvUserEmail = findViewById(R.id.tv_auth_user_email);
        tvUserUid = findViewById(R.id.tv_auth_user_uid);
        tvSyncStatus = findViewById(R.id.tv_cloud_sync_status);
        btnGoogleSignIn = findViewById(R.id.btn_google_sign_in);
        btnSyncNow = findViewById(R.id.btn_sync_now);
        btnSignOut = findViewById(R.id.btn_sign_out);
        btnDeleteAccount = findViewById(R.id.btn_delete_account);

        btnGoogleSignIn.setOnClickListener(v -> handleGoogleSignIn());
        btnSyncNow.setOnClickListener(v -> handleSyncNow());
        btnSignOut.setOnClickListener(v -> handleSignOut());
        btnDeleteAccount.setOnClickListener(v -> confirmAccountDeletion());
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupGoogleClient() {
        try {
            int webClientId = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
            if (webClientId == 0) {
                googleSignInClient = null;
                return;
            }
            GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .requestIdToken(getString(webClientId))
                    .build();
            googleSignInClient = GoogleSignIn.getClient(this, gso);
        } catch (Exception ignored) {}
    }

    private void updateUiState() {
        if (syncManager.isUserSignedIn()) {
            FirebaseUser user = syncManager.getCurrentUser();
            String displayName = user.getDisplayName();
            if (displayName == null || displayName.trim().isEmpty()) {
                displayName = new PreferenceManager(this).getUserFullName();
            }
            tvUserName.setText(displayName != null && !displayName.isEmpty() ? displayName : "Authenticated User");
            tvUserEmail.setText(user.getEmail() != null ? user.getEmail() : "No email attached");
            tvUserUid.setVisibility(View.VISIBLE);
            tvUserUid.setText("UID: " + user.getUid());

            tvSyncStatus.setText(getString(R.string.sync_status_synced));
            tvSyncStatus.setTextColor(getColor(R.color.status_good));

            btnGoogleSignIn.setVisibility(View.GONE);
            btnSignOut.setVisibility(View.VISIBLE);
            btnSyncNow.setVisibility(View.VISIBLE);
            btnDeleteAccount.setEnabled(true);
        } else {
            tvUserName.setText("Offline Mode (Local Storage)");
            tvUserEmail.setText("Your ledger is 100% private and stored locally.");
            tvUserUid.setVisibility(View.GONE);

            tvSyncStatus.setText(getString(R.string.sync_status_offline));
            tvSyncStatus.setTextColor(getColor(R.color.primary));

            btnGoogleSignIn.setVisibility(View.VISIBLE);
            btnSignOut.setVisibility(View.GONE);
            btnSyncNow.setVisibility(View.GONE);
            btnDeleteAccount.setEnabled(false);
        }
    }

    private void handleGoogleSignIn() {
        if (!syncManager.isFirebaseAvailable()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Cloud Sync Setup Required")
                    .setMessage("To enable Google cloud synchronization, register your package 'com.smartexpense' in the Firebase Console and place 'google-services.json' in your app directory.\n\nYour application continues to work completely offline with full features in the meantime!")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        if (googleSignInClient != null) {
            googleSignInLauncher.launch(googleSignInClient.getSignInIntent());
        } else {
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Google Sign-In Not Configured")
                    .setMessage("Add the Firebase configuration file with a web client ID to enable Google sign-in. Local-only mode remains available.")
                    .setPositiveButton("OK", null)
                    .show();
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        if (idToken == null) return;
        try {
            AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
            FirebaseAuth.getInstance().signInWithCredential(credential)
                    .addOnCompleteListener(this, task -> {
                        if (task.isSuccessful()) {
                            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                            if (user != null) {
                                new PreferenceManager(this).setOtpVerifiedUid(user.getUid());
                            }
                            Toast.makeText(this, "Signed in successfully", Toast.LENGTH_SHORT).show();
                            updateUiState();
                            handleSyncNow();
                        } else {
                            Toast.makeText(this, "Authentication failed", Toast.LENGTH_SHORT).show();
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(this, "Sign-in error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleSyncNow() {
        btnSyncNow.setEnabled(false);
        tvSyncStatus.setText("Syncing…");
        syncManager.syncPendingOperations(() -> runOnUiThread(() -> {
            btnSyncNow.setEnabled(true);
            updateUiState();
            Snackbar.make(toolbar, "Cloud synchronization complete", Snackbar.LENGTH_SHORT).show();
        }));
    }

    private void handleSignOut() {
        try {
            if (googleSignInClient != null) {
                googleSignInClient.signOut();
            }
            syncManager.signOut();
        } catch (Exception ignored) {}

        ExpenseRepository.getInstance(this).clearLocalSessionOnLogout(() -> {
            Toast.makeText(this, "Signed out", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void confirmAccountDeletion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Account")
                .setMessage(R.string.delete_account_confirm)
                .setPositiveButton("Delete Everything", (dialog, which) -> {
                    syncManager.deleteUserAccount(
                            () -> runOnUiThread(() -> {
                                Toast.makeText(this, "Account and cloud records deleted", Toast.LENGTH_LONG).show();
                                Intent intent = new Intent(this, LoginActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            }),
                            () -> runOnUiThread(() -> {
                                Toast.makeText(this, "Failed to delete account. Please re-authenticate and retry.", Toast.LENGTH_LONG).show();
                            })
                    );
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }
}
