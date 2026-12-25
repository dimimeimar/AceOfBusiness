package com.project.aceofbusiness.ui.fragments;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import com.bumptech.glide.Glide;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.utils.ImageUtils;
import com.project.aceofbusiness.utils.JsonUtils;
import com.project.aceofbusiness.utils.UiUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.LinkedHashSet;
import java.util.Set;

public class EditPostFragment extends BaseFragment {
    private static final String ARG_POST_ID = "post_id";
    private static final String ARG_CAPTION = "caption";
    private static final String ARG_IMAGE_URL = "image_url";

    private ImageView currentImageView;
    private EditText captionEditText;
    private Button changeImageButton, updatePostButton, deletePostButton;

    private String postId;
    private String currentCaption;
    private String currentImageUrl;
    private Uri newImageUri;
    private ActivityResultLauncher<PickVisualMediaRequest> imagePickerLauncher;

    public EditPostFragment() {
    }

    public static EditPostFragment newInstance(String postId, String caption, String imageUrl) {
        EditPostFragment fragment = new EditPostFragment();
        Bundle args = new Bundle();
        args.putString(ARG_POST_ID, postId);
        args.putString(ARG_CAPTION, caption);
        args.putString(ARG_IMAGE_URL, imageUrl);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        imagePickerLauncher = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri == null) return;
            newImageUri = uri;
            if (getView() != null) showSelectedImage();
        });
        if (getArguments() != null) {
            postId = getArguments().getString(ARG_POST_ID);
            currentCaption = getArguments().getString(ARG_CAPTION);
            currentImageUrl = getArguments().getString(ARG_IMAGE_URL);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_edit_post, container, false);
        initializeViews(view);
        loadCurrentPostData();
        setupClickListeners();
        return view;
    }

    private void initializeViews(View view) {
        currentImageView = view.findViewById(R.id.currentImageView);
        captionEditText = view.findViewById(R.id.captionEditText);
        changeImageButton = view.findViewById(R.id.changeImageButton);
        updatePostButton = view.findViewById(R.id.updatePostButton);
        deletePostButton = view.findViewById(R.id.deletePostButton);
    }

    private void loadCurrentPostData() {
        captionEditText.setText(currentCaption);
        if (newImageUri != null) showSelectedImage();
        else UiUtils.loadImage(currentImageView, currentImageUrl);
    }

    private void showSelectedImage() {
        Glide.with(this).load(newImageUri).centerCrop().into(currentImageView);
    }

    private void setupClickListeners() {
        changeImageButton.setOnClickListener(v -> openImagePicker());
        updatePostButton.setOnClickListener(v -> updatePost());
        deletePostButton.setOnClickListener(v -> confirmDeletePost());
    }

    private void openImagePicker() {
        imagePickerLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void updatePost() {
        String newCaption = captionEditText.getText().toString().trim();
        if (newCaption.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_write_a_caption), Toast.LENGTH_SHORT).show();
            return;
        }

        updatePostButton.setEnabled(false);
        updatePostButton.setText(getString(R.string.updating));

        if (newImageUri != null) {
            uploadNewImageAndUpdate(newCaption);
        } else {
            savePost(newCaption, null, null);
        }
    }

    private void uploadNewImageAndUpdate(String newCaption) {
        ImageUtils.prepare(requireContext(), newImageUri, ImageUtils.FULL_SIZE, new ImageUtils.ImageCallback() {
            @Override
            public void onReady(Bitmap image, Bitmap thumbnail) {
                String baseName = ImageUtils.newFileName("post", image);
                SupabaseManager.getInstance().uploadImage(image, baseName + ".jpg", new SupabaseManager.UploadCallback() {
                    @Override
                    public void onSuccess(String fullUrl) {
                        SupabaseManager.getInstance().uploadImage(thumbnail, baseName + "_thumb.jpg", new SupabaseManager.UploadCallback() {
                            @Override
                            public void onSuccess(String thumbUrl) {
                                savePost(newCaption, fullUrl, thumbUrl);
                            }

                            @Override
                            public void onError(String error) {
                                savePost(newCaption, fullUrl, fullUrl);
                            }
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showUpdateError(getString(R.string.upload_failed, error)));
                    }
                });
            }

            @Override
            public void onError() {
                runOnUI(() -> showUpdateError(getString(R.string.failed_to_process_image)));
            }
        });
    }

    private void showUpdateError(String message) {
        updatePostButton.setEnabled(true);
        updatePostButton.setText(getString(R.string.update_post));
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    private JSONObject imageData(String imageUrl, String thumbnailUrl) throws JSONException {
        JSONObject data = new JSONObject();
        data.put("image_url", imageUrl);
        data.put("thumbnail_url", thumbnailUrl);
        return data;
    }

    private void savePost(String caption, String imageUrl, String thumbnailUrl) {
        JSONObject data;
        try {
            data = imageUrl != null ? imageData(imageUrl, thumbnailUrl) : new JSONObject();
            data.put("caption", caption);
        } catch (JSONException e) {
            runOnUI(() -> showUpdateError(getString(R.string.error_with_message, e.getMessage())));
            return;
        }

        SupabaseManager.getInstance().update("posts", "id=eq." + postId, data, new SupabaseManager.DbCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                if (imageUrl != null) replaceFirstPostImage(imageUrl, thumbnailUrl);
                else finishUpdate();
            }

            @Override
            public void onError(String error) {
                runOnUI(() -> showUpdateError(getString(R.string.failed_to_update_post)));
            }
        });
    }

    private void replaceFirstPostImage(String imageUrl, String thumbnailUrl) {
        SupabaseManager.getInstance().select("post_images",
                "post_id=eq." + postId + "&select=id&order=sort_order.asc&limit=1",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        JSONObject row = results.optJSONObject(0);
                        if (row == null) {
                            deleteImageFiles(currentImageUrl);
                            finishUpdate();
                        } else {
                            updatePostImage(JsonUtils.string(row, "id"), imageUrl, thumbnailUrl);
                        }
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showUpdateError(getString(R.string.failed_to_update_post)));
                    }
                });
    }

    private void updatePostImage(String imageId, String imageUrl, String thumbnailUrl) {
        JSONObject data;
        try {
            data = imageData(imageUrl, thumbnailUrl);
        } catch (JSONException e) {
            runOnUI(() -> showUpdateError(getString(R.string.failed_to_update_post)));
            return;
        }

        SupabaseManager.getInstance().update("post_images", "id=eq." + imageId, data, new SupabaseManager.DbCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                deleteImageFiles(currentImageUrl);
                finishUpdate();
            }

            @Override
            public void onError(String error) {
                runOnUI(() -> showUpdateError(getString(R.string.failed_to_update_post)));
            }
        });
    }

    private void finishUpdate() {
        runOnUI(() -> {
            Toast.makeText(getContext(), getString(R.string.post_updated_successfully), Toast.LENGTH_SHORT).show();
            closeScreen();
        });
    }

    private void confirmDeletePost() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(getContext())
                .setTitle(getString(R.string.delete_post))
                .setMessage(getString(R.string.confirm_delete_post))
                .setPositiveButton(getString(R.string.delete), (dialog, which) -> deletePost())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void deletePost() {
        deletePostButton.setEnabled(false);
        deletePostButton.setText(getString(R.string.deleting));

        SupabaseManager.getInstance().select("post_images", "post_id=eq." + postId + "&select=image_url",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        Set<String> urls = new LinkedHashSet<>();
                        urls.add(currentImageUrl);
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row != null) urls.add(JsonUtils.string(row, "image_url"));
                        }
                        deletePostRow(urls);
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showDeleteError());
                    }
                });
    }

    private void deletePostRow(Set<String> imageUrls) {
        SupabaseManager.getInstance().delete("posts", "id=eq." + postId,
                new SupabaseManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        for (String url : imageUrls) deleteImageFiles(url);
                        runOnUI(() -> {
                            Toast.makeText(getContext(), getString(R.string.post_deleted_successfully), Toast.LENGTH_SHORT).show();
                            closeScreen();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showDeleteError());
                    }
                });
    }

    private void showDeleteError() {
        deletePostButton.setEnabled(true);
        deletePostButton.setText(getString(R.string.delete_post));
        Toast.makeText(getContext(), getString(R.string.failed_to_delete_post), Toast.LENGTH_SHORT).show();
    }

    private void deleteImageFiles(String url) {
        String fileName = ImageUtils.fileNameFromUrl(url);
        if (fileName == null) return;
        deleteImageFile(fileName);
        if (fileName.endsWith(".jpg")) {
            deleteImageFile(fileName.substring(0, fileName.length() - 4) + "_thumb.jpg");
        }
    }

    private void deleteImageFile(String fileName) {
        SupabaseManager.getInstance().deleteImage(fileName, new SupabaseManager.SimpleCallback() {
            @Override public void onSuccess() {}
            @Override public void onError(String error) {}
        });
    }
}
