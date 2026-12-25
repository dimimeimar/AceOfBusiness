package com.project.aceofbusiness.utils;

import android.os.SystemClock;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.project.aceofbusiness.R;

public final class Screens {
    private static final long DOUBLE_TAP_MS = 350;
    private static long lastOpenedAt = 0;

    private Screens() {
    }

    public static void open(FragmentManager fragmentManager, Fragment fragment, String tag) {
        long now = SystemClock.elapsedRealtime();
        if (fragmentManager.isStateSaved() || now - lastOpenedAt < DOUBLE_TAP_MS) return;
        lastOpenedAt = now;

        fragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.screen_enter, R.anim.screen_exit,
                        R.anim.screen_pop_enter, R.anim.screen_pop_exit)
                .replace(R.id.fragment_container, fragment, tag)
                .addToBackStack(tag)
                .commit();
    }

    public static void showRoot(FragmentManager fragmentManager, Fragment fragment, String tag) {
        if (fragmentManager.isStateSaved()) return;
        fragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .setCustomAnimations(R.anim.tab_enter, R.anim.tab_exit)
                .replace(R.id.fragment_container, fragment, tag)
                .commit();
    }
}
