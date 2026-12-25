package com.project.aceofbusiness.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.LanguageManager;

public final class LanguageSheet {
    private static final String[] CODES = {LanguageManager.DEVICE_LANGUAGE, "en", "el", "fr", "es", "it", "de"};
    private static final String[] NAMES = {null, "English", "Ελληνικά", "Français", "Español", "Italiano", "Deutsch"};
    private static final int[] FLAGS = {R.drawable.ic_device_mobile, R.drawable.uk_flag, R.drawable.el_flag,
            R.drawable.fr_flag, R.drawable.spain_flag, R.drawable.it_flag, R.drawable.ge_flag};

    private LanguageSheet() {
    }

    public static String selectedName(Context context) {
        String selected = LanguageManager.getSelectedLanguage();
        for (int i = 1; i < CODES.length; i++) {
            if (CODES[i].equals(selected)) return NAMES[i];
        }
        return context.getString(R.string.device_language);
    }

    public static void show(Context context) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, UiUtils.dp(context, 20), 0, UiUtils.dp(context, 20));

        String selected = LanguageManager.getSelectedLanguage();
        for (int i = 0; i < CODES.length; i++) {
            String code = CODES[i];
            View row = LayoutInflater.from(context).inflate(R.layout.item_language, list, false);
            ((ImageView) row.findViewById(R.id.languageFlag)).setImageResource(FLAGS[i]);
            ((TextView) row.findViewById(R.id.languageName)).setText(
                    NAMES[i] != null ? NAMES[i] : context.getString(R.string.device_language));
            row.findViewById(R.id.languageCheck).setVisibility(code.equals(selected) ? View.VISIBLE : View.INVISIBLE);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (!code.equals(selected)) LanguageManager.setLanguage(code);
            });
            list.addView(row);
        }

        android.widget.ScrollView scroll = new android.widget.ScrollView(context);
        scroll.addView(list);
        dialog.setContentView(scroll);
        dialog.show();
    }
}
