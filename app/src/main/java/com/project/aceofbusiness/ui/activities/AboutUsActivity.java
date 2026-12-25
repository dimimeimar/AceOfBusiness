package com.project.aceofbusiness.ui.activities;

import android.os.Bundle;

import com.project.aceofbusiness.R;

public class AboutUsActivity extends BaseActivity  {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableDarkEdgeToEdge();
        setContentView(R.layout.activity_about_us);
        applyWindowInsets(findViewById(R.id.main));
    }

    @Override
    protected boolean requiresSession() {
        return false;
    }
}
