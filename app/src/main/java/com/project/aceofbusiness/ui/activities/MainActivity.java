package com.project.aceofbusiness.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SessionManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.utils.UiUtils;
import com.project.aceofbusiness.utils.LanguageSheet;

public class MainActivity extends BaseActivity  {
    private Button openRegister, buttonLogin;
    private EditText emailET, passwordET;
    private TextView forgotPasswordTV;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        androidx.core.splashscreen.SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        enableDarkEdgeToEdge();
        setContentView(R.layout.activity_main);
        applyWindowInsets(findViewById(R.id.main));
        findViewById(R.id.languageButton).setOnClickListener(v -> LanguageSheet.show(this));

        openRegister = findViewById(R.id.buttonRegister);
        emailET = findViewById(R.id.emailET);
        passwordET = findViewById(R.id.passwordET);
        buttonLogin = findViewById(R.id.buttonLogin);
        forgotPasswordTV = findViewById(R.id.forgotPasswordTV);
        forgotPasswordTV.setOnClickListener(v -> showForgotPasswordDialog());

        openRegister.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, RegisterActivity.class)));

        buttonLogin.setOnClickListener(v -> {
            String email = emailET.getText().toString().trim();
            String password = passwordET.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, getString(R.string.username_password_empty), Toast.LENGTH_LONG).show();
                return;
            }

            if (password.length() < 6) {
                Toast.makeText(this, getString(R.string.password_min_length), Toast.LENGTH_LONG).show();
                return;
            }

            if (!UiUtils.isValidEmail(email)) {
                Toast.makeText(this, getString(R.string.invalid_email_address), Toast.LENGTH_LONG).show();
                return;
            }

            buttonLogin.setEnabled(false);
            buttonLogin.setText(getString(R.string.logging_in));

            SupabaseManager.getInstance().signIn(email, password, new SupabaseManager.AuthCallback() {
                @Override
                public void onSuccess(String userId, String accessToken, String refreshToken) {
                    SessionManager.getInstance(MainActivity.this).saveSession(userId, accessToken, refreshToken);
                    navigateToHome();
                }

                @Override
                public void onError(String error) {
                    buttonLogin.setEnabled(true);
                    buttonLogin.setText(getString(R.string.login));
                    int message = SupabaseManager.ERROR_NETWORK.equals(error)
                            ? R.string.no_connection_message : R.string.wrong_credentials;
                    Toast.makeText(MainActivity.this, getString(message), Toast.LENGTH_LONG).show();
                }
            });
        });

        if (!handleDeepLink(getIntent())) checkIfUserLoggedIn();
    }

    @Override
    protected boolean requiresSession() {
        return false;
    }

    private void checkIfUserLoggedIn() {
        if (SessionManager.getInstance(this).hasSession()) {
            navigateToHome();
        }
    }

    private void navigateToHome() {
        Intent intent = new Intent(MainActivity.this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showForgotPasswordDialog() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this);
        builder.setTitle(getString(R.string.reset_password));

        android.widget.EditText emailInput = new android.widget.EditText(this);
        emailInput.setHint(getString(R.string.enter_your_email));
        emailInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setBackgroundResource(R.drawable.edittext_selector);
        emailInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        android.widget.FrameLayout emailContainer = new android.widget.FrameLayout(this);
        emailContainer.setPadding(dp(24), dp(12), dp(24), 0);
        emailContainer.addView(emailInput);
        builder.setView(emailContainer);

        builder.setPositiveButton(getString(R.string.send), (dialog, which) -> {
            String email = emailInput.getText().toString().trim();
            if (email.isEmpty() || !UiUtils.isValidEmail(email)) {
                Toast.makeText(this, getString(R.string.please_enter_valid_email), Toast.LENGTH_SHORT).show();
                return;
            }

            SupabaseManager.getInstance().resetPassword(email, new SupabaseManager.SimpleCallback() {
                @Override
                public void onSuccess() {
                    Toast.makeText(MainActivity.this, getString(R.string.reset_email_sent), Toast.LENGTH_LONG).show();
                }

                @Override
                public void onError(String error) {
                    Toast.makeText(MainActivity.this, getString(R.string.failed_to_send_reset_email), Toast.LENGTH_SHORT).show();
                }
            });
        });

        builder.setNegativeButton(getString(R.string.cancel), null);
        builder.show();
    }

    private boolean handleDeepLink(Intent intent) {
        if (intent == null || intent.getData() == null) return false;

        android.net.Uri data = intent.getData();
        if (!"aceofbusiness".equals(data.getScheme()) || !"reset-password".equals(data.getHost())) return false;

        String fragment = data.getFragment();
        if (fragment == null) return false;

        for (String param : fragment.split("&")) {
            if (param.startsWith("access_token=")) {
                showResetPasswordDialog(param.substring("access_token=".length()));
                return true;
            }
        }
        return false;
    }

    private void showResetPasswordDialog(String accessToken) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this);

        builder.setTitle(getString(R.string.set_new_password));
        builder.setMessage(getString(R.string.enter_new_password_below));

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(dp(24), dp(12), dp(24), dp(20));

        android.widget.EditText passwordInput = new android.widget.EditText(this);
        passwordInput.setHint(getString(R.string.new_password));
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setBackgroundResource(R.drawable.edittext_selector);
        passwordInput.setPadding(dp(16), dp(14), dp(16), dp(14));
        layout.addView(passwordInput);

        Button updateBtn = new com.google.android.material.button.MaterialButton(this);
        updateBtn.setText(getString(R.string.update_password));
        android.widget.LinearLayout.LayoutParams buttonParams = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        buttonParams.setMargins(0, dp(16), 0, 0);
        layout.addView(updateBtn, buttonParams);

        builder.setView(layout);
        builder.setOnCancelListener(d -> checkIfUserLoggedIn());
        androidx.appcompat.app.AlertDialog dialog = builder.create();

        updateBtn.setOnClickListener(v -> {
            String newPassword = passwordInput.getText().toString().trim();
            if (newPassword.length() < 6) {
                Toast.makeText(this, getString(R.string.password_min_length_6), Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            updatePassword(accessToken, newPassword);
        });

        dialog.show();
    }

    private void updatePassword(String accessToken, String newPassword) {
        SupabaseManager.getInstance().updatePassword(accessToken, newPassword, new SupabaseManager.SimpleCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(MainActivity.this, getString(R.string.password_updated_successfully), Toast.LENGTH_LONG).show();
                if (isAlive()) checkIfUserLoggedIn();
            }

            @Override
            public void onError(String error) {
                Toast.makeText(MainActivity.this, getString(R.string.failed_to_update_password), Toast.LENGTH_LONG).show();
                if (isAlive()) checkIfUserLoggedIn();
            }
        });
    }

    private int dp(int value) {
        return UiUtils.dp(this, value);
    }
}
