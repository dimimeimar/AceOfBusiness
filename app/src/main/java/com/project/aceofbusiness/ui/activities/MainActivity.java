package com.project.aceofbusiness.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.LanguageManager;
import com.project.aceofbusiness.managers.SessionManager;
import com.project.aceofbusiness.managers.SupabaseManager;

import java.util.Locale;

public class MainActivity extends BaseActivity  {
    private Button openRegister, buttonLogin;
    private EditText emailET, passwordET;
    private TextView forgotPasswordTV;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        androidx.core.splashscreen.SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        openRegister = findViewById(R.id.buttonRegister);
        emailET = findViewById(R.id.emailET);
        passwordET = findViewById(R.id.passwordET);
        buttonLogin = findViewById(R.id.buttonLogin);
        forgotPasswordTV = findViewById(R.id.forgotPasswordTV);
        forgotPasswordTV.setOnClickListener(v -> showForgotPasswordDialog());

        checkIfUserLoggedIn();
        handleDeepLink(getIntent());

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

            if (!isValidEmail(email)) {
                Toast.makeText(this, getString(R.string.invalid_email_address), Toast.LENGTH_LONG).show();
                return;
            }

            buttonLogin.setEnabled(false);
            buttonLogin.setText(getString(R.string.logging_in));

            SupabaseManager.getInstance().signIn(email, password, new SupabaseManager.AuthCallback() {
                @Override
                public void onSuccess(String userId, String accessToken, String refreshToken) {
                    runOnUiThread(() -> {
                        SessionManager.getInstance(MainActivity.this).saveSession(userId, accessToken, refreshToken);
                        navigateToHome();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        buttonLogin.setEnabled(true);
                        buttonLogin.setText(getString(R.string.login));
                        Toast.makeText(MainActivity.this, getString(R.string.wrong_credentials), Toast.LENGTH_SHORT).show();
                    });
                }
            });
        });
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        String lang = LanguageManager.getLanguage(newBase);
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        android.content.res.Configuration config = new android.content.res.Configuration();
        config.setLocale(locale);
        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }

    private void checkIfUserLoggedIn() {
        SessionManager.getInstance(this).restoreSession();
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

    public static boolean isValidEmail(String email) {
        String regex = "^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$";
        return email.matches(regex);
    }

    private void showForgotPasswordDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.reset_password));

        android.widget.EditText emailInput = new android.widget.EditText(this);
        emailInput.setHint(getString(R.string.enter_your_email));
        emailInput.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailInput.setPadding(48, 24, 48, 24);
        builder.setView(emailInput);

        builder.setPositiveButton(getString(R.string.send), (dialog, which) -> {
            String email = emailInput.getText().toString().trim();
            if (email.isEmpty() || !isValidEmail(email)) {
                Toast.makeText(this, getString(R.string.please_enter_valid_email), Toast.LENGTH_SHORT).show();
                return;
            }

            SupabaseManager.getInstance().resetPassword(email, new SupabaseManager.SimpleCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                            getString(R.string.reset_email_sent),
                            Toast.LENGTH_LONG).show());
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                            getString(R.string.failed_to_send_reset_email),
                            Toast.LENGTH_SHORT).show());
                }
            });
        });

        builder.setNegativeButton(getString(R.string.cancel), null);
        builder.show();
    }

    private void handleDeepLink(Intent intent) {
        if (intent == null || intent.getData() == null) {
            android.util.Log.d("DeepLink", "No data in intent");
            return;
        }

        android.net.Uri data = intent.getData();
        android.util.Log.d("DeepLink", "URI: " + data.toString());
        android.util.Log.d("DeepLink", "Scheme: " + data.getScheme());
        android.util.Log.d("DeepLink", "Host: " + data.getHost());
        android.util.Log.d("DeepLink", "Query: " + data.getQuery());

        if ("aceofbusiness".equals(data.getScheme()) && "reset-password".equals(data.getHost())) {
            String fragment = data.getFragment();
            String accessToken = null;
            if (fragment != null) {
                for (String param : fragment.split("&")) {
                    if (param.startsWith("access_token=")) {
                        accessToken = param.substring("access_token=".length());
                        break;
                    }
                }
            }
            android.util.Log.d("DeepLink", "Access token: " + accessToken);
            if (accessToken != null) {
                showResetPasswordDialog(accessToken);
            }
        }
    }

    private void showResetPasswordDialog(String accessToken) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xFF1A1A1A);
        layout.setPadding(64, 48, 64, 48);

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
        subtitleParams.setMargins(0, 8, 0, 32);
        subtitle.setLayoutParams(subtitleParams);
        layout.addView(subtitle);

        android.widget.EditText passwordInput = new android.widget.EditText(this);
        passwordInput.setHint(getString(R.string.new_password));
        passwordInput.setHintTextColor(0xFF666666);
        passwordInput.setTextColor(0xFFFFFFFF);
        passwordInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT |
                android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordInput.setBackgroundColor(0xFF333333);
        passwordInput.setPadding(32, 24, 32, 24);
        android.widget.LinearLayout.LayoutParams inputParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        inputParams.setMargins(0, 0, 0, 16);
        passwordInput.setLayoutParams(inputParams);
        layout.addView(passwordInput);

        android.widget.Button updateBtn = new android.widget.Button(this);
        Toast.makeText(this, getString(R.string.password_min_length_6), Toast.LENGTH_SHORT).show();
        updateBtn.setTextColor(0xFFFFFFFF);
        updateBtn.setBackgroundColor(0xFF333333);
        updateBtn.setAllCaps(false);
        android.widget.LinearLayout.LayoutParams btnParams =
                new android.widget.LinearLayout.LayoutParams(
                        android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                        android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 8, 0, 0);
        updateBtn.setLayoutParams(btnParams);
        layout.addView(updateBtn);

        builder.setView(layout);
        builder.setCancelable(false);

        android.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(0xFF1A1A1A));
        }

        updateBtn.setOnClickListener(v -> {
            String newPassword = passwordInput.getText().toString().trim();
            if (newPassword.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            updatePassword(accessToken, newPassword);
        });

        dialog.show();
    }

    private void updatePassword(String accessToken, String newPassword) {
        new Thread(() -> {
            try {
                org.json.JSONObject body = new org.json.JSONObject();
                body.put("password", newPassword);

                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url("https://ycoylrscbbnrmbgrsjtg.supabase.co/auth/v1/user")
                        .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inljb3lscnNjYmJucm1iZ3JzanRnIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjQyMjk3NDQsImV4cCI6MjA3OTgwNTc0NH0.6Bov95gMAmxtq2_jPBM-wQWVOv9Mo1q1DrkpURpADbc")
                        .addHeader("Authorization", "Bearer " + accessToken)
                        .addHeader("Content-Type", "application/json")
                        .put(okhttp3.RequestBody.create(body.toString(),
                                okhttp3.MediaType.parse("application/json")))
                        .build();

                okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
                okhttp3.Response response = client.newCall(request).execute();
                String responseBody = response.body().string();
                android.util.Log.e("ResetPassword", "Code: " + response.code() + " Body: " + responseBody);
                boolean success = response.isSuccessful();
                response.close();

                runOnUiThread(() -> {
                    if (success) {
                        Toast.makeText(this, getString(R.string.password_updated_successfully), Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, getString(R.string.failed_to_update_password), Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() ->
                        Toast.makeText(this, getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}