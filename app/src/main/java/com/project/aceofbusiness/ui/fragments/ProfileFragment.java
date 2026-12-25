package com.project.aceofbusiness.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SessionManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.User;
import com.project.aceofbusiness.ui.activities.HomeActivity;
import com.project.aceofbusiness.ui.activities.MainActivity;
import com.project.aceofbusiness.utils.AppCache;
import com.project.aceofbusiness.utils.BusinessMapper;
import com.project.aceofbusiness.utils.CategoryUtils;
import com.project.aceofbusiness.utils.JsonUtils;
import com.project.aceofbusiness.utils.LanguageSheet;
import com.project.aceofbusiness.utils.Screens;
import com.project.aceofbusiness.utils.UiUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends BaseFragment {
    private static final int MAX_FOLLOWING_SHOWN = 100;

    private TextView initialTV, nameTV, emailTV;
    private TextView followingCountTV, appointmentsCountTV, businessesCountTV;
    private View ownerSection, businessesStat, manageAppointmentsRow, statisticsRow;
    private View followingScroll, emptyFollowingTV;
    private LinearLayout ownBusinessesContainer, followingContainer;
    private Button deleteAccountBtn;
    private final UserManager userManager = UserManager.getInstance();

    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        initialTV = view.findViewById(R.id.profileInitialTV);
        nameTV = view.findViewById(R.id.profileNameTV);
        emailTV = view.findViewById(R.id.profileEmailTV);
        followingCountTV = view.findViewById(R.id.followingCountTV);
        appointmentsCountTV = view.findViewById(R.id.appointmentsCountTV);
        businessesCountTV = view.findViewById(R.id.businessesCountTV);
        ownerSection = view.findViewById(R.id.ownerSection);
        businessesStat = view.findViewById(R.id.businessesStat);
        ownBusinessesContainer = view.findViewById(R.id.ownBusinessesContainer);
        followingContainer = view.findViewById(R.id.followingContainer);
        followingScroll = view.findViewById(R.id.followingScroll);
        emptyFollowingTV = view.findViewById(R.id.emptyFollowingTV);
        manageAppointmentsRow = view.findViewById(R.id.manageAppointmentsRow);
        statisticsRow = view.findViewById(R.id.statisticsRow);
        deleteAccountBtn = view.findViewById(R.id.deleteAccountBtn);

        setupRows(view);
        showUser(userManager.getCurrentUser());
        showOwnBusinesses(AppCache.getOwnBusinesses());
        if (!AppCache.getFollowing().isEmpty()) showFollowing(AppCache.getFollowing());
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadUser();
        loadFollowing();
        loadAppointmentsCount();
    }

    private void setupRows(View view) {
        View myAppointments = view.findViewById(R.id.myAppointmentsRow);
        View language = view.findViewById(R.id.languageRow);
        View.OnClickListener openMyAppointments = v -> open(MyAppointmentsFragment.newInstance(), "my_appointments_fragment");

        UiUtils.bindRow(myAppointments, R.drawable.ic_calendar, getString(R.string.my_appointments), openMyAppointments);
        view.findViewById(R.id.appointmentsStat).setOnClickListener(openMyAppointments);
        UiUtils.bindRow(manageAppointmentsRow, R.drawable.ic_calendar_check, getString(R.string.manage_appointments),
                v -> open(ManageAppointmentsFragment.newInstance(), "manage_appointments_fragment"));
        UiUtils.bindRow(statisticsRow, R.drawable.ic_chart_bar, getString(R.string.view_statistics),
                v -> open(StatisticsFragment.newInstance(), "statistics_fragment"));
        UiUtils.bindRow(language, R.drawable.ic_language, getString(R.string.language),
                v -> LanguageSheet.show(requireActivity()));
        UiUtils.setRowValue(language, LanguageSheet.selectedName(requireContext()));
        UiUtils.bindRow(view.findViewById(R.id.helpRow), R.drawable.ic_help_circle, getString(R.string.help_center),
                v -> open(HelpCenterFragment.newInstance(), "help_center_fragment"));
        UiUtils.bindRow(view.findViewById(R.id.aboutRow), R.drawable.ic_info_circle, getString(R.string.about_us),
                v -> open(AboutUsFragment.newInstance(), "about_us_fragment"));
        UiUtils.bindRow(view.findViewById(R.id.logoutRow), R.drawable.ic_logout, getString(R.string.logout),
                v -> confirmLogout());
        view.findViewById(R.id.logoutRow).findViewById(R.id.rowChevron).setVisibility(View.GONE);

        view.findViewById(R.id.createPostBtn).setOnClickListener(v ->
                open(CreatePostFragment.newInstance(null), "create_post_fragment"));
        view.findViewById(R.id.editNameButton).setOnClickListener(v -> showEditName());
        deleteAccountBtn.setOnClickListener(v -> confirmDeleteAccount());
    }

    private void open(Fragment fragment, String tag) {
        Screens.open(getParentFragmentManager(), fragment, tag);
    }

    private void showUser(User user) {
        boolean owner = user != null && user.isBusinessAccount();
        ownerSection.setVisibility(owner ? View.VISIBLE : View.GONE);
        businessesStat.setVisibility(owner ? View.VISIBLE : View.GONE);
        manageAppointmentsRow.setVisibility(owner ? View.VISIBLE : View.GONE);
        statisticsRow.setVisibility(owner ? View.VISIBLE : View.GONE);
        if (user == null) return;

        String email = user.getEmail() != null ? user.getEmail() : "";
        String name = user.getDisplayName();
        if (name == null || name.isEmpty()) name = email.split("@")[0];
        nameTV.setText(name);
        emailTV.setText(email);
        initialTV.setText(UiUtils.initial(name));
    }

    private void loadUser() {
        userManager.loadCurrentUser(new UserManager.OnUserLoadedListener() {
            @Override
            public void onUserLoaded(User user) {
                runOnUI(() -> {
                    showUser(user);
                    if (user.isBusinessAccount()) loadOwnBusinesses();
                });
            }

            @Override
            public void onUserLoadFailed(String error) {
                runOnUI(() -> Toast.makeText(getContext(),
                        getString(R.string.failed_to_load_user_data, error), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void loadOwnBusinesses() {
        SupabaseManager.getInstance().select("businesses",
                "owner_id=eq." + userManager.getCurrentUserId() + "&order=name.asc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            List<Business> businesses = BusinessMapper.fromJson(requireContext(), results);
                            AppCache.setOwnBusinesses(businesses);
                            showOwnBusinesses(businesses);
                            loadPendingAppointments(businesses);
                        });
                    }

                    @Override
                    public void onError(String error) {}
                });
    }

    private void showOwnBusinesses(List<Business> businesses) {
        businessesCountTV.setText(String.valueOf(businesses.size()));
        ownBusinessesContainer.removeAllViews();
        for (Business business : businesses) {
            addTile(ownBusinessesContainer, business);
        }
        View add = getLayoutInflater().inflate(R.layout.item_business_add, ownBusinessesContainer, false);
        add.findViewById(R.id.addBusinessTile).setOnClickListener(v ->
                open(CreateBusinessFragment.newInstance(), "create_business_fragment"));
        ownBusinessesContainer.addView(add);
    }

    private void addTile(LinearLayout container, Business business) {
        View tile = getLayoutInflater().inflate(R.layout.item_business_tile, container, false);
        UiUtils.loadLogo(tile.findViewById(R.id.tileImage), business.getProfileImageUrl(), business.getName());
        ((TextView) tile.findViewById(R.id.tileName)).setText(business.getName());
        ((TextView) tile.findViewById(R.id.tileCaption)).setText(CategoryUtils.display(business.getCategory()));
        tile.setOnClickListener(v -> open(BusinessDisplayFragment.newInstance(business), "business_display_fragment"));
        container.addView(tile);
    }

    private void loadPendingAppointments(List<Business> businesses) {
        if (businesses.isEmpty()) {
            UiUtils.setRowBadge(manageAppointmentsRow, 0);
            return;
        }
        List<String> ids = new ArrayList<>();
        for (Business business : businesses) ids.add(business.getId());

        SupabaseManager.getInstance().select("appointments",
                "business_id=in.(" + String.join(",", ids) + ")&status=eq.pending&select=id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> UiUtils.setRowBadge(manageAppointmentsRow, results.length()));
                    }

                    @Override
                    public void onError(String error) {}
                });
    }

    private void loadFollowing() {
        String userId = userManager.getCurrentUserId();
        if (userId == null) return;
        SupabaseManager.getInstance().select("follows", "follower_id=eq." + userId + "&select=business_id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        List<String> ids = new ArrayList<>();
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row != null && ids.size() < MAX_FOLLOWING_SHOWN) ids.add(JsonUtils.string(row, "business_id"));
                        }
                        runOnUI(() -> {
                            followingCountTV.setText(String.valueOf(results.length()));
                            loadFollowedBusinesses(ids);
                        });
                    }

                    @Override
                    public void onError(String error) {}
                });
    }

    private void loadFollowedBusinesses(List<String> ids) {
        if (ids.isEmpty()) {
            AppCache.setFollowing(new ArrayList<>());
            showFollowing(new ArrayList<>());
            return;
        }
        SupabaseManager.getInstance().select("businesses", "id=in.(" + String.join(",", ids) + ")&order=name.asc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            List<Business> businesses = BusinessMapper.fromJson(requireContext(), results);
                            AppCache.setFollowing(businesses);
                            showFollowing(businesses);
                        });
                    }

                    @Override
                    public void onError(String error) {}
                });
    }

    private void showFollowing(List<Business> businesses) {
        followingScroll.setVisibility(businesses.isEmpty() ? View.GONE : View.VISIBLE);
        emptyFollowingTV.setVisibility(businesses.isEmpty() ? View.VISIBLE : View.GONE);
        if (!businesses.isEmpty()) followingCountTV.setText(String.valueOf(businesses.size()));
        followingContainer.removeAllViews();
        for (Business business : businesses) addTile(followingContainer, business);
    }

    private void loadAppointmentsCount() {
        String userId = userManager.getCurrentUserId();
        if (userId == null) return;
        SupabaseManager.getInstance().select("appointments", "user_id=eq." + userId + "&select=id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> appointmentsCountTV.setText(String.valueOf(results.length())));
                    }

                    @Override
                    public void onError(String error) {}
                });
    }

    private void showEditName() {
        EditText input = new EditText(requireContext());
        input.setText(nameTV.getText());
        input.setSingleLine(true);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        input.setBackgroundResource(R.drawable.edittext_selector);
        int side = UiUtils.dp(requireContext(), 16);
        int vertical = UiUtils.dp(requireContext(), 14);
        input.setPadding(side, vertical, side, vertical);

        FrameLayout frame = new FrameLayout(requireContext());
        frame.setPadding(UiUtils.dp(requireContext(), 24), vertical, UiUtils.dp(requireContext(), 24), 0);
        frame.addView(input);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.edit_name)
                .setView(frame)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) saveName(name);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveName(String name) {
        try {
            JSONObject data = new JSONObject();
            data.put("display_name", name);
            SupabaseManager.getInstance().update("users", "id=eq." + userManager.getCurrentUserId(), data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            runOnUI(() -> {
                                User user = userManager.getCurrentUser();
                                if (user != null) {
                                    user.setDisplayName(name);
                                    showUser(user);
                                }
                                Toast.makeText(getContext(), getString(R.string.name_updated), Toast.LENGTH_SHORT).show();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUI(() -> Toast.makeText(getContext(),
                                    getString(R.string.name_update_failed), Toast.LENGTH_LONG).show());
                        }
                    });
        } catch (org.json.JSONException e) {
            Toast.makeText(getContext(), getString(R.string.name_update_failed), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.logout)
                .setMessage(R.string.logout_question)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    if (getActivity() instanceof HomeActivity) ((HomeActivity) getActivity()).logout();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmDeleteAccount() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_account)
                .setMessage(R.string.delete_account_message)
                .setPositiveButton(R.string.delete, (dialog, which) -> deleteAccount())
                .setNegativeButton(R.string.cancel, null)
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
}
