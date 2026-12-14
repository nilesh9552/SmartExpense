package com.smartexpense.fragments;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.smartexpense.BuildConfig;
import com.smartexpense.R;
import com.smartexpense.activities.AuthActivity;
import com.smartexpense.activities.CategoryBudgetActivity;
import com.smartexpense.activities.EditProfileActivity;
import com.smartexpense.activities.LegalDocumentActivity;
import com.smartexpense.activities.LoginActivity;
import com.smartexpense.activities.ManageCategoriesActivity;
import com.smartexpense.activities.RecurringTransactionsActivity;
import com.smartexpense.activities.SavingsGoalsActivity;
import com.smartexpense.activities.UdharActivity;
import com.smartexpense.models.Expense;
import com.smartexpense.repositories.ExpenseRepository;
import com.smartexpense.sync.FirebaseSyncManager;
import com.smartexpense.utils.AccountDeletionHelper;
import com.smartexpense.utils.CsvExportHelper;
import com.smartexpense.utils.CsvImportHelper;
import com.smartexpense.utils.CurrencyHelper;
import com.smartexpense.utils.GoogleSheetsBackupHelper;
import com.smartexpense.utils.PdfReportHelper;
import com.smartexpense.utils.PreferenceManager;
import com.smartexpense.viewmodels.ExpenseViewModel;
import com.smartexpense.viewmodels.ExpenseViewModelFactory;
import java.io.File;
import java.util.List;

public class SettingsFragment extends Fragment {

    private PreferenceManager prefManager;
    private ExpenseViewModel viewModel;

    private LinearLayout itemEditProfile;
    private TextView tvProfileSummary;
    private LinearLayout itemAccountSync;
    private TextView tvAccountSyncSummary;
    private LinearLayout itemSignOut;
    private LinearLayout itemDeleteAccount;
    private LinearLayout itemCurrency;
    private TextView tvCurrentCurrency;
    private LinearLayout itemMonthlyBudget;
    private TextView tvCurrentMonthlyBudget;
    private LinearLayout itemCategoryBudgets;
    private LinearLayout itemRecurring;
    private LinearLayout itemDarkMode;
    private TextView tvDarkModeStatus;
    private LinearLayout itemManageCategories;
    private LinearLayout itemUdhar;
    private LinearLayout itemSavingsGoals;
    private LinearLayout itemUpiAutoDetect;
    private TextView tvUpiAutoDetectStatus;
    private LinearLayout itemLanguage;
    private TextView tvLanguageStatus;
    private LinearLayout itemExportCsv;
    private LinearLayout itemExportPdf;
    private LinearLayout itemImportCsv;
    private LinearLayout itemGoogleSheets;
    private LinearLayout itemPrivacyPolicy;
    private LinearLayout itemTerms;
    private LinearLayout itemContactSupport;
    private TextView tvAppVersion;
    private MaterialCardView cardAboutApp;

    private final ActivityResultLauncher<Intent> importCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        handleCsvImport(uri);
                    }
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefManager = new PreferenceManager(requireContext());
        viewModel = new ViewModelProvider(requireActivity(), new ExpenseViewModelFactory(requireActivity().getApplication())).get(ExpenseViewModel.class);

        initViews(view);
        displayCurrentSettings();
        setupClickListeners();
    }

    @Override
    public void onResume() {
        super.onResume();
        displayCurrentSettings();
    }

    private void initViews(View view) {
        itemEditProfile = view.findViewById(R.id.item_pref_edit_profile);
        tvProfileSummary = view.findViewById(R.id.tv_profile_summary);
        itemAccountSync = view.findViewById(R.id.item_pref_account_sync);
        tvAccountSyncSummary = view.findViewById(R.id.tv_account_sync_summary);
        itemSignOut = view.findViewById(R.id.item_pref_sign_out);
        itemDeleteAccount = view.findViewById(R.id.item_pref_delete_account);
        itemCurrency = view.findViewById(R.id.item_pref_currency);
        tvCurrentCurrency = view.findViewById(R.id.tv_current_currency);
        itemMonthlyBudget = view.findViewById(R.id.item_pref_monthly_budget);
        tvCurrentMonthlyBudget = view.findViewById(R.id.tv_current_monthly_budget);
        itemCategoryBudgets = view.findViewById(R.id.item_pref_category_budgets);
        itemRecurring = view.findViewById(R.id.item_pref_recurring);
        itemDarkMode = view.findViewById(R.id.item_pref_dark_mode);
        tvDarkModeStatus = view.findViewById(R.id.tv_dark_mode_status);
        itemManageCategories = view.findViewById(R.id.item_pref_manage_categories);
        itemUdhar = view.findViewById(R.id.item_pref_udhar);
        itemSavingsGoals = view.findViewById(R.id.item_pref_savings_goals);
        itemUpiAutoDetect = view.findViewById(R.id.item_pref_upi_autodetect);
        tvUpiAutoDetectStatus = view.findViewById(R.id.tv_upi_autodetect_status);
        itemLanguage = view.findViewById(R.id.item_pref_language);
        tvLanguageStatus = view.findViewById(R.id.tv_language_status);
        itemExportCsv = view.findViewById(R.id.item_pref_export_csv);
        itemExportPdf = view.findViewById(R.id.item_pref_export_pdf);
        itemImportCsv = view.findViewById(R.id.item_pref_import_csv);
        itemGoogleSheets = view.findViewById(R.id.item_pref_google_sheets);
        itemPrivacyPolicy = view.findViewById(R.id.item_pref_privacy_policy);
        itemTerms = view.findViewById(R.id.item_pref_terms);
        itemContactSupport = view.findViewById(R.id.item_pref_contact_support);
        tvAppVersion = view.findViewById(R.id.tv_app_version);
        cardAboutApp = view.findViewById(R.id.card_about_app);

        tvAppVersion.setText("Version " + BuildConfig.VERSION_NAME + " • Offline First");
    }

    private void displayCurrentSettings() {
        FirebaseSyncManager sync = FirebaseSyncManager.getInstance(requireContext());
        if (sync.isUserSignedIn() && sync.getCurrentUser() != null) {
            tvAccountSyncSummary.setText("Signed in: " + sync.getCurrentUser().getEmail());
        } else {
            tvAccountSyncSummary.setText("Not signed in");
        }

        String fullName = prefManager.getUserFullName();
        double income = prefManager.getMonthlyIncome();
        if (!fullName.isEmpty()) {
            tvProfileSummary.setText(fullName + " • Income: " + CurrencyHelper.formatAmount(requireContext(), income));
        } else {
            tvProfileSummary.setText(R.string.pref_profile_income_desc);
        }

        // Currency
        String currCode = prefManager.getCurrencyCode();
        String currSymbol = prefManager.getCurrencySymbol();
        tvCurrentCurrency.setText(currCode + " (" + currSymbol + ")");

        // Monthly Budget
        double budget = prefManager.getMonthlyBudget();
        tvCurrentMonthlyBudget.setText(CurrencyHelper.formatAmount(requireContext(), budget));

        // Dark Mode
        int mode = prefManager.getDarkMode();
        if (mode == PreferenceManager.MODE_LIGHT) {
            tvDarkModeStatus.setText("Light Mode");
        } else if (mode == PreferenceManager.MODE_DARK) {
            tvDarkModeStatus.setText("Dark Mode");
        } else {
            tvDarkModeStatus.setText("System Default");
        }

        // UPI Auto-Detect status
        boolean hasListenerAccess = NotificationManagerCompat.getEnabledListenerPackages(requireContext())
                .contains(requireContext().getPackageName());
        if (prefManager.isUpiAutoDetectEnabled() && hasListenerAccess) {
            tvUpiAutoDetectStatus.setText(R.string.upi_autodetect_on);
        } else if (prefManager.isUpiAutoDetectEnabled()) {
            tvUpiAutoDetectStatus.setText(R.string.upi_autodetect_needs_access);
        } else {
            tvUpiAutoDetectStatus.setText(R.string.upi_autodetect_off);
        }

        // App Language status
        String tags = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        if (tags.startsWith("mr")) {
            tvLanguageStatus.setText("मराठी (Marathi)");
        } else if (tags.startsWith("hi")) {
            tvLanguageStatus.setText("हिन्दी (Hindi)");
        } else {
            tvLanguageStatus.setText("English");
        }
    }

    private void setupClickListeners() {
        itemEditProfile.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), EditProfileActivity.class));
        });

        itemAccountSync.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AuthActivity.class));
        });

        itemSignOut.setOnClickListener(v -> confirmSignOut());
        itemDeleteAccount.setOnClickListener(v -> AccountDeletionHelper.confirmAndDelete(requireActivity()));

        itemCurrency.setOnClickListener(v -> showCurrencyPickerDialog());

        itemMonthlyBudget.setOnClickListener(v -> showSetBudgetDialog());

        itemCategoryBudgets.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), CategoryBudgetActivity.class));
        });

        itemRecurring.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), RecurringTransactionsActivity.class));
        });

        itemDarkMode.setOnClickListener(v -> showDarkModeDialog());
        itemManageCategories.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ManageCategoriesActivity.class)));
        itemUdhar.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), UdharActivity.class)));
        itemSavingsGoals.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SavingsGoalsActivity.class)));
        itemUpiAutoDetect.setOnClickListener(v -> showUpiAutoDetectDialog());
        itemLanguage.setOnClickListener(v -> showLanguageDialog());

        itemExportCsv.setOnClickListener(v -> handleExportCsv());

        itemExportPdf.setOnClickListener(v -> handleExportPdf());

        itemImportCsv.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("text/*");
            importCsvLauncher.launch(Intent.createChooser(intent, "Select CSV File"));
        });

        itemGoogleSheets.setOnClickListener(v -> handleGoogleSheetsBackup());

        itemPrivacyPolicy.setOnClickListener(v -> LegalDocumentActivity.open(requireContext(), LegalDocumentActivity.DOC_PRIVACY));
        itemTerms.setOnClickListener(v -> LegalDocumentActivity.open(requireContext(), LegalDocumentActivity.DOC_TERMS));
        itemContactSupport.setOnClickListener(v -> openSupportEmail());

        cardAboutApp.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.app_name)
                    .setMessage("Version " + BuildConfig.VERSION_NAME
                            + "\n\nThis application is made by Nilesh Jagtap.\n\n"
                            + "SmartExpense is an offline-first personal financial manager with Room persistence and Firebase Cloud Firestore synchronization.")
                    .setPositiveButton(R.string.dialog_close, null)
                    .show();
        });
    }

    private void openSupportEmail() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + getString(R.string.support_email)));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Smart Expense Support (" + BuildConfig.VERSION_NAME + ")");
        try {
            startActivity(Intent.createChooser(emailIntent, getString(R.string.contact_support_title)));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Support Email: " + getString(R.string.support_email), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmSignOut() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.sign_out)
                .setMessage(R.string.confirm_sign_out_message)
                .setPositiveButton(R.string.sign_out, (dialog, which) -> {
                    FirebaseSyncManager.getInstance(requireContext()).signOut();
                    ExpenseRepository.getInstance(requireContext()).clearLocalSessionOnLogout(() -> {
                        if (!isAdded()) return;
                        Intent intent = new Intent(requireContext(), LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        requireActivity().finish();
                    });
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showCurrencyPickerDialog() {
        List<CurrencyHelper.CurrencyItem> currencies = CurrencyHelper.getSupportedCurrencies();
        String[] items = new String[currencies.size()];
        int selectedIndex = 0;
        String currentCode = prefManager.getCurrencyCode();

        for (int i = 0; i < currencies.size(); i++) {
            items[i] = currencies.get(i).getDisplayName();
            if (currencies.get(i).getCode().equalsIgnoreCase(currentCode)) {
                selectedIndex = i;
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.select_currency)
                .setSingleChoiceItems(items, selectedIndex, (dialog, which) -> {
                    CurrencyHelper.CurrencyItem item = currencies.get(which);
                    prefManager.setCurrency(item.getCode(), item.getSymbol());
                    displayCurrentSettings();
                    viewModel.refreshDashboardData();
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Currency updated to " + item.getDisplayName(), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showSetBudgetDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_set_budget, null);
        EditText etAmount = dialogView.findViewById(R.id.et_dialog_budget_amount);
        etAmount.setText(String.valueOf(prefManager.getMonthlyBudget()));
        etAmount.selectAll();

        new MaterialAlertDialogBuilder(requireContext())
                .setView(dialogView)
                .setPositiveButton(R.string.dialog_confirm, (dialog, which) -> {
                    String input = etAmount.getText().toString().trim();
                    try {
                        double newBudget = Double.parseDouble(input);
                        if (newBudget >= 0) {
                            prefManager.setMonthlyBudget(newBudget);
                            FirebaseSyncManager.getInstance(requireContext()).updateMonthlyBudgetInCloud(newBudget);
                            displayCurrentSettings();
                            viewModel.refreshDashboardData();
                            Toast.makeText(requireContext(), "Monthly budget updated", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(requireContext(), "Budget must be non-negative", Toast.LENGTH_SHORT).show();
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(requireContext(), "Invalid amount", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showDarkModeDialog() {
        String[] options = new String[]{"System Default", "Light Mode", "Dark Mode"};
        int currentMode = prefManager.getDarkMode();

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.pref_dark_mode)
                .setSingleChoiceItems(options, currentMode, (dialog, which) -> {
                    prefManager.setDarkMode(which);
                    if (which == PreferenceManager.MODE_LIGHT) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                    } else if (which == PreferenceManager.MODE_DARK) {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                    } else {
                        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                    }
                    displayCurrentSettings();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showUpiAutoDetectDialog() {
        boolean currentlyEnabled = prefManager.isUpiAutoDetectEnabled();
        boolean hasListenerAccess = NotificationManagerCompat.getEnabledListenerPackages(requireContext())
                .contains(requireContext().getPackageName());

        String message = getString(R.string.upi_autodetect_disclosure)
                + "\n\n" + getString(hasListenerAccess
                ? R.string.upi_listener_granted
                : R.string.upi_listener_not_granted);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.upi_autodetect_title)
                .setMessage(message)
                .setNegativeButton(R.string.dialog_close, null);

        if (currentlyEnabled) {
            builder.setPositiveButton(R.string.upi_disable, (d, w) -> {
                prefManager.setUpiAutoDetectEnabled(false);
                displayCurrentSettings();
                Toast.makeText(requireContext(), R.string.upi_autodetect_off, Toast.LENGTH_SHORT).show();
            });
            if (!hasListenerAccess) {
                builder.setNeutralButton(R.string.upi_grant_access, (d, w) -> openNotificationListenerSettings());
            }
        } else {
            builder.setPositiveButton(R.string.upi_enable_and_grant, (d, w) -> {
                prefManager.setUpiAutoDetectEnabled(true);
                displayCurrentSettings();
                if (!hasListenerAccess) {
                    openNotificationListenerSettings();
                } else {
                    Toast.makeText(requireContext(), R.string.upi_autodetect_on, Toast.LENGTH_SHORT).show();
                }
            });
        }
        builder.show();
    }

    private void openNotificationListenerSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.upi_settings_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private void showLanguageDialog() {
        String[] labels = new String[]{"English", "मराठी (Marathi)", "हिन्दी (Hindi)"};
        String[] tags = new String[]{"en", "mr", "hi"};

        String currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        int checked = 0;
        if (currentTag.startsWith("mr")) checked = 1;
        else if (currentTag.startsWith("hi")) checked = 2;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.pref_language_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    LocaleListCompat locales = LocaleListCompat.forLanguageTags(tags[which]);
                    AppCompatDelegate.setApplicationLocales(locales);
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void handleExportCsv() {
        List<Expense> expenses = viewModel.getAllExpenses().getValue();
        if (expenses == null || expenses.isEmpty()) {
            Toast.makeText(requireContext(), "No transactions to export", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            File csvFile = CsvExportHelper.generateCsvFile(requireContext(), expenses);
            startActivity(CsvExportHelper.createShareCsvIntent(requireContext(), csvFile));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleExportPdf() {
        long now = System.currentTimeMillis();
        long monthStart = now - (30L * 24 * 60 * 60 * 1000);
        viewModel.getAnalyticsData(monthStart, now, analytics -> {
            List<Expense> expenses = viewModel.getAllExpenses().getValue();
            try {
                File pdfFile = PdfReportHelper.generatePdfReport(requireContext(), analytics, expenses, "Last 30 Days");
                startActivity(PdfReportHelper.createSharePdfIntent(requireContext(), pdfFile));
            } catch (Exception e) {
                Toast.makeText(requireContext(), "PDF export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleCsvImport(Uri uri) {
        CsvImportHelper.ImportResult result = CsvImportHelper.parseCsv(requireContext(), uri);
        if (result.validExpenses.isEmpty()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Import Failed")
                    .setMessage("No valid transactions found in the selected file.\n" + String.join("\n", result.errors))
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Confirm CSV Import")
                .setMessage("Found " + result.importedCount + " valid transactions (" + result.skippedCount + " skipped). Would you like to insert them into your ledger?")
                .setPositiveButton("Import All", (dialog, which) -> {
                    for (Expense exp : result.validExpenses) {
                        viewModel.insertExpense(exp, null);
                    }
                    Toast.makeText(requireContext(), "Successfully imported " + result.importedCount + " transactions", Toast.LENGTH_LONG).show();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void handleGoogleSheetsBackup() {
        List<Expense> expenses = viewModel.getAllExpenses().getValue();
        List<com.smartexpense.models.Income> incomes = viewModel.getAllIncomes().getValue();

        try {
            File file = GoogleSheetsBackupHelper.generateSheetsBackupFile(requireContext(), expenses, incomes);
            startActivity(GoogleSheetsBackupHelper.createExportToSheetsIntent(requireContext(), file));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Sheets backup failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
