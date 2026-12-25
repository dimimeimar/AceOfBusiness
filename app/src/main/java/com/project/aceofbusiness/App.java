package com.project.aceofbusiness;

import android.app.Application;

import com.onesignal.OneSignal;
import com.project.aceofbusiness.managers.SessionManager;

public class App extends Application {
    private static final String ONESIGNAL_APP_ID = "507e6152-d3cb-4ea3-bc48-bbb2e1cf5698";

    @Override
    public void onCreate() {
        super.onCreate();
        SessionManager.getInstance(this).restoreSession();
        OneSignal.initWithContext(this, ONESIGNAL_APP_ID);
    }
}
