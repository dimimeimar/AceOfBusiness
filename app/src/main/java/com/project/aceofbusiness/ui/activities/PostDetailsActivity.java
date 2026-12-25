package com.project.aceofbusiness.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.CommentAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Comment;
import com.project.aceofbusiness.models.Post;
import com.project.aceofbusiness.ui.views.CircularImageView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class PostDetailsActivity extends BaseActivity  {
    private ImageView detailLikeButton;
    private androidx.viewpager2.widget.ViewPager2 postImagesViewPager;
    private android.widget.LinearLayout imageDotsIndicator;
    private com.project.aceofbusiness.adapters.PostImageCarouselAdapter carouselAdapter;
    private final List<com.project.aceofbusiness.models.PostImage> postImages = new ArrayList<>();
    private TextView detailBusinessNameTextView, detailPostDateTextView;
    private TextView detailLikesCountTextView, detailCaptionTextView, emptyCommentsTV;
    private TextView addCommentBtn;
    private Button editPostButton;
    private RecyclerView commentsRecyclerView;
    private CircularImageView businessProfileImageView;

    private Post post;
    private String businessName;
    private String businessOwnerId;
    private boolean isLiked = false;

    private List<Comment> commentsList = new ArrayList<>();
    private CommentAdapter commentAdapter;
    private Comment replyingTo = null;
    private volatile boolean loadingComments = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_post_details);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeViews();
        loadPostData();
        populatePostDetails();
        setupComments();
        loadComments();
    }

    private void initializeViews() {
        postImagesViewPager = findViewById(R.id.postImagesViewPager);
        imageDotsIndicator = findViewById(R.id.imageDotsIndicator);
        detailLikeButton = findViewById(R.id.detailLikeButton);
        detailBusinessNameTextView = findViewById(R.id.detailBusinessNameTextView);
        detailPostDateTextView = findViewById(R.id.detailPostDateTextView);
        detailLikesCountTextView = findViewById(R.id.detailLikesCountTextView);
        detailCaptionTextView = findViewById(R.id.detailCaptionTextView);
        editPostButton = findViewById(R.id.editPostButton);
        businessProfileImageView = findViewById(R.id.businessProfileImageView);
        commentsRecyclerView = findViewById(R.id.commentsRecyclerView);
        emptyCommentsTV = findViewById(R.id.emptyCommentsTV);
        addCommentBtn = findViewById(R.id.addCommentBtn);
    }

    private void loadPostData() {
        post = new Post();
        post.setId(getIntent().getStringExtra("postId"));
        post.setCaption(getIntent().getStringExtra("caption"));
        post.setImageUrl(getIntent().getStringExtra("imageUrl"));
        post.setLikes(getIntent().getIntExtra("likes", 0));
        post.setCreatedAt(new Date(getIntent().getLongExtra("createdAt", System.currentTimeMillis())));
        businessName = getIntent().getStringExtra("businessName");
        post.setBusinessId(getIntent().getStringExtra("businessId"));
        businessOwnerId = getIntent().getStringExtra("ownerId");
    }

    private void populatePostDetails() {
        detailBusinessNameTextView.setText(businessName);
        detailPostDateTextView.setText(getTimeAgo(post.getCreatedAt()));
        detailLikesCountTextView.setText(getString(R.string.n_likes, post.getLikes()));

        if (post.getCaption() != null && !post.getCaption().isEmpty()) {
            detailCaptionTextView.setText(businessName + " " + post.getCaption());
        } else {
            detailCaptionTextView.setText(businessName);
        }

        loadBusinessProfileImage();
        loadLikesCount();
        setupImageCarousel();
        loadPostImages();
        checkIfUserLikedPost();

        detailLikeButton.setOnClickListener(v -> toggleLike());

        detailLikesCountTextView.setOnClickListener(v -> {
            if (post.getLikes() > 0) {
                Intent intent = new Intent(PostDetailsActivity.this, LikesListActivity.class);
                intent.putExtra("postId", post.getId());
                startActivity(intent);
            }
        });

        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId != null && currentUserId.equals(businessOwnerId)) {
            editPostButton.setVisibility(View.VISIBLE);
        }
        editPostButton.setOnClickListener(v -> openEditPost());

        addCommentBtn.setOnClickListener(v -> showCommentDialog(null));
    }

    private void setupImageCarousel() {
        carouselAdapter = new com.project.aceofbusiness.adapters.PostImageCarouselAdapter(this, postImages);
        postImagesViewPager.setAdapter(carouselAdapter);
    }

    private void loadPostImages() {
        SupabaseManager.getInstance().select(
                "post_images",
                "post_id=eq." + post.getId() + "&order=sort_order.asc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        List<com.project.aceofbusiness.models.PostImage> loaded = new ArrayList<>();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                JSONObject obj = results.getJSONObject(i);
                                com.project.aceofbusiness.models.PostImage img = new com.project.aceofbusiness.models.PostImage();
                                img.setId(obj.optString("id"));
                                img.setPostId(obj.optString("post_id"));
                                img.setImageUrl(obj.optString("image_url"));
                                img.setThumbnailUrl(obj.optString("thumbnail_url"));
                                img.setSortOrder(obj.optInt("sort_order", i));
                                loaded.add(img);
                            } catch (Exception e) {}
                        }

                        runOnUiThread(() -> {
                            postImages.clear();
                            if (loaded.isEmpty()) {
                                com.project.aceofbusiness.models.PostImage fallback = new com.project.aceofbusiness.models.PostImage();
                                fallback.setImageUrl(post.getImageUrl());
                                postImages.add(fallback);
                            } else {
                                postImages.addAll(loaded);
                            }
                            carouselAdapter.notifyDataSetChanged();

                            if (postImages.size() > 1) {
                                setupDotsIndicator(postImages.size());
                                imageDotsIndicator.setVisibility(View.VISIBLE);
                            } else {
                                imageDotsIndicator.setVisibility(View.GONE);
                            }
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            postImages.clear();
                            com.project.aceofbusiness.models.PostImage fallback = new com.project.aceofbusiness.models.PostImage();
                            fallback.setImageUrl(post.getImageUrl());
                            postImages.add(fallback);
                            carouselAdapter.notifyDataSetChanged();
                            imageDotsIndicator.setVisibility(View.GONE);
                        });
                    }
                }
        );
    }


    private void setupDotsIndicator(int count) {
        imageDotsIndicator.removeAllViews();
        int dotSize = (int) (6 * getResources().getDisplayMetrics().density);
        int dotMargin = (int) (4 * getResources().getDisplayMetrics().density);

        List<View> dots = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            android.widget.LinearLayout.LayoutParams params =
                    new android.widget.LinearLayout.LayoutParams(dotSize, dotSize);
            params.setMarginStart(dotMargin);
            params.setMarginEnd(dotMargin);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(R.drawable.dot_shape_inactive);
            imageDotsIndicator.addView(dot);
            dots.add(dot);
        }

        if (!dots.isEmpty()) dots.get(0).setBackgroundResource(R.drawable.dot_shape_active);

        postImagesViewPager.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                for (int i = 0; i < dots.size(); i++) {
                    dots.get(i).setBackgroundResource(i == position ? R.drawable.dot_shape_active : R.drawable.dot_shape_inactive);
                }
            }
        });
    }

    private void setupComments() {
        commentAdapter = new CommentAdapter(this, commentsList, new CommentAdapter.CommentActionListener() {
            @Override
            public void onReply(Comment comment) {
                showCommentDialog(comment);
            }

            @Override
            public void onDelete(Comment comment) {
                new android.app.AlertDialog.Builder(PostDetailsActivity.this)
                        .setTitle(getString(R.string.delete_comment))
                        .setMessage(getString(R.string.confirm_delete_generic))
                        .setPositiveButton(getString(R.string.delete), (d, w) -> deleteComment(comment))
                        .setNegativeButton(getString(R.string.cancel), null)
                        .show();
            }

            @Override
            public boolean canDelete(Comment comment) {
                String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
                if (currentUserId == null) return false;
                return currentUserId.equals(comment.getUserId()) ||
                        currentUserId.equals(businessOwnerId);
            }
        });

        commentsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        commentsRecyclerView.setAdapter(commentAdapter);
        commentsRecyclerView.setNestedScrollingEnabled(false);
    }

    private void showCommentDialog(Comment replyTarget) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setBackgroundColor(0xFF1A1A1A);
        layout.setPadding(48, 32, 48, 32);

        TextView title = new TextView(this);
        if (replyTarget != null) {
            String name = replyTarget.getDisplayName() != null ? replyTarget.getDisplayName() : getString(R.string.default_user_label);
            title.setText(getString(R.string.replying_to, name));
        } else {
            title.setText(getString(R.string.add_a_comment));
        }
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(16);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        android.widget.LinearLayout.LayoutParams titleParams = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(0, 0, 0, 16);
        title.setLayoutParams(titleParams);
        layout.addView(title);

        EditText input = new EditText(this);
        input.setHint(getString(R.string.add_a_comment));
        input.setHintTextColor(0xFF666666);
        input.setTextColor(0xFFFFFFFF);
        input.setBackgroundColor(0xFF333333);
        input.setPadding(24, 20, 24, 20);
        input.setTextSize(14);
        input.setMinLines(3);
        input.setMaxLines(6);
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setGravity(android.view.Gravity.TOP);
        layout.addView(input);

        builder.setView(layout);

        builder.setPositiveButton(getString(R.string.submit), null);
        builder.setNegativeButton(getString(R.string.cancel), null);

        android.app.AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(0xFF1A1A1A));
            dialog.getWindow().setSoftInputMode(
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }

        dialog.show();

        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setTextColor(0xFFC3BEBE);
        dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).setTextColor(0xFF666666);

        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String content = input.getText().toString().trim();
            if (content.isEmpty()) {
                input.setError(getString(R.string.please_write_something));
                return;
            }
            replyingTo = replyTarget;
            sendComment(content, dialog);
        });

        input.requestFocus();
    }

    private void loadComments() {
        if (post.getId() == null) return;
        loadingComments = true;

        SupabaseManager.getInstance().select(
                "comments",
                "post_id=eq." + post.getId() + "&select=id,post_id,user_id,parent_id,content,created_at",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (!loadingComments) return;
                        loadingComments = false;
                        List<Comment> allComments = new ArrayList<>();
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ssX", Locale.getDefault());

                        for (int i = 0; i < results.length(); i++) {
                            try {
                                JSONObject obj = results.getJSONObject(i);
                                Comment comment = new Comment();
                                comment.setId(obj.optString("id"));
                                comment.setPostId(obj.optString("post_id"));
                                comment.setUserId(obj.optString("user_id"));
                                comment.setContent(obj.optString("content"));
                                String parentId = obj.isNull("parent_id") ? null : obj.optString("parent_id");
                                comment.setParentId(parentId);
                                String dateStr = obj.optString("created_at");
                                if (!dateStr.isEmpty()) {
                                    try { comment.setCreatedAt(sdf.parse(dateStr)); } catch (Exception e) {}
                                }
                                allComments.add(comment);
                            } catch (Exception e) {}
                        }

                        loadDisplayNames(allComments);
                    }

                    @Override
                    public void onError(String error) {
                        android.util.Log.e("PostDetails", "Error loading comments: " + error);
                    }
                }
        );
    }

    private void loadDisplayNames(List<Comment> allComments) {
        if (allComments.isEmpty()) {
            runOnUiThread(() -> {
                commentsList.clear();
                commentAdapter.updateComments(commentsList);
                emptyCommentsTV.setVisibility(View.VISIBLE);
                commentsRecyclerView.setVisibility(View.GONE);
            });
            return;
        }

        final int[] loaded = {0};
        for (Comment comment : allComments) {
            SupabaseManager.getInstance().select(
                    "users",
                    "id=eq." + comment.getUserId() + "&select=display_name,email",
                    new SupabaseManager.SelectCallback() {
                        @Override
                        public void onSuccess(JSONArray results) {
                            if (results.length() > 0) {
                                try {
                                    JSONObject user = results.getJSONObject(0);
                                    String name = user.optString("display_name");
                                    if (name.isEmpty()) name = user.optString("email").split("@")[0];
                                    comment.setDisplayName(name);
                                } catch (Exception e) {}
                            }
                            loaded[0]++;
                            if (loaded[0] == allComments.size()) buildCommentTree(allComments);
                        }

                        @Override
                        public void onError(String error) {
                            loaded[0]++;
                            if (loaded[0] == allComments.size()) buildCommentTree(allComments);
                        }
                    }
            );
        }
    }

    private void buildCommentTree(List<Comment> allComments) {
        List<Comment> roots = new ArrayList<>();
        for (Comment comment : allComments) {
            if (comment.getParentId() == null || comment.getParentId().isEmpty() || comment.getParentId().equals("null")) {
                roots.add(comment);
            }
        }
        for (Comment root : roots) addReplies(root, allComments);

        runOnUiThread(() -> {
            commentsList.clear();
            commentsList.addAll(roots);
            commentAdapter.updateComments(new ArrayList<>(roots));
            emptyCommentsTV.setVisibility(roots.isEmpty() ? View.VISIBLE : View.GONE);
            commentsRecyclerView.setVisibility(roots.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }

    private void addReplies(Comment parent, List<Comment> allComments) {
        for (Comment comment : allComments) {
            if (comment.getParentId() != null && !comment.getParentId().equals("null") && parent.getId().equals(comment.getParentId())) {
                parent.addReply(comment);
                addReplies(comment, allComments);
            }
        }
    }

    private void sendComment(String content, android.app.AlertDialog dialog) {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(this, getString(R.string.please_login_to_comment), Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject data = new JSONObject();
            data.put("post_id", post.getId());
            data.put("user_id", currentUserId);
            data.put("content", content);
            if (replyingTo != null) data.put("parent_id", replyingTo.getId());

            SupabaseManager.getInstance().insert("comments", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    runOnUiThread(() -> {
                        replyingTo = null;
                        dialog.dismiss();
                        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> loadComments(), 500);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() ->
                            Toast.makeText(PostDetailsActivity.this, getString(R.string.failed_to_post_comment), Toast.LENGTH_SHORT).show());
                }
            });
        } catch (Exception e) {}
    }

    private void deleteComment(Comment comment) {
        SupabaseManager.getInstance().delete(
                "comments",
                "id=eq." + comment.getId(),
                new SupabaseManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        runOnUiThread(() -> loadComments());
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() ->
                                Toast.makeText(PostDetailsActivity.this, getString(R.string.failed_to_delete_comment), Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }

    private void checkIfUserLikedPost() {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null || post.getId() == null) return;

        SupabaseManager.getInstance().select(
                "likes",
                "user_id=eq." + currentUserId + "&post_id=eq." + post.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        isLiked = results.length() > 0;
                        runOnUiThread(() -> detailLikeButton.setImageResource(
                                isLiked ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline));
                    }
                    @Override public void onError(String error) {}
                }
        );
    }

    private void toggleLike() {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null) return;
        if (isLiked) unlikePost(currentUserId);
        else likePost(currentUserId);
    }

    private void likePost(String currentUserId) {
        try {
            JSONObject data = new JSONObject();
            data.put("user_id", currentUserId);
            data.put("post_id", post.getId());

            SupabaseManager.getInstance().insert("likes", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    int newLikes = post.getLikes() + 1;
                    post.setLikes(newLikes);
                    isLiked = true;
                    runOnUiThread(() -> {
                        detailLikeButton.setImageResource(R.drawable.ic_heart_filled);
                        detailLikesCountTextView.setText(getString(R.string.n_likes, newLikes));
                    });
                }
                @Override public void onError(String error) {}
            });
        } catch (Exception e) {}
    }

    private void unlikePost(String currentUserId) {
        SupabaseManager.getInstance().delete(
                "likes",
                "user_id=eq." + currentUserId + "&post_id=eq." + post.getId(),
                new SupabaseManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        int newLikes = Math.max(0, post.getLikes() - 1);
                        post.setLikes(newLikes);
                        isLiked = false;
                        runOnUiThread(() -> {
                            detailLikeButton.setImageResource(R.drawable.ic_heart_outline);
                            detailLikesCountTextView.setText(getString(R.string.n_likes, newLikes));
                        });
                    }
                    @Override public void onError(String error) {}
                }
        );
    }

    private void loadImageFromUrl(ImageView imageView, String imagePath) {
        if (imageView instanceof com.project.aceofbusiness.ui.views.CircularImageView) {
            com.bumptech.glide.Glide.with(this)
                    .asBitmap()
                    .load(imagePath)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.no_image_placeholder)
                    .error(R.drawable.no_image_placeholder)
                    .into(new com.bumptech.glide.request.target.CustomTarget<android.graphics.Bitmap>() {
                        @Override
                        public void onResourceReady(@androidx.annotation.NonNull android.graphics.Bitmap resource,
                                                    @Nullable com.bumptech.glide.request.transition.Transition<? super android.graphics.Bitmap> transition) {
                            imageView.setImageBitmap(resource);
                        }

                        @Override
                        public void onLoadCleared(@Nullable android.graphics.drawable.Drawable placeholder) {
                            imageView.setImageResource(R.drawable.no_image_placeholder);
                        }

                        @Override
                        public void onLoadFailed(@Nullable android.graphics.drawable.Drawable errorDrawable) {
                            imageView.setImageResource(R.drawable.no_image_placeholder);
                        }
                    });
        } else {
            com.bumptech.glide.Glide.with(this)
                    .load(imagePath)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.no_image_placeholder)
                    .error(R.drawable.no_image_placeholder)
                    .into(imageView);
        }
    }

    private String getTimeAgo(Date date) {
        if (date == null) return getString(R.string.unknown_label);
        long timeAgo = System.currentTimeMillis() - date.getTime();
        if (timeAgo < TimeUnit.MINUTES.toMillis(1)) return getString(R.string.just_now);
        else if (timeAgo < TimeUnit.HOURS.toMillis(1)) return TimeUnit.MILLISECONDS.toMinutes(timeAgo) + getString(R.string.time_minutes);
        else if (timeAgo < TimeUnit.DAYS.toMillis(1)) return TimeUnit.MILLISECONDS.toHours(timeAgo) + getString(R.string.time_hours);
        else if (timeAgo < TimeUnit.DAYS.toMillis(7)) return TimeUnit.MILLISECONDS.toDays(timeAgo) + getString(R.string.time_days);
        else return new SimpleDateFormat("MMM dd", Locale.getDefault()).format(date);
    }

    private void openEditPost() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra("openEditPost", true);
        intent.putExtra("postId", post.getId());
        intent.putExtra("caption", post.getCaption());
        intent.putExtra("imageUrl", post.getImageUrl());
        startActivity(intent);
        finish();
    }

    private void loadBusinessProfileImage() {
        String businessId = post.getBusinessId();
        if (businessId == null || businessId.isEmpty()) return;

        SupabaseManager.getInstance().select(
                "businesses",
                "id=eq." + businessId + "&select=profile_image_url",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) return;
                        try {
                            String imageUrl = results.getJSONObject(0).optString("profile_image_url");
                            if (!imageUrl.isEmpty()) loadImageFromUrl(businessProfileImageView, imageUrl);
                        } catch (Exception e) {}
                    }
                    @Override public void onError(String error) {}
                }
        );
    }

    private void loadLikesCount() {
        SupabaseManager.getInstance().select(
                "posts",
                "id=eq." + post.getId() + "&select=likes_count",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) return;
                        try {
                            int likes = results.getJSONObject(0).optInt("likes_count", 0);
                            post.setLikes(likes);
                            runOnUiThread(() -> detailLikesCountTextView.setText(getString(R.string.n_likes, likes)));
                        } catch (Exception e) {}
                    }
                    @Override public void onError(String error) {}
                }
        );
    }
}