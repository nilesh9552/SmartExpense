package com.smartexpense.activities;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.text.HtmlCompat;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.smartexpense.R;
import com.smartexpense.utils.PreferenceManager;

/**
 * Displays Privacy Policy and Terms of Service offline-first inside the app,
 * with a button to open the live hosted HTTPS page in a browser.
 */
public class LegalDocumentActivity extends AppCompatActivity {

    public static final String EXTRA_DOC_TYPE = "extra_doc_type";
    public static final String DOC_PRIVACY = "privacy";
    public static final String DOC_TERMS = "terms";

    public static void open(Context context, String docType) {
        Intent intent = new Intent(context, LegalDocumentActivity.class);
        intent.putExtra(EXTRA_DOC_TYPE, docType);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_legal_document);

        String docType = getIntent() != null ? getIntent().getStringExtra(EXTRA_DOC_TYPE) : DOC_PRIVACY;
        boolean isTerms = DOC_TERMS.equals(docType);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_legal_doc);
        TextView tvUpdated = findViewById(R.id.tv_legal_updated);
        TextView tvBody = findViewById(R.id.tv_legal_body);
        MaterialButton btnOnline = findViewById(R.id.btn_open_legal_online);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.setTitle(isTerms ? R.string.terms_title : R.string.privacy_policy_title);

        tvUpdated.setText(R.string.legal_last_updated);

        String htmlContent = getString(isTerms ? R.string.terms_html : R.string.privacy_policy_html);
        tvBody.setText(HtmlCompat.fromHtml(htmlContent, HtmlCompat.FROM_HTML_MODE_LEGACY));
        tvBody.setMovementMethod(LinkMovementMethod.getInstance());

        String path = isTerms ? "/terms" : "/privacy-policy";
        String liveUrl = PreferenceManager.DEFAULT_BACKEND_URL + path;
        btnOnline.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(liveUrl)));
            } catch (Exception e) {
                Toast.makeText(this, "No browser app found to open " + liveUrl, Toast.LENGTH_LONG).show();
            }
        });
    }
}
