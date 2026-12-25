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
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.CategoryPickerAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.ui.activities.MainActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EditBusinessFragment extends Fragment {
    private Spinner businessSpinner;
    private MaterialButton categoryPickerButton;
    private EditText editTextBusinessName, editTextBusinessDescription,
            editTextBusinessAddress, editTextBusinessPhone, editTextBusinessEmail;
    private Button updateBusinessButton, deleteBusinessButton;

    private UserManager userManager;
    private List<Business> userBusinesses;
    private List<String> categoriesList;
    private String selectedCategory = "";
    private Business selectedBusiness;
    private String selectedBusinessId;
    private ImageView businessProfileImageView;
    private LinearLayout profileImageSelectionLayout;
    private Uri newProfileImageUri;
    private boolean profileImageChanged = false;
    private ActivityResultLauncher<Intent> profileImagePickerLauncher;

    public EditBusinessFragment() {
    }

    public static EditBusinessFragment newInstance() {
        return new EditBusinessFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
        userBusinesses = new ArrayList<>();
        setupProfileImagePickerLauncher();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_edit_business, container, false);
        initializeViews(view);
        setupCategoryPicker();
        setupBusinessSpinner();
        setupButtons();
        loadUserBusinesses();
        return view;
    }

    private void initializeViews(View view) {
        businessSpinner = view.findViewById(R.id.businessSpinner);
        categoryPickerButton = view.findViewById(R.id.categoryPickerButton);
        editTextBusinessName = view.findViewById(R.id.editTextBusinessName);
        editTextBusinessDescription = view.findViewById(R.id.editTextBusinessDescription);
        editTextBusinessAddress = view.findViewById(R.id.editTextBusinessAddress);
        editTextBusinessPhone = view.findViewById(R.id.editTextBusinessPhone);
        editTextBusinessEmail = view.findViewById(R.id.editTextBusinessEmail);
        updateBusinessButton = view.findViewById(R.id.updateBusinessButton);
        deleteBusinessButton = view.findViewById(R.id.deleteBusinessButton);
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

    private void setupBusinessSpinner() {
        businessSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0 && userBusinesses.size() > position - 1) {
                    selectedBusiness = userBusinesses.get(position - 1);
                    populateBusinessData(selectedBusiness);
                } else {
                    clearFields();
                    selectedBusiness = null;
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedBusiness = null;
            }
        });
    }

    private void setupButtons() {
        updateBusinessButton.setOnClickListener(v -> updateBusiness());
        deleteBusinessButton.setOnClickListener(v -> confirmDeleteBusiness());
        setupProfileImagePicker();
    }

    private void loadUserBusinesses() {
        String currentUserId = userManager.getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(getContext(), getString(R.string.user_not_authenticated), Toast.LENGTH_SHORT).show();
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
                                    business.setDescription(obj.optString("description"));
                                    business.setAddress(obj.optString("address"));
                                    business.setPhone(obj.optString("phone"));
                                    business.setEmail(obj.optString("email"));
                                    business.setCategory(obj.optString("category"));
                                    business.setProfileImageUrl(obj.optString("profile_image_url"));
                                    userBusinesses.add(business);
                                } catch (Exception e) {
                                    android.util.Log.e("EditBusiness", "Parse error: " + e.getMessage());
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
        businessNames.add(getString(R.string.select_a_business_to_edit));
        for (Business business : userBusinesses) {
            businessNames.add(business.getName());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, businessNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        businessSpinner.setAdapter(adapter);
    }

    private void populateBusinessData(Business business) {
        if (business == null) return;

        editTextBusinessName.setText(business.getName());
        editTextBusinessDescription.setText(business.getDescription());
        editTextBusinessAddress.setText(business.getAddress());
        editTextBusinessPhone.setText(business.getPhone());
        editTextBusinessEmail.setText(business.getEmail());

        selectedBusinessId = business.getId();

        if (business.getCategory() != null && !business.getCategory().isEmpty()) {
            selectedCategory = business.getCategory();
            categoryPickerButton.setText(business.getCategory());
        }

        if (business.getProfileImageUrl() != null && !business.getProfileImageUrl().isEmpty()) {
            loadProfileImage(businessProfileImageView, business.getProfileImageUrl());
            businessProfileImageView.setVisibility(View.VISIBLE);
            profileImageSelectionLayout.setVisibility(View.GONE);
        } else {
            businessProfileImageView.setVisibility(View.GONE);
            profileImageSelectionLayout.setVisibility(View.VISIBLE);
        }
    }

    private void updateBusiness() {
        if (selectedBusiness == null) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_business_to_edit), Toast.LENGTH_SHORT).show();
            return;
        }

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

        updateBusinessButton.setEnabled(false);
        updateBusinessButton.setText(getString(R.string.updating));

        if (profileImageChanged && newProfileImageUri != null) {
            uploadProfileImageAndUpdate(name, description, address, phone, email);
        } else {
            updateBusinessInSupabase(name, description, address, phone, email, null);
        }
    }

    private void uploadProfileImageAndUpdate(String name, String description, String address, String phone, String email) {
        updateBusinessButton.setText(getString(R.string.uploading_image));

        try {
            android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(
                    getActivity().getContentResolver(), newProfileImageUri);
            bitmap = scaleBitmapIfNeeded(bitmap, 1024);

            if (selectedBusiness.getProfileImageUrl() != null && !selectedBusiness.getProfileImageUrl().isEmpty()) {
                String oldFileName = selectedBusiness.getProfileImageUrl()
                        .substring(selectedBusiness.getProfileImageUrl().lastIndexOf("/") + 1);
                SupabaseManager.getInstance().deleteImage(oldFileName, new SupabaseManager.SimpleCallback() {
                    @Override public void onSuccess() {}
                    @Override public void onError(String error) {
                        android.util.Log.e("EditBusiness", "Failed to delete old image: " + error);
                    }
                });
            }

            String fileName = "business_profile_" + System.currentTimeMillis() + ".jpg";

            SupabaseManager.getInstance().uploadImage(bitmap, fileName, new SupabaseManager.UploadCallback() {
                @Override
                public void onSuccess(String publicUrl) {
                    getActivity().runOnUiThread(() ->
                            updateBusinessInSupabase(name, description, address, phone, email, publicUrl));
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
                        updateBusinessButton.setEnabled(true);
                        updateBusinessButton.setText(getString(R.string.update_business));
                        Toast.makeText(getContext(), getString(R.string.image_upload_failed, error), Toast.LENGTH_LONG).show();
                    });
                }
            });
        } catch (Exception e) {
            updateBusinessButton.setEnabled(true);
            updateBusinessButton.setText(getString(R.string.update_business));
            Toast.makeText(getContext(), getString(R.string.failed_to_process_image), Toast.LENGTH_SHORT).show();
        }
    }

    private void updateBusinessInSupabase(String name, String description, String address, String phone, String email, String profileImageUrl) {
        try {
            JSONObject data = new JSONObject();
            data.put("name", name);
            data.put("description", description);
            data.put("address", address);
            data.put("phone", phone);
            data.put("email", email);
            data.put("category", selectedCategory);
            if (profileImageUrl != null) {
                data.put("profile_image_url", profileImageUrl);
            }

            SupabaseManager.getInstance().update(
                    "businesses",
                    "id=eq." + selectedBusinessId,
                    data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            getActivity().runOnUiThread(() -> {
                                updateBusinessButton.setEnabled(true);
                                updateBusinessButton.setText(getString(R.string.update_business));
                                Toast.makeText(getContext(), getString(R.string.business_updated_successfully), Toast.LENGTH_SHORT).show();
                                selectedBusiness.setName(name);
                                selectedBusiness.setDescription(description);
                                selectedBusiness.setAddress(address);
                                selectedBusiness.setPhone(phone);
                                selectedBusiness.setEmail(email);
                                selectedBusiness.setCategory(selectedCategory);
                                if (profileImageUrl != null) {
                                    selectedBusiness.setProfileImageUrl(profileImageUrl);
                                }
                                updateBusinessSpinner();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            getActivity().runOnUiThread(() -> {
                                updateBusinessButton.setEnabled(true);
                                updateBusinessButton.setText(getString(R.string.update_business));
                                Toast.makeText(getContext(), getString(R.string.failed_to_update_business, error), Toast.LENGTH_SHORT).show();
                            });
                        }
                    }
            );
        } catch (Exception e) {
            updateBusinessButton.setEnabled(true);
            updateBusinessButton.setText(getString(R.string.update_business));
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDeleteBusiness() {
        if (selectedBusiness == null) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_business_to_delete), Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.delete_business))
                .setMessage(getString(R.string.confirm_delete_business, selectedBusiness.getName()))
                .setPositiveButton(getString(R.string.delete), (dialog, which) -> deleteBusiness())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void deleteBusiness() {
        deleteBusinessButton.setEnabled(false);
        deleteBusinessButton.setText(getString(R.string.deleting));

        SupabaseManager.getInstance().delete(
                "businesses",
                "id=eq." + selectedBusinessId,
                new SupabaseManager.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        getActivity().runOnUiThread(() -> {
                            deleteBusinessButton.setEnabled(true);
                            deleteBusinessButton.setText(getString(R.string.delete_business));
                            Toast.makeText(getContext(), getString(R.string.business_deleted_successfully), Toast.LENGTH_SHORT).show();
                            userBusinesses.remove(selectedBusiness);
                            updateBusinessSpinner();
                            clearFields();
                            selectedBusiness = null;
                        });
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() -> {
                            deleteBusinessButton.setEnabled(true);
                            deleteBusinessButton.setText(getString(R.string.delete_business));
                            Toast.makeText(getContext(), getString(R.string.failed_to_delete_business), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void loadProfileImage(ImageView imageView, String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty() || !imageUrl.startsWith("http")) return;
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

    private android.graphics.Bitmap scaleBitmapIfNeeded(android.graphics.Bitmap bitmap, int maxSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width <= maxSize && height <= maxSize) return bitmap;
        float scale = Math.min((float) maxSize / width, (float) maxSize / height);
        return android.graphics.Bitmap.createScaledBitmap(bitmap,
                Math.round(width * scale), Math.round(height * scale), true);
    }

    private void setupProfileImagePickerLauncher() {
        profileImagePickerLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
                        Intent data = result.getData();
                        if (data.getData() != null) {
                            newProfileImageUri = data.getData();
                            profileImageChanged = true;
                            try {
                                android.graphics.Bitmap bitmap = android.provider.MediaStore.Images.Media.getBitmap(
                                        getActivity().getContentResolver(), newProfileImageUri);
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

    private void setupProfileImagePicker() {
        profileImageSelectionLayout.setOnClickListener(v -> openProfileImagePicker());
        businessProfileImageView.setOnClickListener(v -> openProfileImagePicker());
    }

    private void openProfileImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        profileImagePickerLauncher.launch(intent);
    }

    private void clearFields() {
        editTextBusinessName.setText("");
        editTextBusinessDescription.setText("");
        editTextBusinessAddress.setText("");
        editTextBusinessPhone.setText("");
        editTextBusinessEmail.setText("");
        categoryPickerButton.setText(getString(R.string.select_category));
        selectedCategory = "";
        selectedBusinessId = null;
        newProfileImageUri = null;
        profileImageChanged = false;
        businessProfileImageView.setVisibility(View.GONE);
        profileImageSelectionLayout.setVisibility(View.VISIBLE);
    }
}