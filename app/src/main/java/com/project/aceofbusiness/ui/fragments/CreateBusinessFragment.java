package com.project.aceofbusiness.ui.fragments;

import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.CategoryPickerAdapter;
import com.project.aceofbusiness.managers.GeocodingManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.ui.activities.MainActivity;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CreateBusinessFragment extends Fragment {
    private EditText editTextBusinessName, editTextBusinessDescription,
            editTextBusinessAddress, editTextBusinessPhone, editTextBusinessEmail;
    private MaterialButton categoryPickerButton;
    private Button addBusinessButton;
    private UserManager userManager;
    private List<String> categoriesList;
    private String selectedCategory = "";
    private int selectedCategoryIndex = 0;
    private ImageView businessProfileImageView;
    private LinearLayout profileImageSelectionLayout;
    private Uri selectedProfileImageUri;
    private ActivityResultLauncher<Intent> profileImagePickerLauncher;

    public CreateBusinessFragment() {
    }

    public static CreateBusinessFragment newInstance() {
        return new CreateBusinessFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
        setupProfileImagePickerLauncher();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_create_business, container, false);
        ScrollView scrollView = view.findViewById(R.id.scrollView);
        if (scrollView != null) {
            scrollView.setFocusableInTouchMode(true);
            scrollView.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        }
        initializeViews(view);
        setupCategoryPicker();
        setupAddBusinessButton();
        setupProfileImagePicker();
        return view;
    }

    private void initializeViews(View view) {
        editTextBusinessName = view.findViewById(R.id.editTextBusinessName);
        editTextBusinessDescription = view.findViewById(R.id.editTextBusinessDescription);
        editTextBusinessAddress = view.findViewById(R.id.editTextBusinessAddress);
        editTextBusinessPhone = view.findViewById(R.id.editTextBusinessPhone);
        editTextBusinessEmail = view.findViewById(R.id.editTextBusinessEmail);
        categoryPickerButton = view.findViewById(R.id.categoryPickerButton);
        addBusinessButton = view.findViewById(R.id.addBusinessButton);
        categoriesList = new ArrayList<>();
        businessProfileImageView = view.findViewById(R.id.businessProfileImageView);
        profileImageSelectionLayout = view.findViewById(R.id.profileImageSelectionLayout);
    }

    private void setupCategoryPicker() {
        String[] categoriesArray = getResources().getStringArray(R.array.categories);
        categoriesList = new ArrayList<>(Arrays.asList(categoriesArray));
        categoryPickerButton.setOnClickListener(v -> showCategoryPickerDialog());
    }

    private void showCategoryPickerDialog() {
        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_category_picker);
        dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        dialog.getWindow().setLayout(
                (int) (getResources().getDisplayMetrics().widthPixels * 0.9),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        );

        EditText searchEditText = dialog.findViewById(R.id.categorySearchEditText);
        RecyclerView recyclerView = dialog.findViewById(R.id.categoryRecyclerView);

        List<String> filteredList = new ArrayList<>(categoriesList);

        CategoryPickerAdapter adapter = new CategoryPickerAdapter(filteredList, (category, index) -> {
            selectedCategory = category;
            selectedCategoryIndex = categoriesList.indexOf(category);
            categoryPickerButton.setText(category);
            dialog.dismiss();
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                String query = s.toString().toLowerCase().trim();
                filteredList.clear();
                for (String cat : categoriesList) {
                    if (cat.toLowerCase().contains(query)) filteredList.add(cat);
                }
                adapter.notifyDataSetChanged();
            }
        });

        dialog.show();
    }

    private void setupAddBusinessButton() {
        addBusinessButton.setOnClickListener(v -> addBusiness());
    }

    private void addBusiness() {
        String name = editTextBusinessName.getText().toString().trim();
        String description = editTextBusinessDescription.getText().toString().trim();
        String address = editTextBusinessAddress.getText().toString().trim();
        String phone = editTextBusinessPhone.getText().toString().trim();
        String email = editTextBusinessEmail.getText().toString().trim();

        if (name.isEmpty() || description.isEmpty() || address.isEmpty() || phone.isEmpty() || email.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_fill_all_fields), Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedCategory.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_select_category), Toast.LENGTH_SHORT).show();
            return;
        }

        if (!MainActivity.isValidEmail(email)) {
            Toast.makeText(getContext(), getString(R.string.please_enter_valid_email), Toast.LENGTH_SHORT).show();
            return;
        }

        if (selectedProfileImageUri != null) {
            uploadProfileImageAndSaveBusiness(name, description, address, phone, email);
        } else {
            saveBusinessToSupabase(name, description, address, phone, email, null);
        }
    }

    private void uploadProfileImageAndSaveBusiness(String name, String description, String address, String phone, String email) {
        addBusinessButton.setEnabled(false);
        addBusinessButton.setText(getString(R.string.uploading_image));

        try {
            android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(
                    getActivity().getContentResolver(),
                    selectedProfileImageUri
            );
            bitmap = scaleBitmapIfNeeded(bitmap, 1024);
            String fileName = "business_profile_" + System.currentTimeMillis() + ".jpg";

            SupabaseManager.getInstance().uploadImage(bitmap, fileName, new SupabaseManager.UploadCallback() {
                @Override
                public void onSuccess(String publicUrl) {
                    getActivity().runOnUiThread(() ->
                            saveBusinessToSupabase(name, description, address, phone, email, publicUrl));
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
                        addBusinessButton.setEnabled(true);
                        addBusinessButton.setText(getString(R.string.add_business));
                        Toast.makeText(getContext(), getString(R.string.image_upload_failed, error), Toast.LENGTH_LONG).show();
                    });
                }
            });
        } catch (Exception e) {
            addBusinessButton.setEnabled(true);
            addBusinessButton.setText(getString(R.string.add_business));
            Toast.makeText(getContext(), getString(R.string.failed_to_process_image), Toast.LENGTH_SHORT).show();
        }
    }

    private void saveBusinessToSupabase(String name, String description, String address, String phone, String email, String profileImageUrl) {
        addBusinessButton.setEnabled(false);
        addBusinessButton.setText(getString(R.string.saving));

        GeocodingManager.geocodeAddress(address, new GeocodingManager.GeocodingCallback() {
            @Override
            public void onSuccess(double latitude, double longitude) {
                insertBusiness(name, description, address, phone, email, profileImageUrl, latitude, longitude);
            }

            @Override
            public void onError(String error) {
                insertBusiness(name, description, address, phone, email, profileImageUrl, 0, 0);
            }
        });
    }

    private void insertBusiness(String name, String description, String address, String phone, String email, String profileImageUrl, double latitude, double longitude) {
        try {
            JSONObject data = new JSONObject();
            data.put("name", name);
            data.put("description", description);
            data.put("address", address);
            data.put("phone", phone);
            data.put("email", email);
            data.put("owner_id", userManager.getCurrentUserId());
            data.put("category", selectedCategory);
            data.put("category_index", selectedCategoryIndex);
            data.put("latitude", latitude);
            data.put("longitude", longitude);
            if (profileImageUrl != null) {
                data.put("profile_image_url", profileImageUrl);
            }

            SupabaseManager.getInstance().insert("businesses", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    getActivity().runOnUiThread(() -> {
                        addBusinessButton.setEnabled(true);
                        addBusinessButton.setText(getString(R.string.add_business));
                        Toast.makeText(getContext(), getString(R.string.business_added_successfully), Toast.LENGTH_SHORT).show();
                        clearFields();
                    });
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
                        addBusinessButton.setEnabled(true);
                        addBusinessButton.setText(getString(R.string.add_business));
                        Toast.makeText(getContext(), getString(R.string.failed_to_add_business, error), Toast.LENGTH_SHORT).show();
                    });
                }
            });
        } catch (Exception e) {
            getActivity().runOnUiThread(() -> {
                addBusinessButton.setEnabled(true);
                addBusinessButton.setText(getString(R.string.add_business));
                Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
            });
        }
    }

    private android.graphics.Bitmap scaleBitmapIfNeeded(android.graphics.Bitmap bitmap, int maxSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= maxSize && height <= maxSize) return bitmap;
        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        return android.graphics.Bitmap.createScaledBitmap(bitmap,
                Math.round(width * scale), Math.round(height * scale), true);
    }

    private void setupProfileImagePicker() {
        profileImageSelectionLayout.setOnClickListener(v -> openProfileImagePicker());
        businessProfileImageView.setOnClickListener(v -> openProfileImagePicker());
    }

    private void openProfileImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        profileImagePickerLauncher.launch(intent);
    }

    private void setupProfileImagePickerLauncher() {
        profileImagePickerLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        if (data.getData() != null) {
                            selectedProfileImageUri = data.getData();
                            try {
                                android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(
                                        getActivity().getContentResolver(),
                                        selectedProfileImageUri
                                );
                                businessProfileImageView.setImageBitmap(bitmap);
                                businessProfileImageView.setVisibility(View.VISIBLE);
                                profileImageSelectionLayout.setVisibility(View.GONE);
                            } catch (Exception e) {
                                Toast.makeText(getContext(), getString(R.string.failed_to_load_image), Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                }
        );
    }

    private void clearFields() {
        editTextBusinessName.setText("");
        editTextBusinessDescription.setText("");
        editTextBusinessAddress.setText("");
        editTextBusinessPhone.setText("");
        editTextBusinessEmail.setText("");
        categoryPickerButton.setText(getString(R.string.select_category));
        selectedCategory = "";
        selectedCategoryIndex = 0;
        selectedProfileImageUri = null;
        businessProfileImageView.setVisibility(View.GONE);
        profileImageSelectionLayout.setVisibility(View.VISIBLE);
    }
}