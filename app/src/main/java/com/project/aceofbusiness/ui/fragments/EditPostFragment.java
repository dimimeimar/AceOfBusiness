package com.project.aceofbusiness.ui.fragments;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;

import org.json.JSONObject;

import java.io.IOException;

public class EditPostFragment extends Fragment {
    private static final int PICK_IMAGE_REQUEST = 1;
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
    private boolean imageChanged = false;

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
        loadImageFromUrl(currentImageView, currentImageUrl);
    }

    private void setupClickListeners() {
        changeImageButton.setOnClickListener(v -> openImagePicker());
        updatePostButton.setOnClickListener(v -> updatePost());
        deletePostButton.setOnClickListener(v -> confirmDeletePost());
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == getActivity().RESULT_OK
                && data != null && data.getData() != null) {
            newImageUri = data.getData();
            imageChanged = true;
            try {
                Bitmap bitmap = getCorrectlyOrientedBitmap(newImageUri);
                bitmap = scaleBitmapIfNeeded(bitmap, 1920);
                currentImageView.setImageBitmap(bitmap);
                currentImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            } catch (IOException e) {
                Toast.makeText(getContext(), getString(R.string.failed_to_load_image), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updatePost() {
        String newCaption = captionEditText.getText().toString().trim();
        if (newCaption.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_write_a_caption), Toast.LENGTH_SHORT).show();
            return;
        }

        updatePostButton.setEnabled(false);
        updatePostButton.setText(getString(R.string.updating));

        if (imageChanged && newImageUri != null) {
            uploadNewImageAndUpdate(newCaption);
        } else {
            updatePostInSupabase(newCaption, currentImageUrl, null);
        }
    }

    private void uploadNewImageAndUpdate(String newCaption) {
        try {
            Bitmap original = getCorrectlyOrientedBitmap(newImageUri);
            Bitmap fullSize = scaleBitmapIfNeeded(original, 1920);
            Bitmap thumbnail = createThumbnail(original, 400);

            long timestamp = System.currentTimeMillis();
            String fullFileName = "post_" + timestamp + ".jpg";
            String thumbFileName = "post_" + timestamp + "_thumb.jpg";

            SupabaseManager.getInstance().uploadImage(fullSize, fullFileName, new SupabaseManager.UploadCallback() {
                @Override
                public void onSuccess(String fullUrl) {
                    SupabaseManager.getInstance().uploadImage(thumbnail, thumbFileName, new SupabaseManager.UploadCallback() {
                        @Override
                        public void onSuccess(String thumbUrl) {
                            getActivity().runOnUiThread(() -> {
                                deleteOldImageIfNeeded();
                                updatePostInSupabase(newCaption, fullUrl, thumbUrl);
                            });
                        }

                        @Override
                        public void onError(String error) {
                            getActivity().runOnUiThread(() -> {
                                deleteOldImageIfNeeded();
                                updatePostInSupabase(newCaption, fullUrl, fullUrl);
                            });
                        }
                    });
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
                        updatePostButton.setEnabled(true);
                        updatePostButton.setText(getString(R.string.update_post));
                        Toast.makeText(getContext(), getString(R.string.upload_failed, error), Toast.LENGTH_LONG).show();
                    });
                }
            });
        } catch (IOException e) {
            updatePostButton.setEnabled(true);
            updatePostButton.setText(getString(R.string.update_post));
            Toast.makeText(getContext(), getString(R.string.failed_to_process_image), Toast.LENGTH_SHORT).show();
        }
    }

    private void updatePostInSupabase(String caption, String imageUrl, String thumbnailUrl) {
        try {
            JSONObject data = new JSONObject();
            data.put("caption", caption);
            data.put("image_url", imageUrl);
            if (thumbnailUrl != null) {
                data.put("thumbnail_url", thumbnailUrl);
            }

            SupabaseManager.getInstance().update("posts", "id=eq." + postId, data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            getActivity().runOnUiThread(() -> {
                                updatePostButton.setEnabled(true);
                                updatePostButton.setText(getString(R.string.update_post));
                                Toast.makeText(getContext(), getString(R.string.post_updated_successfully), Toast.LENGTH_SHORT).show();
                                getParentFragmentManager().popBackStack();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            getActivity().runOnUiThread(() -> {
                                updatePostButton.setEnabled(true);
                                updatePostButton.setText(getString(R.string.update_post));
                                Toast.makeText(getContext(), getString(R.string.failed_to_update_post), Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
        } catch (Exception e) {
            updatePostButton.setEnabled(true);
            updatePostButton.setText(getString(R.string.update_post));
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDeletePost() {
        new android.app.AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.delete_post))
                .setMessage(getString(R.string.confirm_delete_post))
                .setPositiveButton(getString(R.string.delete), (dialog, which) -> deletePost())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void deletePost() {
        deletePostButton.setEnabled(false);
        deletePostButton.setText(getString(R.string.deleting));
        deleteOldImageIfNeeded();

        SupabaseManager.getInstance().delete("posts", "id=eq." + postId,
                new SupabaseManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        getActivity().runOnUiThread(() -> {
                            deletePostButton.setEnabled(true);
                            deletePostButton.setText(getString(R.string.delete_post));
                            Toast.makeText(getContext(), getString(R.string.post_deleted_successfully), Toast.LENGTH_SHORT).show();
                            getParentFragmentManager().popBackStack();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() -> {
                            deletePostButton.setEnabled(true);
                            deletePostButton.setText(getString(R.string.delete_post));
                            Toast.makeText(getContext(), getString(R.string.failed_to_delete_post), Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    private void deleteOldImageIfNeeded() {
        if (currentImageUrl != null && currentImageUrl.startsWith("http")) {
            String fileName = currentImageUrl.substring(currentImageUrl.lastIndexOf("/") + 1);
            SupabaseManager.getInstance().deleteImage(fileName, new SupabaseManager.SimpleCallback() {
                @Override public void onSuccess() { Log.d("EditPost", "Old image deleted"); }
                @Override public void onError(String error) { Log.e("EditPost", "Failed to delete old image: " + error); }
            });
        }
    }

    private void loadImageFromUrl(ImageView imageView, String imagePath) {
        if (imagePath == null || imagePath.isEmpty() || !imagePath.startsWith("http")) {
            imageView.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL(imagePath);
                Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(url.openConnection().getInputStream());
                getActivity().runOnUiThread(() -> {
                    if (bitmap != null) imageView.setImageBitmap(bitmap);
                    else imageView.setImageResource(android.R.drawable.ic_menu_gallery);
                });
            } catch (Exception e) {
                getActivity().runOnUiThread(() ->
                        imageView.setImageResource(android.R.drawable.ic_menu_gallery));
            }
        }).start();
    }

    private Bitmap getCorrectlyOrientedBitmap(Uri imageUri) throws IOException {
        Bitmap originalBitmap = MediaStore.Images.Media.getBitmap(
                getActivity().getContentResolver(), imageUri);

        int orientation = android.media.ExifInterface.ORIENTATION_NORMAL;
        try (java.io.InputStream inputStream = getActivity().getContentResolver().openInputStream(imageUri)) {
            if (inputStream != null) {
                android.media.ExifInterface exif = new android.media.ExifInterface(inputStream);
                orientation = exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (Exception e) { return originalBitmap; }

        int rotationDegrees = 0;
        switch (orientation) {
            case android.media.ExifInterface.ORIENTATION_ROTATE_90: rotationDegrees = 90; break;
            case android.media.ExifInterface.ORIENTATION_ROTATE_180: rotationDegrees = 180; break;
            case android.media.ExifInterface.ORIENTATION_ROTATE_270: rotationDegrees = 270; break;
        }

        if (rotationDegrees == 0) return originalBitmap;

        android.graphics.Matrix matrix = new android.graphics.Matrix();
        matrix.postRotate(rotationDegrees);
        try {
            Bitmap rotated = Bitmap.createBitmap(originalBitmap, 0, 0,
                    originalBitmap.getWidth(), originalBitmap.getHeight(), matrix, true);
            if (rotated != originalBitmap) originalBitmap.recycle();
            return rotated;
        } catch (Exception e) { return originalBitmap; }
    }

    private Bitmap scaleBitmapIfNeeded(Bitmap bitmap, int maxSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= maxSize && height <= maxSize) return bitmap;
        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        Bitmap scaled = Bitmap.createScaledBitmap(bitmap, Math.round(width * scale), Math.round(height * scale), true);
        if (scaled != bitmap) bitmap.recycle();
        return scaled;
    }

    private Bitmap createThumbnail(Bitmap original, int maxSize) {
        int width = original.getWidth();
        int height = original.getHeight();
        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        if (scale >= 1f) return original;
        int newWidth = Math.round(width * scale);
        int newHeight = Math.round(height * scale);
        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }
}