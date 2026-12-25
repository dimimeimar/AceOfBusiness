package com.project.aceofbusiness.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SessionManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.User;
import com.project.aceofbusiness.ui.activities.MainActivity;

import org.json.JSONArray;

public class ProfileFragment extends Fragment {
    private Button manageBusinessesBtn, viewStatisticsBtn, myAppointmentsBtn, deleteAccountBtn;
    private UserManager userManager;
    private TextView appointmentNotificationBadge;

    public ProfileFragment() {
    }

    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        manageBusinessesBtn = view.findViewById(R.id.manageBusinessesBtn);
        viewStatisticsBtn = view.findViewById(R.id.viewStatisticsBtn);
        appointmentNotificationBadge = view.findViewById(R.id.appointmentNotificationBadge);
        myAppointmentsBtn = view.findViewById(R.id.myAppointmentsBtn);
        deleteAccountBtn = view.findViewById(R.id.deleteAccountBtn);

        hideBusinessOwnerFeatures();

        setupButtonListeners();
        loadUserAndUpdateUI();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUserAndUpdateUI();
        checkPendingAppointments();
    }

    private void setupButtonListeners() {
        manageBusinessesBtn.setOnClickListener(v ->
                navigateTo(ManageBusinessesFragment.newInstance(), "manage_businesses_fragment"));

        viewStatisticsBtn.setOnClickListener(v ->
                navigateTo(StatisticsFragment.newInstance(), "statistics_fragment"));

        myAppointmentsBtn.setOnClickListener(v ->
                navigateTo(MyAppointmentsFragment.newInstance(), "my_appointments_fragment"));

        deleteAccountBtn.setOnClickListener(v -> confirmDeleteAccount());
    }

    private void navigateTo(Fragment fragment, String tag) {
        getParentFragmentManager()
                .beginTransaction()
                .setCustomAnimations(
                        android.R.anim.slide_in_left, android.R.anim.slide_out_right,
                        android.R.anim.slide_in_left, android.R.anim.slide_out_right)
                .replace(R.id.fragment_container, fragment, tag)
                .addToBackStack(tag)
                .commit();
    }

    private void loadUserAndUpdateUI() {
        userManager.loadCurrentUser(new UserManager.OnUserLoadedListener() {
            @Override
            public void onUserLoaded(User user) {
                runOnUI(() -> {
                    if (user.isBusinessAccount()) {
                        showBusinessOwnerFeatures();
                        checkPendingAppointments();
                    } else {
                        hideBusinessOwnerFeatures();
                    }
                });
            }

            @Override
            public void onUserLoadFailed(String error) {
                runOnUI(() -> {
                    if (getContext() != null) {
                        Toast.makeText(getContext(), getString(R.string.failed_to_load_user_data, error), Toast.LENGTH_SHORT).show();
                    }
                    hideBusinessOwnerFeatures();
                });
            }
        });
    }

    private void checkPendingAppointments() {
        String currentUserId = userManager.getCurrentUserId();
        if (currentUserId == null) return;

        SupabaseManager.getInstance().select(
                "businesses",
                "owner_id=eq." + currentUserId + "&select=id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) return;

                        StringBuilder ids = new StringBuilder();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                if (i > 0) ids.append(",");
                                ids.append(results.getJSONObject(i).optString("id"));
                            } catch (Exception e) {}
                        }

                        SupabaseManager.getInstance().select(
                                "appointments",
                                "business_id=in.(" + ids + ")&status=eq.pending&select=id",
                                new SupabaseManager.SelectCallback() {
                                    @Override
                                    public void onSuccess(JSONArray results) {
                                        int count = results.length();
                                        if (getActivity() == null) return;
                                        runOnUI(() -> {
                                            if (count > 0) {
                                                appointmentNotificationBadge.setText(String.valueOf(count));
                                                appointmentNotificationBadge.setVisibility(View.VISIBLE);
                                            } else {
                                                appointmentNotificationBadge.setVisibility(View.GONE);
                                            }
                                        });
                                    }
                                    @Override public void onError(String error) {}
                                }
                        );
                    }
                    @Override public void onError(String error) {}
                }
        );
    }

    private void showBusinessOwnerFeatures() {
        if (manageBusinessesBtn != null) manageBusinessesBtn.setVisibility(View.VISIBLE);
        if (viewStatisticsBtn != null) viewStatisticsBtn.setVisibility(View.VISIBLE);
    }

    private void hideBusinessOwnerFeatures() {
        if (manageBusinessesBtn != null) manageBusinessesBtn.setVisibility(View.GONE);
        if (viewStatisticsBtn != null) viewStatisticsBtn.setVisibility(View.GONE);
    }

    private void confirmDeleteAccount() {
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.delete_account))
                .setMessage(getString(R.string.delete_account_message))
                .setPositiveButton(getString(R.string.delete), (dialog, which) -> deleteAccount())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void deleteAccount() {
        android.app.Activity activity = requireActivity();
        deleteAccountBtn.setEnabled(false);
        deleteAccountBtn.setText(getString(R.string.deleting));

        SupabaseManager.getInstance().deleteAccount(new SupabaseManager.SimpleCallback() {
            @Override
            public void onSuccess() {
                activity.runOnUiThread(() -> {
                    SessionManager.getInstance(activity).clearSession();
                    Toast.makeText(activity, activity.getString(R.string.account_deleted), Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(activity, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUI(() -> {
                    deleteAccountBtn.setEnabled(true);
                    deleteAccountBtn.setText(getString(R.string.delete_account));
                    Toast.makeText(getContext(), getString(R.string.delete_account_failed), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void runOnUI(Runnable action) {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }
}