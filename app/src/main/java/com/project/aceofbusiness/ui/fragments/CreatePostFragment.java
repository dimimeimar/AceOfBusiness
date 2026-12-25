package com.project.aceofbusiness.ui.fragments;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.SelectedImagesAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.utils.ImageUtils;
import com.project.aceofbusiness.utils.JsonUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class CreatePostFragment extends BaseFragment {
    private static final String ARG_BUSINESS_ID = "business_id";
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

    private ActivityResultLauncher<PickVisualMediaRequest> imagePickerLauncher;

    public CreatePostFragment() {
    }

    public static CreatePostFragment newInstance(String businessId) {
        CreatePostFragment fragment = new CreatePostFragment();
        Bundle args = new Bundle();
        args.putString(ARG_BUSINESS_ID, businessId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
        userBusinesses = new ArrayList<>();
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.PickMultipleVisualMedia(MAX_IMAGES), this::onImagesPicked);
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
        updateImagePreview();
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
            closeScreen();
            return;
        }

        SupabaseManager.getInstance().select(
                "businesses",
                "owner_id=eq." + currentUserId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            userBusinesses.clear();
                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    Business business = new Business();
                                    business.setId(JsonUtils.string(obj, "id"));
                                    business.setName(JsonUtils.string(obj, "name"));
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
                        runOnUI(() ->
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

        String presetId = getArguments() != null ? getArguments().getString(ARG_BUSINESS_ID) : null;
        for (int i = 0; i < userBusinesses.size(); i++) {
            if (userBusinesses.size() == 1 || userBusinesses.get(i).getId().equals(presetId)) {
                selectedBusiness = userBusinesses.get(i);
                businessSpinner.setSelection(i + 1);
                break;
            }
        }
        businessSpinner.setVisibility(userBusinesses.size() > 1 ? View.VISIBLE : View.GONE);

        if (userBusinesses.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.need_to_create_business_first), Toast.LENGTH_LONG).show();
            closeScreen();
        }
    }

    private void openImagePicker() {
        if (selectedImageUris.size() >= MAX_IMAGES) {
            Toast.makeText(getContext(), getString(R.string.max_photos_reached), Toast.LENGTH_SHORT).show();
            return;
        }
        imagePickerLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void onImagesPicked(List<Uri> uris) {
        if (uris == null || uris.isEmpty()) return;

        int availableSlots = Math.max(0, MAX_IMAGES - selectedImageUris.size());
        if (uris.size() > availableSlots) {
            Toast.makeText(getContext(), getString(R.string.max_photos_reached), Toast.LENGTH_SHORT).show();
        }
        selectedImageUris.addAll(uris.subList(0, Math.min(uris.size(), availableSlots)));
        if (getView() != null) updateImagePreview();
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
        uploadImageAt(requireContext().getApplicationContext(), new ArrayList<>(selectedImageUris),
                new ArrayList<>(), selectedBusiness.getId(), caption);
    }

    private void uploadImageAt(android.content.Context context, List<Uri> uris, List<String[]> uploaded,
                               String businessId, String caption) {
        if (uploaded.size() >= uris.size()) {
            savePost(uploaded, businessId, caption);
            return;
        }

        ImageUtils.prepare(context, uris.get(uploaded.size()), ImageUtils.FULL_SIZE, new ImageUtils.ImageCallback() {
            @Override
            public void onReady(Bitmap image, Bitmap thumbnail) {
                String baseName = ImageUtils.newFileName("post", image);
                SupabaseManager.getInstance().uploadImage(image, baseName + ".jpg", new SupabaseManager.UploadCallback() {
                    @Override
                    public void onSuccess(String fullUrl) {
                        SupabaseManager.getInstance().uploadImage(thumbnail, baseName + "_thumb.jpg", new SupabaseManager.UploadCallback() {
                            @Override
                            public void onSuccess(String thumbUrl) {
                                uploaded.add(new String[]{fullUrl, thumbUrl});
                                uploadImageAt(context, uris, uploaded, businessId, caption);
                            }

                            @Override
                            public void onError(String error) {
                                uploaded.add(new String[]{fullUrl, fullUrl});
                                uploadImageAt(context, uris, uploaded, businessId, caption);
                            }
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showPostError(getString(R.string.upload_failed, error)));
                    }
                });
            }

            @Override
            public void onError() {
                runOnUI(() -> showPostError(getString(R.string.failed_to_process_image)));
            }
        });
    }

    private void showPostError(String message) {
        postButton.setEnabled(true);
        postButton.setText(getString(R.string.post_button_label));
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    private void savePost(List<String[]> uploaded, String businessId, String caption) {
        JSONObject data = new JSONObject();
        try {
            data.put("business_id", businessId);
            data.put("owner_id", userManager.getCurrentUserId());
            data.put("caption", caption);
            data.put("image_url", uploaded.get(0)[0]);
            data.put("thumbnail_url", uploaded.get(0)[1]);
            data.put("image_count", uploaded.size());
            data.put("likes_count", 0);
        } catch (Exception e) {
            runOnUI(() -> showPostError(getString(R.string.error_with_message, e.getMessage())));
            return;
        }

        SupabaseManager.getInstance().insert("posts", data, new SupabaseManager.DbCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                savePostImageAt(uploaded, JsonUtils.string(result, "id"), 0);
            }

            @Override
            public void onError(String error) {
                runOnUI(() -> showPostError(getString(R.string.failed_to_create_post, error)));
            }
        });
    }

    private void savePostImageAt(List<String[]> uploaded, String postId, int index) {
        if (index >= uploaded.size()) {
            runOnUI(() -> {
                postButton.setEnabled(true);
                postButton.setText(getString(R.string.post_button_label));
                Toast.makeText(getContext(), getString(R.string.post_created_successfully), Toast.LENGTH_SHORT).show();
                closeScreen();
            });
            return;
        }

        JSONObject data = new JSONObject();
        try {
            data.put("post_id", postId);
            data.put("image_url", uploaded.get(index)[0]);
            data.put("thumbnail_url", uploaded.get(index)[1]);
            data.put("sort_order", index);
        } catch (Exception e) {
            savePostImageAt(uploaded, postId, index + 1);
            return;
        }

        SupabaseManager.getInstance().insert("post_images", data, new SupabaseManager.DbCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                savePostImageAt(uploaded, postId, index + 1);
            }

            @Override
            public void onError(String error) {
                savePostImageAt(uploaded, postId, index + 1);
            }
        });
    }
}
