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
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.SelectedImagesAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class CreatePostFragment extends Fragment {
    private static final int PICK_IMAGES_REQUEST = 1;
    private static final int MAX_IMAGES = 10;

    private Spinner businessSpinner;
    private MaterialButton addPhotosButton;
    private TextView photoCountLabel;
    private RecyclerView selectedImagesRecyclerView;
    private EditText captionEditText;
    private Button postButton;

    private UserManager userManager;
    private List<Business> userBusinesses;
    private Business selectedBusiness;
    private final List<Uri> selectedImageUris = new ArrayList<>();
    private SelectedImagesAdapter selectedImagesAdapter;

    private final List<String[]> uploadedImageUrls = new ArrayList<>();

    public CreatePostFragment() {
    }

    public static CreatePostFragment newInstance() {
        return new CreatePostFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
        userBusinesses = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_post, container, false);
        initializeViews(view);
        setupBusinessSpinner();
        setupImageSelection();
        setupPostButton();
        loadUserBusinesses();
        return view;
    }

    private void initializeViews(View view) {
        businessSpinner = view.findViewById(R.id.businessSpinner);
        addPhotosButton = view.findViewById(R.id.addPhotosButton);
        photoCountLabel = view.findViewById(R.id.photoCountLabel);
        selectedImagesRecyclerView = view.findViewById(R.id.selectedImagesRecyclerView);
        captionEditText = view.findViewById(R.id.captionEditText);
        postButton = view.findViewById(R.id.postButton);

        selectedImagesAdapter = new SelectedImagesAdapter(getContext(), selectedImageUris, this::removeImageAt);
        selectedImagesRecyclerView.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        selectedImagesRecyclerView.setAdapter(selectedImagesAdapter);
    }

    private void setupBusinessSpinner() {
        businessSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedBusiness = (position > 0 && userBusinesses.size() > position - 1)
                        ? userBusinesses.get(position - 1) : null;
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) { selectedBusiness = null; }
        });
    }

    private void setupImageSelection() {
        addPhotosButton.setOnClickListener(v -> openImagePicker());
    }

    private void setupPostButton() {
        postButton.setOnClickListener(v -> createPost());
    }

    private void loadUserBusinesses() {
        String currentUserId = userManager.getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(getContext(), getString(R.string.user_not_authenticated), Toast.LENGTH_SHORT).show();
            getParentFragmentManager().popBackStack();
            return;
        }

        SupabaseManager.getInstance().select(
                "businesses",
                "owner_id=eq." + currentUserId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        getActivity().runOnUiThread(() -> {
                            userBusinesses.clear();
                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    Business business = new Business();
                                    business.setId(obj.optString("id"));
                                    business.setName(obj.optString("name"));
                                    userBusinesses.add(business);
                                } catch (Exception e) {
                                    Log.e("CreatePost", "Parse error: " + e.getMessage());
                                }
                            }
                            updateBusinessSpinner();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() ->
                                Toast.makeText(getContext(), getString(R.string.failed_to_load_businesses), Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }

    private void updateBusinessSpinner() {
        List<String> businessNames = new ArrayList<>();
        businessNames.add(getString(R.string.select_a_business));
        for (Business business : userBusinesses) businessNames.add(business.getName());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, businessNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        businessSpinner.setAdapter(adapter);

        if (userBusinesses.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.need_to_create_business_first), Toast.LENGTH_LONG).show();
            getParentFragmentManager().popBackStack();
        }
    }

    private void openImagePicker() {
        if (selectedImageUris.size() >= MAX_IMAGES) {
            Toast.makeText(getContext(), getString(R.string.max_photos_reached), Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, PICK_IMAGES_REQUEST);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_IMAGES_REQUEST || resultCode != getActivity().RESULT_OK || data == null) return;

        List<Uri> newUris = new ArrayList<>();
        if (data.getClipData() != null) {
            int count = data.getClipData().getItemCount();
            for (int i = 0; i < count; i++) {
                newUris.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            newUris.add(data.getData());
        }

        int availableSlots = MAX_IMAGES - selectedImageUris.size();
        if (newUris.size() > availableSlots) {
            Toast.makeText(getContext(), getString(R.string.max_photos_reached), Toast.LENGTH_SHORT).show();
            newUris = newUris.subList(0, Math.max(0, availableSlots));
        }

        selectedImageUris.addAll(newUris);
        updateImagePreview();
    }

    private void removeImageAt(int position) {
        if (position >= 0 && position < selectedImageUris.size()) {
            selectedImageUris.remove(position);
            updateImagePreview();
        }
    }

    private void updateImagePreview() {
        selectedImagesAdapter.notifyDataSetChanged();
        if (selectedImageUris.isEmpty()) {
            selectedImagesRecyclerView.setVisibility(View.GONE);
            photoCountLabel.setText(getString(R.string.no_photos_selected));
        } else {
            selectedImagesRecyclerView.setVisibility(View.VISIBLE);
            photoCountLabel.setText(getString(R.string.photos_selected_count, selectedImageUris.size()));
        }
    }

    private void createPost() {
        if (selectedBusiness == null) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_business), Toast.LENGTH_SHORT).show();
            return;
        }

        String caption = captionEditText.getText().toString().trim();
        if (caption.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_write_a_caption), Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedImageUris.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_select_an_image), Toast.LENGTH_SHORT).show();
            return;
        }

        postButton.setEnabled(false);
        postButton.setText(getString(R.string.uploading));
        uploadedImageUrls.clear();

        uploadImageAt(0, caption);
    }

    private void uploadImageAt(int index, String caption) {
        if (index >= selectedImageUris.size()) {
            savePostToSupabase(caption);
            return;
        }

        try {
            Bitmap original = getCorrectlyOrientedBitmap(selectedImageUris.get(index));
            Bitmap thumbnail = createThumbnail(original, 400);
            Bitmap fullSize = scaleBitmapIfNeeded(original, 1920);

            long timestamp = System.currentTimeMillis();
            String fullFileName = "post_" + timestamp + "_" + index + ".jpg";
            String thumbFileName = "post_" + timestamp + "_" + index + "_thumb.jpg";

            SupabaseManager.getInstance().uploadImage(fullSize, fullFileName, new SupabaseManager.UploadCallback() {
                @Override
                public void onSuccess(String fullUrl) {
                    SupabaseManager.getInstance().uploadImage(thumbnail, thumbFileName, new SupabaseManager.UploadCallback() {
                        @Override
                        public void onSuccess(String thumbUrl) {
                            uploadedImageUrls.add(new String[]{fullUrl, thumbUrl});
                            uploadImageAt(index + 1, caption);
                        }

                        @Override
                        public void onError(String error) {
                            uploadedImageUrls.add(new String[]{fullUrl, fullUrl});
                            uploadImageAt(index + 1, caption);
                        }
                    });
                }

                @Override
                public void onError(String error) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> {
                            postButton.setEnabled(true);
                            postButton.setText(getString(R.string.post_button_label));
                            Toast.makeText(getContext(), getString(R.string.upload_failed, error), Toast.LENGTH_LONG).show();
                        });
                    }
                }
            });
        } catch (IOException e) {
            postButton.setEnabled(true);
            postButton.setText(getString(R.string.post_button_label));
            Toast.makeText(getContext(), getString(R.string.failed_to_process_image), Toast.LENGTH_SHORT).show();
        }
    }

    private void savePostToSupabase(String caption) {
        try {
            String firstFullUrl = uploadedImageUrls.get(0)[0];
            String firstThumbUrl = uploadedImageUrls.get(0)[1];

            JSONObject data = new JSONObject();
            data.put("business_id", selectedBusiness.getId());
            data.put("owner_id", userManager.getCurrentUserId());
            data.put("caption", caption);
            data.put("image_url", firstFullUrl);
            data.put("thumbnail_url", firstThumbUrl);
            data.put("image_count", uploadedImageUrls.size());
            data.put("likes_count", 0);

            SupabaseManager.getInstance().insert("posts", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    String postId = result.optString("id");
                    saveAllPostImages(postId);
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
                        postButton.setEnabled(true);
                        postButton.setText(getString(R.string.post_button_label));
                        Toast.makeText(getContext(), getString(R.string.failed_to_create_post, error), Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } catch (Exception e) {
            getActivity().runOnUiThread(() -> {
                postButton.setEnabled(true);
                postButton.setText(getString(R.string.post_button_label));
                Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void saveAllPostImages(String postId) {
        saveImageRowAt(postId, 0);
    }

    private void saveImageRowAt(String postId, int index) {
        if (index >= uploadedImageUrls.size()) {
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    postButton.setEnabled(true);
                    postButton.setText(getString(R.string.post_button_label));
                    Toast.makeText(getContext(), getString(R.string.post_created_successfully), Toast.LENGTH_SHORT).show();
                    getParentFragmentManager().popBackStack();
                });
            }
            return;
        }

        try {
            String[] urls = uploadedImageUrls.get(index);
            JSONObject data = new JSONObject();
            data.put("post_id", postId);
            data.put("image_url", urls[0]);
            data.put("thumbnail_url", urls[1]);
            data.put("sort_order", index);

            SupabaseManager.getInstance().insert("post_images", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    saveImageRowAt(postId, index + 1);
                }

                @Override
                public void onError(String error) {
                    saveImageRowAt(postId, index + 1);
                }
            });
        } catch (Exception e) {
            saveImageRowAt(postId, index + 1);
        }
    }

    private Bitmap getCorrectlyOrientedBitmap(Uri imageUri) throws IOException {
        Bitmap originalBitmap = MediaStore.Images.Media.getBitmap(
                getActivity().getContentResolver(), imageUri);

        int orientation = android.media.ExifInterface.ORIENTATION_NORMAL;
        try (java.io.InputStream inputStream = getActivity().getContentResolver().openInputStream(imageUri)) {
            if (inputStream != null) {
                android.media.ExifInterface exif = new android.media.ExifInterface(inputStream);
                orientation = exif.getAttributeInt(
                        android.media.ExifInterface.TAG_ORIENTATION,
                        android.media.ExifInterface.ORIENTATION_NORMAL);
            }
        } catch (Exception e) {
            return originalBitmap;
        }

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
        } catch (Exception e) {
            return originalBitmap;
        }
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