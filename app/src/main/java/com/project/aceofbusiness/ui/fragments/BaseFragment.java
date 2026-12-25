package com.project.aceofbusiness.ui.fragments;

import android.os.Looper;

import androidx.fragment.app.Fragment;

public class BaseFragment extends Fragment {
    private boolean popWhenResumed = false;

    protected void runOnUI(Runnable action) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            android.app.Activity activity = getActivity();
            if (activity != null) activity.runOnUiThread(() -> runOnUI(action));
            return;
        }
        if (isAdded() && getView() != null) action.run();
    }

    protected void closeScreen() {
        if (!isAdded()) return;
        if (getParentFragmentManager().isStateSaved()) {
            popWhenResumed = true;
        } else {
            getParentFragmentManager().popBackStack();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (popWhenResumed) {
            popWhenResumed = false;
            getParentFragmentManager().popBackStack();
        }
    }
}
