package com.project.aceofbusiness.ui.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;
import com.project.aceofbusiness.ui.activities.FollowersListActivity;
import com.project.aceofbusiness.ui.activities.PostDetailsActivity;
import com.project.aceofbusiness.utils.DateUtils;
import com.project.aceofbusiness.utils.JsonUtils;
import com.project.aceofbusiness.utils.UiUtils;
import com.project.aceofbusiness.utils.Screens;
import com.project.aceofbusiness.utils.CategoryUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BusinessDisplayFragment extends BaseFragment {
    private static final String ARG_BUSINESS_ID = "business_id";
    private static final String ARG_ACCEPTS_APPOINTMENTS = "accepts_appointments";
    private static final String ARG_OWNER_ID = "owner_id";
    private static final String ARG_BUSINESS_NAME = "business_name";
    private static final String ARG_BUSINESS_DESCRIPTION = "business_description";
    private static final String ARG_BUSINESS_ADDRESS = "business_address";
    private static final String ARG_BUSINESS_PHONE = "business_phone";
    private static final String ARG_BUSINESS_EMAIL = "business_email";
    private static final String ARG_BUSINESS_CATEGORY = "business_category";
    private static final String ARG_BUSINESS_CATEGORY_INDEX = "business_category_index";
    private static final String ARG_BUSINESS_FOLLOWERS = "business_followers";
    private static final String ARG_BUSINESS_RATING = "business_rating";
    private static final String ARG_BUSINESS_RATING_COUNT = "business_rating_count";
    private static final String ARG_BUSINESS_PROFILE_IMAGE = "business_profile_image";

    private Business business;
    private ImageView businessProfileImage;
    private TextView businessNameTV, businessCategoryTV;
    private TextView followersCount, starsCount, postsCount, businessDescriptionTV;
    private Button followButton;
    private View phoneRow, emailRow, addressRow;
    private Button rateButton;
    private Button bookAppointmentButton;
    private TextView ratingCountText;
    private LinearLayout postsContainer;

    private List<Post> businessPosts;
    private boolean isFollowing = false;
    private boolean followStateLoaded = false;
    private String followId = null;

    public BusinessDisplayFragment() {
    }

    public static BusinessDisplayFragment newInstance(Business business) {
        BusinessDisplayFragment fragment = new BusinessDisplayFragment();
        Bundle args = new Bundle();
        args.putString(ARG_BUSINESS_ID, business.getId());
        args.putString(ARG_OWNER_ID, business.getOwnerId());
        args.putBoolean(ARG_ACCEPTS_APPOINTMENTS, business.acceptsAppointments());
        args.putString(ARG_BUSINESS_NAME, business.getName());
        args.putString(ARG_BUSINESS_DESCRIPTION, business.getDescription());
        args.putString(ARG_BUSINESS_ADDRESS, business.getAddress());
        args.putString(ARG_BUSINESS_PHONE, business.getPhone());
        args.putString(ARG_BUSINESS_EMAIL, business.getEmail());
        args.putString(ARG_BUSINESS_CATEGORY, business.getCategory());
        args.putInt(ARG_BUSINESS_CATEGORY_INDEX, business.getCategoryIndex());
        args.putInt(ARG_BUSINESS_FOLLOWERS, business.getFollowers());
        args.putInt(ARG_BUSINESS_RATING, business.getRating());
        args.putInt(ARG_BUSINESS_RATING_COUNT, business.getRatingCount());
        args.putString(ARG_BUSINESS_PROFILE_IMAGE, business.getProfileImageUrl());
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        businessPosts = new ArrayList<>();

        if (getArguments() != null) {
            business = new Business();
            business.setId(getArguments().getString(ARG_BUSINESS_ID));
            business.setOwnerId(getArguments().getString(ARG_OWNER_ID));
            business.setAcceptsAppointments(getArguments().getBoolean(ARG_ACCEPTS_APPOINTMENTS, true));
            business.setName(getArguments().getString(ARG_BUSINESS_NAME));
            business.setDescription(getArguments().getString(ARG_BUSINESS_DESCRIPTION));
            business.setAddress(getArguments().getString(ARG_BUSINESS_ADDRESS));
            business.setPhone(getArguments().getString(ARG_BUSINESS_PHONE));
            business.setEmail(getArguments().getString(ARG_BUSINESS_EMAIL));
            business.setCategoryIndex(getArguments().getInt(ARG_BUSINESS_CATEGORY_INDEX, -1));
            business.setCategory(CategoryUtils.label(requireContext(),
                    business.getCategoryIndex(), getArguments().getString(ARG_BUSINESS_CATEGORY)));
            business.setFollowers(getArguments().getInt(ARG_BUSINESS_FOLLOWERS, 0));
            business.setRating(getArguments().getInt(ARG_BUSINESS_RATING, 0));
            business.setRatingCount(getArguments().getInt(ARG_BUSINESS_RATING_COUNT, 0));
            business.setProfileImageUrl(getArguments().getString(ARG_BUSINESS_PROFILE_IMAGE));
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_business_display, container, false);
        initializeViews(view);
        populateBusinessInfo();
        setupClickListeners();
        if (followStateLoaded) updateFollowButton();
        if (!businessPosts.isEmpty()) {
            postsCount.setText(String.valueOf(businessPosts.size()));
            populatePostsGrid();
        }
        checkIfFollowing();
        refreshBusinessRating(false);
        setupFollowButton();
        loadBusinessPosts();
        refreshBusiness();
        return view;
    }

    private void initializeViews(View view) {
        businessProfileImage = view.findViewById(R.id.businessProfileImage);
        businessNameTV = view.findViewById(R.id.businessNameTV);
        businessCategoryTV = view.findViewById(R.id.businessCategoryTV);
        followersCount = view.findViewById(R.id.followersCount);
        starsCount = view.findViewById(R.id.starsCount);
        followButton = view.findViewById(R.id.followButton);
        ratingCountText = view.findViewById(R.id.ratingCountText);
        rateButton = view.findViewById(R.id.rateButton);
        bookAppointmentButton = view.findViewById(R.id.bookAppointmentButton);
        postsContainer = view.findViewById(R.id.postsContainer);
        postsCount = view.findViewById(R.id.postsCount);
        businessDescriptionTV = view.findViewById(R.id.businessDescriptionTV);
        phoneRow = view.findViewById(R.id.phoneRow);
        emailRow = view.findViewById(R.id.emailRow);
        addressRow = view.findViewById(R.id.addressRow);
        setupOwnerActions(view);
    }

    private void setupOwnerActions(View view) {
        String currentUserId = UserManager.getInstance().getCurrentUserId();
        boolean owner = currentUserId != null && business != null && currentUserId.equals(business.getOwnerId());
        view.findViewById(R.id.ownerActions).setVisibility(owner ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.visitorActions).setVisibility(owner ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.followersStat).setOnClickListener(v -> showFollowersList());
        view.findViewById(R.id.ratingStat).setOnClickListener(v -> showRatingsDialog());
        if (!owner) return;
        view.findViewById(R.id.ownerPostButton).setOnClickListener(v -> Screens.open(getParentFragmentManager(),
                CreatePostFragment.newInstance(business.getId()), "create_post_fragment"));
        view.findViewById(R.id.ownerEditButton).setOnClickListener(v -> Screens.open(getParentFragmentManager(),
                EditBusinessFragment.newInstance(business.getId()), "edit_business_fragment"));
    }

    private void refreshBusiness() {
        if (business == null || business.getId() == null) return;
        SupabaseManager.getInstance().select("businesses", "id=eq." + business.getId(), new SupabaseManager.SelectCallback() {
            @Override
            public void onSuccess(JSONArray results) {
                runOnUI(() -> {
                    JSONObject row = results.optJSONObject(0);
                    if (row == null) return;
                    Business updated = com.project.aceofbusiness.utils.BusinessMapper.fromJson(requireContext(), row);
                    updated.setFollowers(business.getFollowers());
                    updated.setRating(business.getRating());
                    updated.setRatingCount(business.getRatingCount());
                    boolean ownerChanged = !java.util.Objects.equals(updated.getOwnerId(), business.getOwnerId());
                    business = updated;
                    populateBusinessInfo();
                    if (ownerChanged) setupOwnerActions(requireView());
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void bindContactRow(View row, int icon, String value, Runnable action) {
        boolean hasValue = value != null && !value.isEmpty();
        row.setVisibility(hasValue ? View.VISIBLE : View.GONE);
        if (hasValue) UiUtils.bindRow(row, icon, value, v -> action.run());
    }

    private void populateBusinessInfo() {
        if (business == null) return;

        if (businessNameTV != null) businessNameTV.setText(business.getName() != null ? business.getName() : getString(R.string.unknown_business));
        if (businessCategoryTV != null) businessCategoryTV.setText(CategoryUtils.display(business.getCategory()));
        if (followersCount != null) followersCount.setText(String.valueOf(business.getFollowers()));

        updateRatingDisplay();
        bookAppointmentButton.setVisibility(business.acceptsAppointments() ? View.VISIBLE : View.GONE);

        UiUtils.loadLogo(businessProfileImage, business.getProfileImageUrl(), business.getName());

        String description = business.getDescription();
        businessDescriptionTV.setText(description);
        businessDescriptionTV.setVisibility(description == null || description.isEmpty() ? View.GONE : View.VISIBLE);
        bindContactRow(phoneRow, R.drawable.ic_phone, business.getPhone(), this::makePhoneCall);
        bindContactRow(emailRow, R.drawable.ic_mail, business.getEmail(), this::sendEmail);
        bindContactRow(addressRow, R.drawable.ic_map_pin, business.getAddress(), this::openDirections);
    }

    private void setupClickListeners() {
        if (rateButton != null) rateButton.setOnClickListener(v -> showRatingDialog());
        if (bookAppointmentButton != null) bookAppointmentButton.setOnClickListener(v -> bookAppointment());
        businessDescriptionTV.setOnClickListener(v -> businessDescriptionTV.setMaxLines(
                businessDescriptionTV.getMaxLines() == 3 ? Integer.MAX_VALUE : 3));
        if (businessProfileImage != null) {
            businessProfileImage.setOnClickListener(v -> {
                if (business != null && business.getProfileImageUrl() != null && !business.getProfileImageUrl().isEmpty()) {
                    showImagePreview(business.getProfileImageUrl());
                }
            });
        }
    }

    private void showImagePreview(String imageUrl) {
        ImagePreviewFragment fragment = ImagePreviewFragment.newInstance(imageUrl);
        android.app.Activity activity = getActivity();
        if (activity instanceof androidx.appcompat.app.AppCompatActivity) {
            ((androidx.appcompat.app.AppCompatActivity) activity).getSupportFragmentManager()
                    .beginTransaction()
                    .setReorderingAllowed(true)
                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                            android.R.anim.fade_in, android.R.anim.fade_out)
                    .add(R.id.fragment_container, fragment, "image_preview")
                    .addToBackStack("image_preview")
                    .commit();
        }
    }

    private void bookAppointment() {
        if (business == null) return;
        BookAppointmentFragment fragment = BookAppointmentFragment.newInstance(
                business.getId(), business.getName());
        Screens.open(requireActivity().getSupportFragmentManager(), fragment, "book_appointment_fragment");
    }

    private void loadBusinessPosts() {
        if (business == null || business.getId() == null) return;

        SupabaseManager.getInstance().select(
                "posts",
                "business_id=eq." + business.getId() + "&order=created_at.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            String shown = businessPosts.isEmpty() ? null : gridSignature();
                            businessPosts.clear();

                            postsCount.setText(String.valueOf(results.length()));
                            if (results.length() == 0) {
                                postsContainer.removeAllViews();
                                TextView emptyView = new TextView(getContext());
                                emptyView.setText(getString(R.string.no_posts_yet));
                                emptyView.setTextSize(16);
                                emptyView.setGravity(android.view.Gravity.CENTER);
                                emptyView.setTextColor(requireContext().getColor(R.color.text_secondary));
                                emptyView.setPadding(dp(16), dp(24), dp(16), dp(24));
                                postsContainer.addView(emptyView);
                                return;
                            }

                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    Post post = new Post();
                                    post.setId(JsonUtils.string(obj, "id"));
                                    post.setBusinessId(JsonUtils.string(obj, "business_id"));
                                    post.setOwnerId(JsonUtils.string(obj, "owner_id"));
                                    post.setCreatedAt(DateUtils.parseTimestamp(JsonUtils.string(obj, "created_at")));
                                    post.setImageUrl(JsonUtils.string(obj, "image_url"));
                                    post.setThumbnailUrl(JsonUtils.string(obj, "thumbnail_url"));
                                    post.setImageCount(obj.optInt("image_count", 1));
                                    post.setCaption(JsonUtils.string(obj, "caption"));
                                    post.setLikes(obj.optInt("likes_count", 0));
                                    businessPosts.add(post);
                                } catch (Exception e) {
                                    android.util.Log.e("BusinessDisplay", "Parse error: " + e.getMessage());
                                }
                            }
                            if (gridSignature().equals(shown)) {
                                bindGridClicks();
                                return;
                            }
                            createPostsGrid();
                            populatePostsGrid();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() ->
                                Toast.makeText(getContext(), getString(R.string.failed_to_load_posts, error), Toast.LENGTH_LONG).show());
                    }
                }
        );
    }

    private String gridSignature() {
        StringBuilder signature = new StringBuilder();
        for (Post post : businessPosts) {
            signature.append(post.getId()).append('|').append(post.getThumbnailUrl())
                    .append('|').append(post.getCaption()).append('\n');
        }
        return signature.toString();
    }

    private void bindGridClicks() {
        int columns = getResources().getInteger(R.integer.post_grid_columns);
        for (int i = 0; i < businessPosts.size(); i++) {
            Post post = businessPosts.get(i);
            LinearLayout row = (LinearLayout) postsContainer.getChildAt(i / columns);
            row.getChildAt(i % columns).setOnClickListener(v -> openPostDetails(post));
        }
    }

    private void createPostsGrid() {
        postsContainer.setOrientation(LinearLayout.VERTICAL);
        postsContainer.removeAllViews();
    }

    private void populatePostsGrid() {
        int columns = getResources().getInteger(R.integer.post_grid_columns);
        int margin = dp(1);
        int width = getResources().getDisplayMetrics().widthPixels;
        int itemHeight = width / columns;

        LinearLayout currentRow = null;
        int cells = (businessPosts.size() + columns - 1) / columns * columns;

        for (int i = 0; i < cells; i++) {
            if (i % columns == 0) {
                currentRow = new LinearLayout(getContext());
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                postsContainer.addView(currentRow);
            }

            View cell = i < businessPosts.size() ? createGridItem(businessPosts.get(i)) : new View(getContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, itemHeight, 1f);
            params.setMargins(margin, margin, margin, margin);
            cell.setLayoutParams(params);
            currentRow.addView(cell);
        }
    }

    private View createGridItem(Post post) {
        View gridItem = LayoutInflater.from(getContext()).inflate(R.layout.post_grid_item, postsContainer, false);
        ImageView gridImageView = gridItem.findViewById(R.id.gridPostImageView);
        UiUtils.loadImage(gridImageView, post.getThumbnailUrl());
        gridItem.findViewById(R.id.gridMultiIcon).setVisibility(post.getImageCount() > 1 ? View.VISIBLE : View.GONE);
        gridItem.setContentDescription(post.getCaption());

        gridItem.setOnClickListener(v -> openPostDetails(post));
        return gridItem;
    }

    private void openPostDetails(Post post) {
        Intent intent = new Intent(getContext(), PostDetailsActivity.class);
        intent.putExtra("caption", post.getCaption());
        intent.putExtra("imageUrl", post.getImageUrl());
        intent.putExtra("thumbnailUrl", post.getThumbnailUrl());
        intent.putExtra("imageCount", post.getImageCount());
        intent.putExtra("businessImageUrl", business.getProfileImageUrl());
        intent.putExtra("likes", post.getLikes());
        intent.putExtra("businessName", business.getName());
        intent.putExtra("postId", post.getId());
        intent.putExtra("businessId", post.getBusinessId());
        intent.putExtra("ownerId", post.getOwnerId());
        if (post.getCreatedAt() != null) intent.putExtra("createdAt", post.getCreatedAt().getTime());
        startActivity(intent);
    }

    private int dp(int value) {
        return UiUtils.dp(requireContext(), value);
    }

    private void setupFollowButton() {
        followButton.setOnClickListener(v -> {
            if (isFollowing) unfollowBusiness();
            else followBusiness();
        });
    }

    private void updateFollowButton() {
        followButton.setText(getString(isFollowing ? R.string.unfollow : R.string.follow));
        followButton.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                requireContext().getColor(isFollowing ? R.color.surface_high : R.color.accent)));
        followButton.setTextColor(requireContext().getColor(isFollowing ? R.color.text_primary : R.color.on_accent));
    }

    private void checkIfFollowing() {
        String currentUserId = UserManager.getInstance().getCurrentUserId();
        if (currentUserId == null || business == null || business.getId() == null) {
            followButton.setEnabled(false);
            return;
        }

        SupabaseManager.getInstance().select(
                "follows",
                "follower_id=eq." + currentUserId + "&business_id=eq." + business.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            isFollowing = results.length() > 0;
                            followStateLoaded = true;
                            updateFollowButton();
                        });
                    }

                    @Override
                    public void onError(String error) {}
                }
        );

        refreshFollowersCount(false);
    }

    private void refreshFollowersCount(boolean save) {
        if (business == null || business.getId() == null) return;

        SupabaseManager.getInstance().select(
                "follows",
                "business_id=eq." + business.getId() + "&select=follower_id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        business.setFollowers(results.length());
                        runOnUI(() -> followersCount.setText(String.valueOf(business.getFollowers())));
                        if (save) saveFollowersCount();
                    }

                    @Override
                    public void onError(String error) {}
                }
        );
    }

    private void followBusiness() {
        String currentUserId = UserManager.getInstance().getCurrentUserId();
        if (currentUserId == null || business == null) {
            Toast.makeText(getContext(), getString(R.string.cannot_follow_not_authenticated), Toast.LENGTH_SHORT).show();
            return;
        }

        followButton.setEnabled(false);

        try {
            JSONObject data = new JSONObject();
            data.put("follower_id", currentUserId);
            data.put("business_id", business.getId());

            SupabaseManager.getInstance().insert("follows", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    refreshFollowersCount(true);
                    runOnUI(() -> {
                        isFollowing = true;
                        followButton.setEnabled(true);
                        updateFollowButton();
                        Toast.makeText(getContext(), getString(R.string.now_following, business.getName()), Toast.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUI(() -> {
                        followButton.setEnabled(true);
                        Toast.makeText(getContext(), getString(R.string.failed_to_follow), Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } catch (Exception e) {
            followButton.setEnabled(true);
        }
    }

    private void unfollowBusiness() {
        String currentUserId = UserManager.getInstance().getCurrentUserId();
        if (currentUserId == null || business == null) return;

        followButton.setEnabled(false);

        SupabaseManager.getInstance().delete(
                "follows",
                "follower_id=eq." + currentUserId + "&business_id=eq." + business.getId(),
                new SupabaseManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        refreshFollowersCount(true);
                        runOnUI(() -> {
                            isFollowing = false;
                            followButton.setEnabled(true);
                            updateFollowButton();
                            Toast.makeText(getContext(), getString(R.string.unfollowed_business, business.getName()), Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            followButton.setEnabled(true);
                            Toast.makeText(getContext(), getString(R.string.failed_to_unfollow), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void saveFollowersCount() {
        try {
            JSONObject data = new JSONObject();
            data.put("followers", business.getFollowers());
            saveBusinessCounters(data);
        } catch (Exception e) {}
    }

    private void saveBusinessCounters(JSONObject data) {
        SupabaseManager.getInstance().update("businesses", "id=eq." + business.getId(), data,
                new SupabaseManager.DbCallback() {
                    @Override public void onSuccess(JSONObject result) {}
                    @Override public void onError(String error) {}
                });
    }

    private void showFollowersList() {
        if (business == null) return;
        Intent intent = new Intent(getContext(), FollowersListActivity.class);
        intent.putExtra("businessId", business.getId());
        intent.putExtra("businessName", business.getName());
        startActivity(intent);
    }

    private void makePhoneCall() {
        if (business == null || business.getPhone() == null) return;
        openExternal(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(business.getPhone()))));
    }

    private void sendEmail() {
        if (business == null || business.getEmail() == null) return;
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + business.getEmail()));
        intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_inquiry_subject, business.getName()));
        openExternal(intent);
    }

    private void openDirections() {
        if (business == null || business.getAddress() == null) return;
        String address = Uri.encode(business.getAddress());
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + address));
        try {
            startActivity(mapIntent);
        } catch (android.content.ActivityNotFoundException e) {
            openExternal(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=" + address)));
        }
    }

    private void openExternal(Intent intent) {
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(getContext(), getString(R.string.no_app_available), Toast.LENGTH_SHORT).show();
        }
    }

    private void showRatingDialog() {
        if (business == null) return;

        com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_rate_business, null);
        builder.setView(dialogView);
        androidx.appcompat.app.AlertDialog dialog = builder.create();

        TextView businessNameDialog = dialogView.findViewById(R.id.businessNameDialog);
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBar);
        TextView ratingText = dialogView.findViewById(R.id.ratingText);
        Button cancelButton = dialogView.findViewById(R.id.cancelButton);
        Button submitButton = dialogView.findViewById(R.id.submitButton);

        businessNameDialog.setText(business.getName());

        String currentUserId = UserManager.getInstance().getCurrentUserId();

        SupabaseManager.getInstance().select(
                "ratings",
                "user_id=eq." + currentUserId + "&business_id=eq." + business.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() > 0) {
                            try {
                                float existing = (float) results.getJSONObject(0).optDouble("rating", 0);
                                runOnUI(() -> {
                                    ratingBar.setRating(existing);
                                    updateRatingText(ratingText, existing);
                                });
                            } catch (Exception e) {}
                        }
                    }
                    @Override public void onError(String error) {}
                }
        );

        ratingBar.setOnRatingBarChangeListener((bar, rating, fromUser) -> updateRatingText(ratingText, rating));
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        submitButton.setOnClickListener(v -> {
            float rating = ratingBar.getRating();
            if (rating == 0) {
                Toast.makeText(getContext(), getString(R.string.please_select_a_rating), Toast.LENGTH_SHORT).show();
                return;
            }
            submitRating(rating);
            dialog.dismiss();
        });

        dialog.show();
    }

    private void updateRatingText(TextView ratingText, float rating) {
        if (rating == 0) ratingText.setText(getString(R.string.zero_stars));
        else if (rating == 1) ratingText.setText(getString(R.string.one_star));
        else ratingText.setText(getString(R.string.n_stars, (int) rating));
    }

    private void submitRating(float ratingValue) {
        String currentUserId = UserManager.getInstance().getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(getContext(), getString(R.string.user_not_authenticated), Toast.LENGTH_SHORT).show();
            return;
        }

        rateButton.setEnabled(false);

        SupabaseManager.getInstance().select(
                "ratings",
                "user_id=eq." + currentUserId + "&business_id=eq." + business.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        try {
                            JSONObject data = new JSONObject();
                            data.put("user_id", currentUserId);
                            data.put("business_id", business.getId());
                            data.put("rating", ratingValue);

                            boolean isUpdate = results.length() > 0;

                            if (isUpdate) {
                                SupabaseManager.getInstance().update(
                                        "ratings",
                                        "user_id=eq." + currentUserId + "&business_id=eq." + business.getId(),
                                        data,
                                        new SupabaseManager.DbCallback() {
                                            @Override
                                            public void onSuccess(JSONObject result) {
                                                refreshBusinessRating(true);
                                                runOnUI(() -> {
                                                    rateButton.setEnabled(true);
                                                    Toast.makeText(getContext(), getString(R.string.rating_updated), Toast.LENGTH_SHORT).show();
                                                });
                                            }
                                            @Override
                                            public void onError(String error) {
                                                runOnUI(() -> {
                                                    rateButton.setEnabled(true);
                                                    Toast.makeText(getContext(), getString(R.string.failed_to_update_rating), Toast.LENGTH_SHORT).show();
                                                });
                                            }
                                        });
                            } else {
                                SupabaseManager.getInstance().insert("ratings", data, new SupabaseManager.DbCallback() {
                                    @Override
                                    public void onSuccess(JSONObject result) {
                                        refreshBusinessRating(true);
                                        runOnUI(() -> {
                                            rateButton.setEnabled(true);
                                            Toast.makeText(getContext(), getString(R.string.rating_submitted), Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                    @Override
                                    public void onError(String error) {
                                        runOnUI(() -> {
                                            rateButton.setEnabled(true);
                                            Toast.makeText(getContext(), getString(R.string.failed_to_submit_rating), Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                });
                            }
                        } catch (Exception e) {
                            runOnUI(() -> rateButton.setEnabled(true));
                        }
                    }
                    @Override
                    public void onError(String error) {
                        runOnUI(() -> rateButton.setEnabled(true));
                    }
                }
        );
    }

    private void refreshBusinessRating(boolean save) {
        if (business == null || business.getId() == null) return;

        SupabaseManager.getInstance().select(
                "ratings",
                "business_id=eq." + business.getId() + "&select=rating",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        double total = 0;
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row != null) total += row.optDouble("rating", 0);
                        }
                        business.setRating((int) Math.round(total));
                        business.setRatingCount(results.length());
                        runOnUI(() -> updateRatingDisplay());
                        if (save) saveRating();
                    }

                    @Override public void onError(String error) {}
                }
        );
    }

    private void saveRating() {
        try {
            JSONObject data = new JSONObject();
            data.put("rating_sum", business.getRating());
            data.put("rating_count", business.getRatingCount());
            saveBusinessCounters(data);
        } catch (Exception e) {}
    }

    private void updateRatingDisplay() {
        if (business == null || starsCount == null || ratingCountText == null) return;
        float avg = business.getRatingCount() > 0 ? (float) business.getRating() / business.getRatingCount() : 0f;
        starsCount.setText(String.format(Locale.getDefault(), "%.1f", avg));
        ratingCountText.setText(getString(R.string.n_ratings, business.getRatingCount()));
    }

    private void showRatingsDialog() {
        if (business == null || business.getRatingCount() == 0) {
            Toast.makeText(getContext(), getString(R.string.no_ratings_yet), Toast.LENGTH_SHORT).show();
            return;
        }

        SupabaseManager.getInstance().select(
                "ratings",
                "business_id=eq." + business.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        int[] starCounts = new int[6];
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            int stars = row != null ? (int) row.optDouble("rating", 0) : 0;
                            if (stars >= 1 && stars <= 5) starCounts[stars]++;
                        }
                        runOnUI(() -> showRatingsBreakdown(starCounts));
                    }

                    @Override public void onError(String error) {}
                }
        );
    }

    private void showRatingsBreakdown(int[] starCounts) {
        StringBuilder text = new StringBuilder();
        for (int i = 5; i >= 1; i--) text.append(i).append(" ★: ").append(starCounts[i]).append("\n");
        float average = business.getRatingCount() > 0 ? (float) business.getRating() / business.getRatingCount() : 0f;
        text.append("\n").append(getString(R.string.average_rating)).append(": ")
                .append(String.format(Locale.getDefault(), "%.1f", average)).append(" ★\n")
                .append(getString(R.string.total_ratings)).append(": ").append(business.getRatingCount());

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(getContext())
                .setTitle(business.getName())
                .setMessage(text.toString())
                .setPositiveButton(getString(R.string.ok), null)
                .show();
    }
}
