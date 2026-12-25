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

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;
import com.project.aceofbusiness.ui.activities.FollowersListActivity;
import com.project.aceofbusiness.ui.activities.PostDetailsActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class BusinessDisplayFragment extends Fragment {
    private static final String ARG_BUSINESS_ID = "business_id";
    private static final String ARG_BUSINESS_NAME = "business_name";
    private static final String ARG_BUSINESS_DESCRIPTION = "business_description";
    private static final String ARG_BUSINESS_ADDRESS = "business_address";
    private static final String ARG_BUSINESS_PHONE = "business_phone";
    private static final String ARG_BUSINESS_EMAIL = "business_email";
    private static final String ARG_BUSINESS_CATEGORY = "business_category";
    private static final String ARG_BUSINESS_FOLLOWERS = "business_followers";
    private static final String ARG_BUSINESS_RATING = "business_rating";
    private static final String ARG_BUSINESS_RATING_COUNT = "business_rating_count";
    private static final String ARG_BUSINESS_PROFILE_IMAGE = "business_profile_image";

    private Business business;
    private ImageView businessProfileImage;
    private TextView businessNameTV, businessCategoryTV;
    private TextView followersCount, starsCount;
    private Button tabPosts, tabVideos, followButton;
    private Button rateButton;
    private Button bookAppointmentButton;
    private RatingBar businessRatingBar;
    private TextView ratingCountText;
    private LinearLayout postsContainer;
    private LinearLayout videosContent;
    private LinearLayout informationContainer;

    private List<Post> businessPosts;
    private boolean isFollowing = false;
    private String followId = null;

    public BusinessDisplayFragment() {
    }

    public static BusinessDisplayFragment newInstance(Business business) {
        BusinessDisplayFragment fragment = new BusinessDisplayFragment();
        Bundle args = new Bundle();
        args.putString(ARG_BUSINESS_ID, business.getId());
        args.putString(ARG_BUSINESS_NAME, business.getName());
        args.putString(ARG_BUSINESS_DESCRIPTION, business.getDescription());
        args.putString(ARG_BUSINESS_ADDRESS, business.getAddress());
        args.putString(ARG_BUSINESS_PHONE, business.getPhone());
        args.putString(ARG_BUSINESS_EMAIL, business.getEmail());
        args.putString(ARG_BUSINESS_CATEGORY, business.getCategory());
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
            business.setName(getArguments().getString(ARG_BUSINESS_NAME));
            business.setDescription(getArguments().getString(ARG_BUSINESS_DESCRIPTION));
            business.setAddress(getArguments().getString(ARG_BUSINESS_ADDRESS));
            business.setPhone(getArguments().getString(ARG_BUSINESS_PHONE));
            business.setEmail(getArguments().getString(ARG_BUSINESS_EMAIL));
            business.setCategory(getArguments().getString(ARG_BUSINESS_CATEGORY));
            business.setFollowers(getArguments().getInt(ARG_BUSINESS_FOLLOWERS, 0));
            business.setRating(getArguments().getInt(ARG_BUSINESS_RATING, 5));
            business.setRatingCount(getArguments().getInt(ARG_BUSINESS_RATING_COUNT, 1));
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
        setupTabNavigation();
        checkIfFollowing();
        recalculateBusinessRating();
        setupFollowButton();
        loadBusinessPosts();
        return view;
    }

    private void initializeViews(View view) {
        businessProfileImage = view.findViewById(R.id.businessProfileImage);
        businessNameTV = view.findViewById(R.id.businessNameTV);
        businessCategoryTV = view.findViewById(R.id.businessCategoryTV);
        followersCount = view.findViewById(R.id.followersCount);
        starsCount = view.findViewById(R.id.starsCount);
        followButton = view.findViewById(R.id.followButton);
        informationContainer = view.findViewById(R.id.informationContainer);
        businessRatingBar = view.findViewById(R.id.businessRatingBar);
        ratingCountText = view.findViewById(R.id.ratingCountText);
        rateButton = view.findViewById(R.id.rateButton);
        bookAppointmentButton = view.findViewById(R.id.bookAppointmentButton);
        tabPosts = view.findViewById(R.id.tabPosts);
        tabVideos = view.findViewById(R.id.tabVideos);
        postsContainer = view.findViewById(R.id.postsContainer);
        videosContent = view.findViewById(R.id.videosContent);
    }

    private void populateBusinessInfo() {
        if (business == null) return;

        if (businessNameTV != null) businessNameTV.setText(business.getName() != null ? business.getName() : "Unknown Business");
        if (businessCategoryTV != null) businessCategoryTV.setText(business.getCategory() != null ? business.getCategory() : "Uncategorized");
        if (followersCount != null) followersCount.setText(String.valueOf(business.getFollowers()));

        updateRatingDisplay();

        if (business.getProfileImageUrl() != null && !business.getProfileImageUrl().isEmpty()) {
            loadImageFromUrl(businessProfileImage, business.getProfileImageUrl());
        } else {
            businessProfileImage.setImageResource(R.drawable.no_image_placeholder);
        }
    }

    private void setupClickListeners() {
        if (informationContainer != null) informationContainer.setOnClickListener(v -> showBusinessInformation());
        if (followersCount != null) followersCount.setOnClickListener(v -> showFollowersList());
        if (rateButton != null) rateButton.setOnClickListener(v -> showRatingDialog());
        if (bookAppointmentButton != null) bookAppointmentButton.setOnClickListener(v -> bookAppointment());
        if (starsCount != null) starsCount.setOnClickListener(v -> showRatingsDialog());
        if (ratingCountText != null) ratingCountText.setOnClickListener(v -> showRatingsDialog());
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
        getParentFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.slide_in_left, android.R.anim.slide_out_right,
                        android.R.anim.slide_in_left, android.R.anim.slide_out_right)
                .replace(R.id.fragment_container, fragment, "book_appointment_fragment")
                .addToBackStack("book_appointment_fragment")
                .commit();
    }

    private void setupTabNavigation() {
        tabPosts.setOnClickListener(v -> showTab("posts"));
        tabVideos.setOnClickListener(v -> showTab("videos"));
        showTab("posts");
    }

    private void loadBusinessPosts() {
        if (business == null || business.getId() == null) return;

        SupabaseManager.getInstance().select(
                "posts",
                "business_id=eq." + business.getId() + "&order=created_at.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        getActivity().runOnUiThread(() -> {
                            businessPosts.clear();
                            postsContainer.removeAllViews();

                            if (results.length() == 0) {
                                TextView emptyView = new TextView(getContext());
                                emptyView.setText(getString(R.string.no_posts_yet));
                                emptyView.setTextSize(16);
                                emptyView.setGravity(android.view.Gravity.CENTER);
                                emptyView.setPadding(16, 32, 16, 32);
                                postsContainer.addView(emptyView);
                                return;
                            }

                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    Post post = new Post();
                                    post.setId(obj.optString("id"));
                                    post.setBusinessId(obj.optString("business_id"));
                                    post.setImageUrl(obj.optString("image_url"));
                                    post.setThumbnailUrl(obj.optString("thumbnail_url"));
                                    post.setImageCount(obj.optInt("image_count", 1));
                                    post.setCaption(obj.optString("caption"));
                                    post.setLikes(obj.optInt("likes_count", 0));
                                    businessPosts.add(post);
                                } catch (Exception e) {
                                    android.util.Log.e("BusinessDisplay", "Parse error: " + e.getMessage());
                                }
                            }
                            createPostsGrid();
                            populatePostsGrid();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() ->
                                Toast.makeText(getContext(), getString(R.string.failed_to_load_posts, error), Toast.LENGTH_LONG).show());
                    }
                }
        );
    }

    private void createPostsGrid() {
        postsContainer.setOrientation(LinearLayout.VERTICAL);
        postsContainer.removeAllViews();
    }

    private void populatePostsGrid() {
        int columns = 2;
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int itemSize = (screenWidth - 6) / columns;

        LinearLayout currentRow = null;

        for (int i = 0; i < businessPosts.size(); i++) {
            if (i % columns == 0) {
                currentRow = new LinearLayout(getContext());
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT));
                currentRow.setWeightSum(columns);
                postsContainer.addView(currentRow);
            }

            Post post = businessPosts.get(i);
            View gridItem = createGridItem(post);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(itemSize, itemSize);
            params.setMargins(2, 2, 2, 2);
            gridItem.setLayoutParams(params);
            currentRow.addView(gridItem);
        }

        if (businessPosts.size() % columns != 0) {
            View placeholder = new View(getContext());
            int itemsInLastRow = businessPosts.size() % columns;
            for (int i = itemsInLastRow; i < columns; i++) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(itemSize, itemSize);
                params.setMargins(2, 2, 2, 2);
                placeholder.setLayoutParams(params);
                currentRow.addView(placeholder);
            }
        }
    }

    private View createGridItem(Post post) {
        View gridItem = LayoutInflater.from(getContext()).inflate(R.layout.post_grid_item, postsContainer, false);
        ImageView gridImageView = gridItem.findViewById(R.id.gridPostImageView);
        gridImageView.setAdjustViewBounds(true);
        gridImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        TextView gridCaption = gridItem.findViewById(R.id.gridPostCaption);

        loadImageFromUrl(gridImageView, post.getImageUrl());

        if (post.getCaption() != null && !post.getCaption().isEmpty()) {
            gridCaption.setText(post.getCaption());
            gridCaption.setVisibility(View.VISIBLE);
        } else {
            gridCaption.setVisibility(View.GONE);
        }

        gridItem.setOnClickListener(v -> openPostDetails(post));
        return gridItem;
    }

    private void openPostDetails(Post post) {
        Intent intent = new Intent(getContext(), PostDetailsActivity.class);
        intent.putExtra("caption", post.getCaption());
        intent.putExtra("imageUrl", post.getImageUrl());
        intent.putExtra("likes", post.getLikes());
        intent.putExtra("businessName", business.getName());
        intent.putExtra("postId", post.getId());
        intent.putExtra("businessId", post.getBusinessId());
        startActivity(intent);
    }

    private void loadImageFromUrl(ImageView imageView, String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty() || !imageUrl.startsWith("http")) {
            imageView.setImageResource(R.drawable.no_image_placeholder);
            return;
        }
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL(imageUrl);
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(
                        url.openConnection().getInputStream());
                getActivity().runOnUiThread(() -> {
                    if (bitmap != null) imageView.setImageBitmap(bitmap);
                    else imageView.setImageResource(R.drawable.no_image_placeholder);
                });
            } catch (Exception e) {
                getActivity().runOnUiThread(() ->
                        imageView.setImageResource(R.drawable.no_image_placeholder));
            }
        }).start();
    }

    private String getTimeAgo(Date date) {
        if (date == null) return "Unknown";
        long timeAgo = System.currentTimeMillis() - date.getTime();
        if (timeAgo < TimeUnit.MINUTES.toMillis(1)) return "Just now";
        else if (timeAgo < TimeUnit.HOURS.toMillis(1)) return TimeUnit.MILLISECONDS.toMinutes(timeAgo) + "m";
        else if (timeAgo < TimeUnit.DAYS.toMillis(1)) return TimeUnit.MILLISECONDS.toHours(timeAgo) + "h";
        else if (timeAgo < TimeUnit.DAYS.toMillis(7)) return TimeUnit.MILLISECONDS.toDays(timeAgo) + "d";
        else return new SimpleDateFormat("MMM dd", Locale.getDefault()).format(date);
    }

    private void showTab(String tabName) {
        resetTabColors();
        hideAllContent();
        switch (tabName) {
            case "posts":
                tabPosts.setTextColor(0xFFFFFFFF);
                tabPosts.setTypeface(null, android.graphics.Typeface.BOLD);
                postsContainer.setVisibility(View.VISIBLE);
                break;
            case "videos":
                tabVideos.setTextColor(0xFFFFFFFF);
                tabVideos.setTypeface(null, android.graphics.Typeface.BOLD);
                videosContent.setVisibility(View.VISIBLE);
                break;
        }
    }

    private void resetTabColors() {
        int grayColor = 0xFF808080;
        tabPosts.setTextColor(grayColor);
        tabVideos.setTextColor(grayColor);
    }

    private void hideAllContent() {
        postsContainer.setVisibility(View.GONE);
        videosContent.setVisibility(View.GONE);
    }

    private void setupFollowButton() {
        followButton.setOnClickListener(v -> {
            if (isFollowing) unfollowBusiness();
            else followBusiness();
        });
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
                        getActivity().runOnUiThread(() -> {
                            if (results.length() > 0) {
                                isFollowing = true;
                                followButton.setText("Unfollow");
                                followButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                            } else {
                                isFollowing = false;
                                followButton.setText("Follow");
                            }
                        });
                    }

                    @Override
                    public void onError(String error) {}
                }
        );

        refreshFollowersCount();
    }

    private void refreshFollowersCount() {
        if (business == null || business.getId() == null) return;

        SupabaseManager.getInstance().select(
                "follows",
                "business_id=eq." + business.getId() + "&select=follower_id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        int actualCount = results.length();
                        business.setFollowers(actualCount);
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                if (followersCount != null) followersCount.setText(String.valueOf(actualCount));
                            });
                        }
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
                    getActivity().runOnUiThread(() -> {
                        isFollowing = true;
                        followButton.setEnabled(true);
                        Toast.makeText(getContext(), getString(R.string.now_following, business.getName()), Toast.LENGTH_SHORT).show();
                        followButton.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                        updateFollowersCount(1);
                        Toast.makeText(getContext(), getString(R.string.now_following, business.getName()), Toast.LENGTH_SHORT).show();
                    });
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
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
                        getActivity().runOnUiThread(() -> {
                            isFollowing = false;
                            followButton.setEnabled(true);
                            followButton.setText(getString(R.string.follow));
                            updateFollowersCount(-1);
                            Toast.makeText(getContext(), getString(R.string.unfollowed_business, business.getName()), Toast.LENGTH_SHORT).show();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() -> {
                            followButton.setEnabled(true);
                            Toast.makeText(getContext(), getString(R.string.failed_to_unfollow), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void updateFollowersCount(int change) {
        int newFollowers = Math.max(0, business.getFollowers() + change);
        business.setFollowers(newFollowers);
        if (followersCount != null) followersCount.setText(String.valueOf(newFollowers));

        try {
            JSONObject data = new JSONObject();
            data.put("followers", newFollowers);
            SupabaseManager.getInstance().update("businesses", "id=eq." + business.getId(), data,
                    new SupabaseManager.DbCallback() {
                        @Override public void onSuccess(JSONObject result) {}
                        @Override public void onError(String error) {}
                    });
        } catch (Exception e) {
            android.util.Log.e("BusinessDisplay", "Failed to update followers: " + e.getMessage());
        }
    }

    private void showFollowersList() {
        if (business == null) return;
        Intent intent = new Intent(getContext(), FollowersListActivity.class);
        intent.putExtra("businessId", business.getId());
        intent.putExtra("businessName", business.getName());
        startActivity(intent);
    }

    private void showBusinessInformation() {
        if (business == null) return;

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_business_information, null);
        builder.setView(dialogView);
        android.app.AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        ((TextView) dialogView.findViewById(R.id.dialogBusinessName)).setText(business.getName());
        ((TextView) dialogView.findViewById(R.id.dialogBusinessDescription)).setText(business.getDescription());
        ((TextView) dialogView.findViewById(R.id.dialogBusinessAddress)).setText(business.getAddress());
        ((TextView) dialogView.findViewById(R.id.dialogBusinessPhone)).setText(business.getPhone());
        ((TextView) dialogView.findViewById(R.id.dialogBusinessEmail)).setText(business.getEmail());

        dialogView.findViewById(R.id.callButton).setOnClickListener(v -> { makePhoneCall(); dialog.dismiss(); });
        dialogView.findViewById(R.id.emailButton).setOnClickListener(v -> { sendEmail(); dialog.dismiss(); });
        dialogView.findViewById(R.id.directionsButton).setOnClickListener(v -> { openDirections(); dialog.dismiss(); });
        dialogView.findViewById(R.id.closeButton).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private void makePhoneCall() {
        if (business != null && business.getPhone() != null) {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + business.getPhone()));
            startActivity(intent);
        }
    }

    private void sendEmail() {
        if (business != null && business.getEmail() != null) {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:" + business.getEmail()));
            intent.putExtra(Intent.EXTRA_SUBJECT, "Inquiry about " + business.getName());
            startActivity(Intent.createChooser(intent, "Send Email"));
        }
    }

    private void openDirections() {
        if (business != null && business.getAddress() != null) {
            Intent mapIntent = new Intent(Intent.ACTION_VIEW);
            mapIntent.setData(Uri.parse("geo:0,0?q=" + Uri.encode(business.getAddress())));
            mapIntent.setPackage("com.google.android.apps.maps");
            if (mapIntent.resolveActivity(getActivity().getPackageManager()) != null) {
                startActivity(mapIntent);
            } else {
                Intent webIntent = new Intent(Intent.ACTION_VIEW);
                webIntent.setData(Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(business.getAddress())));
                startActivity(webIntent);
            }
        }
    }

    private void showRatingDialog() {
        if (business == null) return;

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_rate_business, null);
        builder.setView(dialogView);
        android.app.AlertDialog dialog = builder.create();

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
                                getActivity().runOnUiThread(() -> {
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
                                                recalculateBusinessRating();
                                                getActivity().runOnUiThread(() -> {
                                                    rateButton.setEnabled(true);
                                                    Toast.makeText(getContext(), getString(R.string.rating_updated), Toast.LENGTH_SHORT).show();
                                                });
                                            }
                                            @Override
                                            public void onError(String error) {
                                                getActivity().runOnUiThread(() -> {
                                                    rateButton.setEnabled(true);
                                                    Toast.makeText(getContext(), getString(R.string.failed_to_update_rating), Toast.LENGTH_SHORT).show();
                                                });
                                            }
                                        });
                            } else {
                                SupabaseManager.getInstance().insert("ratings", data, new SupabaseManager.DbCallback() {
                                    @Override
                                    public void onSuccess(JSONObject result) {
                                        recalculateBusinessRating();
                                        getActivity().runOnUiThread(() -> {
                                            rateButton.setEnabled(true);
                                            Toast.makeText(getContext(), getString(R.string.rating_submitted), Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                    @Override
                                    public void onError(String error) {
                                        getActivity().runOnUiThread(() -> {
                                            rateButton.setEnabled(true);
                                            Toast.makeText(getContext(), getString(R.string.failed_to_submit_rating), Toast.LENGTH_SHORT).show();
                                        });
                                    }
                                });
                            }
                        } catch (Exception e) {
                            getActivity().runOnUiThread(() -> rateButton.setEnabled(true));
                        }
                    }
                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() -> rateButton.setEnabled(true));
                    }
                }
        );
    }

    private void recalculateBusinessRating() {
        SupabaseManager.getInstance().select(
                "ratings",
                "business_id=eq." + business.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        float total = 0;
                        int count = results.length();
                        for (int i = 0; i < count; i++) {
                            try { total += (float) results.getJSONObject(i).optDouble("rating", 0); }
                            catch (Exception e) {}
                        }
                        int finalSum = Math.round(total);
                        int finalCount = count;

                        try {
                            JSONObject data = new JSONObject();
                            data.put("rating_sum", finalSum);
                            data.put("rating_count", finalCount);
                            SupabaseManager.getInstance().update("businesses", "id=eq." + business.getId(), data,
                                    new SupabaseManager.DbCallback() {
                                        @Override
                                        public void onSuccess(JSONObject result) {
                                            business.setRating(finalSum);
                                            business.setRatingCount(finalCount);
                                            getActivity().runOnUiThread(() -> updateRatingDisplay());
                                        }
                                        @Override public void onError(String error) {}
                                    });
                        } catch (Exception e) {}
                    }
                    @Override public void onError(String error) {}
                }
        );
    }

    private void updateRatingDisplay() {
        if (business == null || starsCount == null || businessRatingBar == null || ratingCountText == null) return;
        float avg = business.getRatingCount() > 0 ? (float) business.getRating() / business.getRatingCount() : 5.0f;
        starsCount.setText(String.format("%.1f", avg));
        businessRatingBar.setRating(avg);
        ratingCountText.setText(" (" + business.getRatingCount() + ")");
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
                        StringBuilder sb = new StringBuilder("Rating Breakdown:\n\n");
                        int[] starCounts = new int[6];
                        for (int i = 0; i < results.length(); i++) {
                            try { starCounts[(int) results.getJSONObject(i).optDouble("rating", 0)]++; }
                            catch (Exception e) {}
                        }
                        for (int i = 5; i >= 1; i--) sb.append(i).append(" ★: ").append(starCounts[i]).append("\n");
                        float avg = business.getRatingCount() > 0 ? (float) business.getRating() / business.getRatingCount() : 5.0f;
                        sb.append("\nAverage: ").append(String.format("%.1f", avg))
                                .append(" ★\nTotal Ratings: ").append(business.getRatingCount());

                        getActivity().runOnUiThread(() ->
                                new android.app.AlertDialog.Builder(getContext())
                                        .setTitle("Ratings for " + business.getName())
                                        .setMessage(sb.toString())
                                        .setPositiveButton("OK", null)
                                        .show());
                    }
                    @Override public void onError(String error) {}
                }
        );
    }
}