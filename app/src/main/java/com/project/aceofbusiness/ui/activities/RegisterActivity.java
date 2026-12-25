package com.project.aceofbusiness.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SessionManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;

public class RegisterActivity extends BaseActivity {
    private EditText editTextRegisterUsername, editTextRegisterPassword;
    private Button buttonRegister;
    private CheckBox isBusinessAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        isBusinessAccount = findViewById(R.id.isBusinessAccount);
        editTextRegisterUsername = findViewById(R.id.editTextRegisterUsername);
        editTextRegisterPassword = findViewById(R.id.editTextRegisterPassword);
        buttonRegister = findViewById(R.id.buttonRegister);

        buttonRegister.setOnClickListener(v -> {
            String email = editTextRegisterUsername.getText().toString().trim();
            String password = editTextRegisterPassword.getText().toString().trim();
            boolean isBusiness = isBusinessAccount.isChecked();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, getString(R.string.please_fill_all_fields), Toast.LENGTH_LONG).show();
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

            buttonRegister.setEnabled(false);
            buttonRegister.setText(getString(R.string.registering));

            String displayName = email.split("@")[0];

            SupabaseManager.getInstance().signUp(email, password, displayName, new SupabaseManager.AuthCallback() {
                @Override
                public void onSuccess(String userId, String accessToken, String refreshToken) {
                    UserManager.getInstance().createUserProfile(
                            userId, email, displayName, isBusiness,
                            new UserManager.OnUserLoadedListener() {
                                @Override
                                public void onUserLoaded(com.project.aceofbusiness.models.User user) {
                                    runOnUiThread(() -> {
                                        SessionManager.getInstance(RegisterActivity.this).saveSession(userId, accessToken, refreshToken);
                                        Toast.makeText(RegisterActivity.this, getString(R.string.registration_success), Toast.LENGTH_LONG).show();
                                        navigateToHome();
                                    });
                                }

                                @Override
                                public void onUserLoadFailed(String error) {
                                    runOnUiThread(() -> {
                                        buttonRegister.setEnabled(true);
                                        buttonRegister.setText(getString(R.string.register));
                                        Toast.makeText(RegisterActivity.this, getString(R.string.failed_to_save_user_data, error), Toast.LENGTH_LONG).show();
                                    });
                                }
                            }
                    );
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        buttonRegister.setEnabled(true);
                        buttonRegister.setText(getString(R.string.register));
                        Toast.makeText(RegisterActivity.this, getString(R.string.registration_failed, error), Toast.LENGTH_LONG).show();
                    });
                }
            });
        });
    }

    public static boolean isValidEmail(String email) {
        String regex = "^[\\w-\\.]+@([\\w-]+\\.)+[\\w-]{2,4}$";
        return email.matches(regex);
    }

    private void navigateToHome() {
        Intent intent = new Intent(RegisterActivity.this, HomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}