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
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.reset_password));

        android.widget.EditText emailInput = new android.widget.EditText(this);
        emailInput.setHint(getString(R.string.enter_your_email));
        emailInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setPadding(dp(16), dp(12), dp(16), dp(12));
        builder.setView(emailInput);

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
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xFF1A1A1A);
        layout.setPadding(dp(24), dp(16), dp(24), dp(16));

        android.widget.TextView title = new android.widget.TextView(this);
        title.setText(getString(R.string.set_new_password));
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(20);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setGravity(android.view.Gravity.CENTER);
        layout.addView(title);

        android.widget.TextView subtitle = new android.widget.TextView(this);
        subtitle.setText(getString(R.string.enter_new_password_below));
        subtitle.setTextColor(0xFFC3BEBE);
        subtitle.setTextSize(13);
        subtitle.setGravity(android.view.Gravity.CENTER);
        android.widget.LinearLayout.LayoutParams subtitleParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.setMargins(0, dp(4), 0, dp(12));
        subtitle.setLayoutParams(subtitleParams);
        layout.addView(subtitle);

        android.widget.EditText passwordInput = new android.widget.EditText(this);
        passwordInput.setHint(getString(R.string.new_password));
        passwordInput.setHintTextColor(0xFF666666);
        passwordInput.setTextColor(0xFFFFFFFF);
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setBackgroundColor(0xFF333333);
        passwordInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        android.widget.LinearLayout.LayoutParams inputParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        inputParams.setMargins(0, 0, 0, dp(8));
        passwordInput.setLayoutParams(inputParams);
        layout.addView(passwordInput);

        android.widget.Button updateBtn = new android.widget.Button(this);
        updateBtn.setText(getString(R.string.update_password));
        updateBtn.setTextColor(0xFFFFFFFF);
        updateBtn.setBackgroundColor(0xFF333333);
        updateBtn.setAllCaps(false);
        android.widget.LinearLayout.LayoutParams btnParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, dp(4), 0, 0);
        updateBtn.setLayoutParams(btnParams);
        layout.addView(updateBtn);

        builder.setView(layout);
        builder.setOnCancelListener(d -> checkIfUserLoggedIn());

        android.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(0xFF1A1A1A));
        }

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
