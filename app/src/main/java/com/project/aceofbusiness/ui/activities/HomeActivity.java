package com.project.aceofbusiness.ui.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.onesignal.OneSignal;
import com.project.aceofbusiness.managers.SessionManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.ui.fragments.AboutUsFragment;
import com.project.aceofbusiness.ui.fragments.BusinessDisplayFragment;
import com.project.aceofbusiness.ui.fragments.BusinessesFragment;
import com.project.aceofbusiness.ui.fragments.CategoryFragment;
import com.project.aceofbusiness.ui.fragments.EditPostFragment;
import com.project.aceofbusiness.ui.fragments.FeedFragment;
import com.project.aceofbusiness.ui.fragments.HelpCenterFragment;
import com.project.aceofbusiness.ui.fragments.NotificationsFragment;
import com.project.aceofbusiness.ui.fragments.ProfileFragment;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.ui.fragments.SearchFragment;
import com.project.aceofbusiness.adapters.CategoryAdapter;
import com.project.aceofbusiness.managers.LanguageManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.User;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import org.json.JSONArray;

public class HomeActivity extends BaseActivity  implements
        CategoryAdapter.OnCategoryClickListener,
        BusinessesFragment.OnBussinessSelectedListener,
        NotificationsFragment.OnNotificationsReadListener {

    private Toolbar toolbar;
    private ImageView settingsIcon;
    private UserManager userManager;

    private static final String TAG_CATEGORIES = "categories_fragment";
    private static final String TAG_BUSINESSES = "businesses_fragment";
    private static final String TAG_BUSINESS_DISPLAY = "business_display_fragment";
    private static final String TAG_PROFILE = "profile_fragment";
    private static final String TAG_FEED = "feed_fragment";
    private static final String TAG_SEARCH = "search_fragment";
    private BottomNavigationView bottomNavigation;
    private ImageView notificationIcon;
    private TextView notificationBadge;
    private android.os.Handler pollingHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable pollingRunnable;
    private boolean pushTokenSaved = false;
    private View noConnectionOverlay;
    private android.net.ConnectivityManager connectivityManager;
    private android.net.ConnectivityManager.NetworkCallback networkCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableDarkEdgeToEdge();
        setContentView(R.layout.activity_home);
        applyWindowInsets(findViewById(R.id.home));

        initializeView();
        setupToolbar();
        setupClickListeners();
        setupConnectivityMonitoring();

        userManager = UserManager.getInstance();

        setupBottomNavigation();

        if (isNetworkAvailable()) {
            loadCurrentUser();
        } else {
            showNoConnection();
        }

        if (savedInstanceState == null) {
            loadFeedFragment();
            handleEditPostIntent();
        }

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                FragmentManager fragmentManager = getSupportFragmentManager();
                if (fragmentManager.isStateSaved()) return;

                if (fragmentManager.getBackStackEntryCount() > 0) {
                    fragmentManager.popBackStack();
                } else if (bottomNavigation.getSelectedItemId() != R.id.nav_feed) {
                    navigateToHome();
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleEditPostIntent();
    }

    @Override
    protected void onKeyboardVisibilityChanged(boolean visible) {
        if (bottomNavigation != null) bottomNavigation.setVisibility(visible ? View.GONE : View.VISIBLE);
    }

    private void initializeView() {
        TextView logoText = findViewById(R.id.logoText);
        logoText.setOnClickListener(v -> navigateToHome());
        toolbar = findViewById(R.id.toolbar);
        settingsIcon = findViewById(R.id.settingsIcon);
        bottomNavigation = findViewById(R.id.bottom_navigation);
        notificationIcon = findViewById(R.id.notificationIcon);
        notificationBadge = findViewById(R.id.notificationBadge);
        notificationIcon.setOnClickListener(v -> openNotifications());

        noConnectionOverlay = findViewById(R.id.noConnectionOverlay);
        Button retryConnectionBtn = findViewById(R.id.retryConnectionBtn);
        retryConnectionBtn.setOnClickListener(v -> checkConnectionAndRetry());
    }

    private boolean isNetworkAvailable() {
        if (connectivityManager == null) {
            connectivityManager = (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        }
        android.net.Network network = connectivityManager.getActiveNetwork();
        if (network == null) return false;
        android.net.NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(network);
        return capabilities != null &&
                (capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET));
    }

    private void setupConnectivityMonitoring() {
        connectivityManager = (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        networkCallback = new android.net.ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(android.net.Network network) {
                runOnUiThread(() -> {
                    if (noConnectionOverlay.getVisibility() == View.VISIBLE) onConnectionRestored();
                });
            }

            @Override
            public void onLost(android.net.Network network) {
                runOnUiThread(() -> {
                    if (!isNetworkAvailable()) {
                        showNoConnection();
                    }
                });
            }
        };

        android.net.NetworkRequest request = new android.net.NetworkRequest.Builder()
                .addCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build();
        connectivityManager.registerNetworkCallback(request, networkCallback);
    }

    private void checkConnectionAndRetry() {
        if (isNetworkAvailable()) {
            onConnectionRestored();
        } else {
            Toast.makeText(this, getString(R.string.no_connection_message), Toast.LENGTH_SHORT).show();
        }
    }

    private void onConnectionRestored() {
        hideNoConnection();
        loadCurrentUser();
        if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
            bottomNavigation.setSelectedItemId(bottomNavigation.getSelectedItemId());
        }
    }

    private void showNoConnection() {
        noConnectionOverlay.setVisibility(View.VISIBLE);
    }

    private void hideNoConnection() {
        noConnectionOverlay.setVisibility(View.GONE);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null)
            getSupportActionBar().setDisplayShowTitleEnabled(false);
    }

    private void setupClickListeners() {
        settingsIcon.setOnClickListener(v -> showSettingsMenu());
    }

    private void loadCurrentUser() {
        userManager.loadCurrentUser(new UserManager.OnUserLoadedListener() {
            @Override
            public void onUserLoaded(User user) {
                runOnUiThread(() -> showProfileNavigation());
            }

            @Override
            public void onUserLoadFailed(String error) {
                runOnUiThread(() -> showProfileNavigation());
            }
        });

        OneSignal.getNotifications().requestPermission(false, com.onesignal.Continue.with(r -> {
            if (r.isSuccess()) {
                saveOneSignalPlayerId();
            }
        }));
    }

    private void showProfileNavigation() {
        if (bottomNavigation != null) {
            bottomNavigation.getMenu().findItem(R.id.nav_profile).setVisible(true);
        }
    }

    private void showSettingsMenu() {
        PopupMenu popupMenu = new PopupMenu(this,settingsIcon);
        popupMenu.getMenuInflater().inflate(R.menu.popup_settings_menu, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.menu_language) {
                showLanguageOptions();
                return true;
            } else if (itemId == R.id.menu_about_us) {
                openAboutUs();
                return true;
            } else if (itemId == R.id.menu_help) {
                openHelpCenter();
                return true;
            } else if (itemId == R.id.menu_logout) {
                logout();
                return true;
            }

            return  false;
        });

        popupMenu.show();
    }

    private void showLanguageOptions() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_language_selector, null);
        builder.setView(dialogView);

        android.app.AlertDialog dialog = builder.create();

        LinearLayout englishLayout = dialogView.findViewById(R.id.englishLayout);
        LinearLayout greekLayout = dialogView.findViewById(R.id.greekLayout);
        LinearLayout frenchLayout = dialogView.findViewById(R.id.frenchLayout);
        LinearLayout spanishLayout = dialogView.findViewById(R.id.spanishLayout);
        LinearLayout italianLayout = dialogView.findViewById(R.id.italianLayout);
        LinearLayout germanLayout = dialogView.findViewById(R.id.germanLayout);

        ImageView englishCheckmark = dialogView.findViewById(R.id.englishCheckmark);
        ImageView greekCheckmark = dialogView.findViewById(R.id.greekCheckmark);
        ImageView frenchCheckmark = dialogView.findViewById(R.id.frenchCheckmark);
        ImageView spanishCheckmark = dialogView.findViewById(R.id.spanishCheckmark);
        ImageView italianCheckmark = dialogView.findViewById(R.id.italianCheckmark);
        ImageView germanCheckmark = dialogView.findViewById(R.id.germanCheckmark);

        String currentLang = LanguageManager.getLanguage(this);

        if (currentLang.equals("en")) {
            englishCheckmark.setVisibility(View.VISIBLE);
        } else if (currentLang.equals("el")) {
            greekCheckmark.setVisibility(View.VISIBLE);
        } else if (currentLang.equals("fr")) {
            frenchCheckmark.setVisibility(View.VISIBLE);
        } else if (currentLang.equals("es")) {
            spanishCheckmark.setVisibility(View.VISIBLE);
        } else if (currentLang.equals("it")) {
            italianCheckmark.setVisibility(View.VISIBLE);
        } else if (currentLang.equals("de")) {
            germanCheckmark.setVisibility(View.VISIBLE);
        }

        englishLayout.setOnClickListener(v -> {
            LanguageManager.setLocale(this, "en");
            dialog.dismiss();
            Toast.makeText(this, getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
            LanguageManager.recreateActivity(this);
        });

        greekLayout.setOnClickListener(v -> {
            LanguageManager.setLocale(this, "el");
            dialog.dismiss();
            Toast.makeText(this, getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
            LanguageManager.recreateActivity(this);
        });

        frenchLayout.setOnClickListener(v -> {
            LanguageManager.setLocale(this, "fr");
            dialog.dismiss();
            Toast.makeText(this, getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
            LanguageManager.recreateActivity(this);
        });

        spanishLayout.setOnClickListener(v -> {
            LanguageManager.setLocale(this, "es");
            dialog.dismiss();
            Toast.makeText(this, getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
            LanguageManager.recreateActivity(this);
        });

        italianLayout.setOnClickListener(v -> {
            LanguageManager.setLocale(this, "it");
            dialog.dismiss();
            Toast.makeText(this, getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
            LanguageManager.recreateActivity(this);
        });

        germanLayout.setOnClickListener(v -> {
            LanguageManager.setLocale(this, "de");
            dialog.dismiss();
            Toast.makeText(this, getString(R.string.language_changed), Toast.LENGTH_SHORT).show();
            LanguageManager.recreateActivity(this);
        });

        dialog.show();
    }

    private void openAboutUs() {
        AboutUsFragment fragment = AboutUsFragment.newInstance();
        replaceFragment(fragment, "about_us_fragment");
    }

    private void openHelpCenter() {
        HelpCenterFragment fragment = HelpCenterFragment.newInstance();
        replaceFragment(fragment, "help_center_fragment");
    }

    private void logout() {
        String playerId = OneSignal.getUser().getPushSubscription().getId();
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (playerId != null && !playerId.isEmpty() && currentUserId != null) {
            SupabaseManager.getInstance().delete("user_push_tokens",
                    "user_id=eq." + currentUserId + "&onesignal_player_id=eq." + playerId,
                    new SupabaseManager.SimpleCallback() {
                        @Override public void onSuccess() {}
                        @Override public void onError(String error) {}
                    });
        }
        SupabaseManager.getInstance().signOut();
        SessionManager.getInstance(this).clearSession();
        openLogin();
    }

    private void loadCategoriesFragment() {
        showRootFragment(CategoryFragment.newInstance("", ""), TAG_CATEGORIES);
    }

    private void loadProfileFragment() {
        showRootFragment(ProfileFragment.newInstance(), TAG_PROFILE);
    }

    private void navigateToHome() {
        bottomNavigation.setSelectedItemId(R.id.nav_feed);
    }

    private void showRootFragment(Fragment fragment, String tag) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        if (fragmentManager.isStateSaved()) return;
        fragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fragmentManager.beginTransaction()
                .replace(R.id.fragment_container, fragment, tag)
                .commit();
    }

    private void replaceFragment(Fragment fragment, String tagCategories) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        if (fragmentManager.isStateSaved()) return;
        FragmentTransaction transaction = fragmentManager.beginTransaction();

        transaction.setCustomAnimations(
                android.R.anim.slide_in_left,
                android.R.anim.slide_out_right,
                android.R.anim.slide_in_left,
                android.R.anim.slide_out_right
        );

        transaction.replace(R.id.fragment_container , fragment , tagCategories);
        transaction.addToBackStack(tagCategories);
        transaction.commit();
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_feed) {
                loadFeedFragment();
                return true;
            } else if (itemId == R.id.nav_search) {
                loadSearchFragment();
                return true;
            } else if (itemId == R.id.nav_categories) {
                loadCategoriesFragment();
                return true;
            } else if (itemId == R.id.nav_profile) {
                loadProfileFragment();
                return true;
            }

            return false;
        });
    }

    private void loadFeedFragment() {
        showRootFragment(FeedFragment.newInstance(), TAG_FEED);
    }

    private void loadSearchFragment() {
        showRootFragment(SearchFragment.newInstance(), TAG_SEARCH);
    }

    @Override
    public void onCategoryClick(String category, int categoryIndex) {
        BusinessesFragment fragment = BusinessesFragment.newInstance(category, categoryIndex);
        replaceFragment(fragment, TAG_BUSINESSES);
    }

    @Override
    public void onBusinessSelected(Business business) {
        if (business == null) {
            Toast.makeText(this, getString(R.string.business_is_null), Toast.LENGTH_SHORT).show();
            return;
        }

        BusinessDisplayFragment fragment = BusinessDisplayFragment.newInstance(business);
        replaceFragment(fragment , TAG_BUSINESS_DISPLAY);
    }

    private void handleEditPostIntent() {
        Intent intent = getIntent();
        if (intent.getBooleanExtra("openEditPost", false)) {
            String postId = intent.getStringExtra("postId");
            String caption = intent.getStringExtra("caption");
            String imageUrl = intent.getStringExtra("imageUrl");

            EditPostFragment fragment = EditPostFragment.newInstance(postId, caption, imageUrl);
            intent.removeExtra("openEditPost");
            replaceFragment(fragment, "edit_post_fragment");
        }
    }

    private void saveOneSignalPlayerId() {
        if (pushTokenSaved) return;
        String playerId = OneSignal.getUser().getPushSubscription().getId();
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (playerId == null || playerId.isEmpty() || currentUserId == null) return;
        pushTokenSaved = true;

        SupabaseManager.getInstance().select("user_push_tokens",
                "user_id=eq." + currentUserId + "&onesignal_player_id=eq." + playerId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) insertPushToken(currentUserId, playerId);
                    }

                    @Override
                    public void onError(String error) {
                        pushTokenSaved = false;
                    }
                });
    }

    private void insertPushToken(String userId, String playerId) {
        try {
            org.json.JSONObject data = new org.json.JSONObject();
            data.put("user_id", userId);
            data.put("onesignal_player_id", playerId);

            SupabaseManager.getInstance().insert("user_push_tokens", data,
                    new SupabaseManager.DbCallback() {
                        @Override public void onSuccess(org.json.JSONObject result) {}
                        @Override public void onError(String error) {}
                    });
        } catch (Exception e) {
            pushTokenSaved = false;
        }
    }

    private void openNotifications() {
        NotificationsFragment fragment = NotificationsFragment.newInstance();
        replaceFragment(fragment, "notifications_fragment");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUnreadCount();
        startPolling();
    }

    private void startPolling() {
        pollingRunnable = new Runnable() {
            @Override
            public void run() {
                loadUnreadCount();
                saveOneSignalPlayerId();
                pollingHandler.postDelayed(this, 30000);
            }
        };
        pollingHandler.postDelayed(pollingRunnable, 30000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pollingRunnable != null) pollingHandler.removeCallbacks(pollingRunnable);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (connectivityManager != null && networkCallback != null) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception e) {}
        }
    }

    private void loadUnreadCount() {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null) return;

        SupabaseManager.getInstance().select(
                "notifications",
                "user_id=eq." + currentUserId + "&is_read=eq.false&select=id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        int count = results.length();
                        runOnUiThread(() -> {
                            if (count > 0) {
                                notificationBadge.setVisibility(View.VISIBLE);
                                notificationBadge.setText(count > 9 ? "9+" : String.valueOf(count));
                            } else {
                                notificationBadge.setVisibility(View.GONE);
                            }
                        });
                    }
                    @Override public void onError(String error) {}
                }
        );
    }

    @Override
    public void onNotificationsRead() {
        loadUnreadCount();
    }
}
