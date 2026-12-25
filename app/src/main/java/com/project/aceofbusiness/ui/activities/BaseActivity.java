package com.project.aceofbusiness.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.LanguageManager;
import com.project.aceofbusiness.managers.SessionManager;

import java.util.Locale;

public class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        String lang = LanguageManager.getLanguage(newBase);
        Locale locale = new Locale(lang);
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.setLocale(locale);
        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }

    @Override
    protected void onResume() {
        super.onResume();
        SessionManager session = SessionManager.getInstance(this);
        if (!requiresSession()) return;
        if (session.hasSession()) {
            session.setExpiredListener(this::openLoginAfterExpiry);
        } else {
            openLoginAfterExpiry();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        SessionManager.getInstance(this).setExpiredListener(null);
    }

    protected boolean requiresSession() {
        return true;
    }

    protected boolean isAlive() {
        return !isFinishing() && !isDestroyed();
    }

    private void openLoginAfterExpiry() {
        if (isFinishing()) return;
        Toast.makeText(this, getString(R.string.session_expired), Toast.LENGTH_LONG).show();
        openLogin();
    }

    protected void openLogin() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    protected void enableDarkEdgeToEdge() {
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT));
    }

    protected void applyWindowInsets(View root) {
        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            int keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            v.setPadding(left + bars.left, top + bars.top, right + bars.right,
                    bottom + Math.max(bars.bottom, keyboard));
            onKeyboardVisibilityChanged(keyboard > bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    protected void onKeyboardVisibilityChanged(boolean visible) {
    }
}
