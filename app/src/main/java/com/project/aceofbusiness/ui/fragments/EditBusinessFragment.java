package com.project.aceofbusiness.ui.fragments;

import android.app.Dialog;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.CategoryPickerAdapter;
import com.project.aceofbusiness.managers.GeocodingManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.utils.BusinessMapper;
import com.project.aceofbusiness.utils.ImageUtils;
import com.project.aceofbusiness.utils.UiUtils;
import com.project.aceofbusiness.utils.AppCache;
import com.project.aceofbusiness.utils.CategoryUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EditBusinessFragment extends BaseFragment {
    private static final String ARG_BUSINESS_ID = "business_id";

    private Spinner businessSpinner;
    private MaterialButton categoryPickerButton;
    private EditText editTextBusinessName, editTextBusinessDescription,
            editTextBusinessAddress, editTextBusinessPhone, editTextBusinessEmail;
    private Button updateBusinessButton, deleteBusinessButton;
    private MaterialSwitch acceptAppointmentsSwitch;

    private UserManager userManager;
    private List<Business> userBusinesses;
    private List<String> categoriesList;
    private String selectedCategory = "";
    private int selectedCategoryIndex = -1;
    private Business selectedBusiness;
    private String selectedBusinessId;
    private ImageView businessProfileImageView;
    private LinearLayout profileImageSelectionLayout;
    private Uri newProfileImageUri;
    private boolean profileImageChanged = false;
    private ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> profileImagePickerLauncher;

    public EditBusinessFragment() {
    }

    public static EditBusinessFragment newInstance(String businessId) {
        EditBusinessFragment fragment = new EditBusinessFragment();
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
        acceptAppointmentsSwitch = view.findViewById(R.id.acceptAppointmentsSwitch);
        if (getPresetId() != null) businessSpinner.setVisibility(View.GONE);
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
            categoryPickerButton.setText(CategoryUtils.display(category));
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
                        runOnUI(() -> {
                            userBusinesses.clear();
                            userBusinesses.addAll(BusinessMapper.fromJson(requireContext(), results));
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

    private String getPresetId() {
        return getArguments() != null ? getArguments().getString(ARG_BUSINESS_ID) : null;
    }

    private void updateBusinessSpinner() {
        String presetId = getPresetId();
        if (presetId != null) {
            for (Business business : userBusinesses) {
                if (!presetId.equals(business.getId())) continue;
                Uri pickedImage = newProfileImageUri;
                selectedBusiness = business;
                populateBusinessData(business);
                if (pickedImage != null) {
                    newProfileImageUri = pickedImage;
                    profileImageChanged = true;
                    showSelectedProfileImage();
                }
                return;
            }
            Toast.makeText(getContext(), getString(R.string.failed_to_load_businesses), Toast.LENGTH_SHORT).show();
            return;
        }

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

        clearFields();
        editTextBusinessName.setText(business.getName());
        editTextBusinessDescription.setText(business.getDescription());
        editTextBusinessAddress.setText(business.getAddress());
        editTextBusinessPhone.setText(business.getPhone());
        editTextBusinessEmail.setText(business.getEmail());

        acceptAppointmentsSwitch.setChecked(business.acceptsAppointments());

        selectedBusinessId = business.getId();

        if (business.getCategory() != null && !business.getCategory().isEmpty()) {
            selectedCategory = business.getCategory();
            selectedCategoryIndex = business.getCategoryIndex();
            categoryPickerButton.setText(CategoryUtils.display(business.getCategory()));
        }

        if (business.getProfileImageUrl() != null && !business.getProfileImageUrl().isEmpty()) {
            UiUtils.loadImage(businessProfileImageView, business.getProfileImageUrl());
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

        if (!UiUtils.isValidEmail(email)) {
            Toast.makeText(getContext(), getString(R.string.please_enter_valid_email), Toast.LENGTH_SHORT).show();
            return;
        }

        updateBusinessButton.setEnabled(false);
        updateBusinessButton.setText(getString(R.string.updating));

        Business business = selectedBusiness;
        JSONObject data = new JSONObject();
        try {
            data.put("name", name);
            data.put("description", description);
            data.put("address", address);
            data.put("phone", phone);
            data.put("email", email);
            data.put("accepts_appointments", acceptAppointmentsSwitch.isChecked());
            data.put("category", selectedCategory);
            if (selectedCategoryIndex >= 0) data.put("category_index", selectedCategoryIndex);
        } catch (Exception e) {
            showUpdateError(getString(R.string.error_with_message, e.getMessage()));
            return;
        }

        if (profileImageChanged && newProfileImageUri != null) {
            uploadProfileImage(business, data);
        } else {
            resolveLocation(business, data);
        }
    }

    private void showUpdateError(String message) {
        updateBusinessButton.setEnabled(true);
        updateBusinessButton.setText(getString(R.string.update_business));
        Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();
    }

    private void uploadProfileImage(Business business, JSONObject data) {
        updateBusinessButton.setText(getString(R.string.uploading_image));
        ImageUtils.prepare(requireContext(), newProfileImageUri, ImageUtils.PROFILE_SIZE, new ImageUtils.ImageCallback() {
            @Override
            public void onReady(android.graphics.Bitmap image, android.graphics.Bitmap thumbnail) {
                String fileName = ImageUtils.newFileName("business_profile") + ".jpg";
                SupabaseManager.getInstance().uploadImage(image, fileName, new SupabaseManager.UploadCallback() {
                    @Override
                    public void onSuccess(String publicUrl) {
                        try {
                            data.put("profile_image_url", publicUrl);
                        } catch (Exception e) {
                            runOnUI(() -> showUpdateError(getString(R.string.failed_to_process_image)));
                            return;
                        }
                        resolveLocation(business, data);
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showUpdateError(getString(R.string.image_upload_failed, error)));
                    }
                });
            }

            @Override
            public void onError() {
                runOnUI(() -> showUpdateError(getString(R.string.failed_to_process_image)));
            }
        });
    }

    private void resolveLocation(Business business, JSONObject data) {
        String address = data.optString("address");
        boolean addressChanged = !address.equals(business.getAddress());
        boolean missingLocation = business.getLatitude() == 0 && business.getLongitude() == 0;
        if (!addressChanged && !missingLocation) {
            saveBusiness(business, data);
            return;
        }

        GeocodingManager.geocodeAddress(address, new GeocodingManager.GeocodingCallback() {
            @Override
            public void onSuccess(double latitude, double longitude) {
                saveWithLocation(business, data, latitude, longitude);
            }

            @Override
            public void onError(String error) {
                saveWithLocation(business, data, 0, 0);
            }
        });
    }

    private void saveWithLocation(Business business, JSONObject data, double latitude, double longitude) {
        try {
            data.put("latitude", latitude);
            data.put("longitude", longitude);
        } catch (Exception e) {
            runOnUI(() -> showUpdateError(getString(R.string.error_with_message, e.getMessage())));
            return;
        }
        saveBusiness(business, data);
    }

    private void saveBusiness(Business business, JSONObject data) {
        saveBusiness(business, data, R.string.business_updated_successfully);
    }

    private void saveBusiness(Business business, JSONObject data, int successMessage) {
        SupabaseManager.getInstance().update("businesses", "id=eq." + business.getId(), data,
                new SupabaseManager.DbCallback() {
                    @Override
                    public void onSuccess(JSONObject result) {
                        if (data.has("profile_image_url")) deleteOldProfileImage(business.getProfileImageUrl());
                        runOnUI(() -> {
                            updateBusinessButton.setEnabled(true);
                            updateBusinessButton.setText(getString(R.string.update_business));
                            Toast.makeText(getContext(), getString(successMessage), Toast.LENGTH_LONG).show();
                            closeScreen();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        if (data.has("accepts_appointments") && error != null && error.contains("accepts_appointments")) {
                            boolean accepted = data.optBoolean("accepts_appointments");
                            data.remove("accepts_appointments");
                            saveBusiness(business, data, accepted ? successMessage : R.string.appointments_setting_not_saved);
                            return;
                        }
                        runOnUI(() -> showUpdateError(getString(R.string.failed_to_update_business, error)));
                    }
                }
        );
    }

    private void deleteOldProfileImage(String url) {
        String fileName = ImageUtils.fileNameFromUrl(url);
        if (fileName == null) return;
        SupabaseManager.getInstance().deleteImage(fileName, new SupabaseManager.SimpleCallback() {
            @Override public void onSuccess() {}
            @Override public void onError(String error) {}
        });
    }

    private void confirmDeleteBusiness() {
        if (selectedBusiness == null) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_business_to_delete), Toast.LENGTH_SHORT).show();
            return;
        }

        new com.google.android.material.dialog.MaterialAlertDialogBuilder(getContext())
                .setTitle(getString(R.string.delete_business))
                .setMessage(getString(R.string.confirm_delete_business, selectedBusiness.getName()))
                .setPositiveButton(getString(R.string.delete), (dialog, which) -> deleteBusiness())
                .setNegativeButton(getString(R.string.cancel), null)
                .show();
    }

    private void deleteBusiness() {
        Business business = selectedBusiness;
        if (business == null) return;
        deleteBusinessButton.setEnabled(false);
        deleteBusinessButton.setText(getString(R.string.deleting));

        SupabaseManager.getInstance().deleteReturning("businesses", "id=eq." + business.getId(),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray deleted) {
                        if (deleted.length() == 0) {
                            runOnUI(() -> showDeleteError());
                            return;
                        }
                        deleteOldProfileImage(business.getProfileImageUrl());
                        AppCache.removeBusiness(business.getId());
                        runOnUI(() -> {
                            Toast.makeText(getContext(), getString(R.string.business_deleted_successfully), Toast.LENGTH_SHORT).show();
                            if (!getParentFragmentManager().isStateSaved()) {
                                getParentFragmentManager().popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
                            }
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> showDeleteError());
                    }
                });
    }

    private void showDeleteError() {
        deleteBusinessButton.setEnabled(true);
        deleteBusinessButton.setText(getString(R.string.delete_business));
        Toast.makeText(getContext(), getString(R.string.failed_to_delete_business), Toast.LENGTH_LONG).show();
    }

    private void setupProfileImagePickerLauncher() {
        profileImagePickerLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri == null) return;
                    newProfileImageUri = uri;
                    profileImageChanged = true;
                    if (getView() != null) showSelectedProfileImage();
                }
        );
    }

    private void showSelectedProfileImage() {
        com.bumptech.glide.Glide.with(this).load(newProfileImageUri).centerCrop().into(businessProfileImageView);
        businessProfileImageView.setVisibility(View.VISIBLE);
        profileImageSelectionLayout.setVisibility(View.GONE);
    }

    private void setupProfileImagePicker() {
        profileImageSelectionLayout.setOnClickListener(v -> openProfileImagePicker());
        businessProfileImageView.setOnClickListener(v -> openProfileImagePicker());
    }

    private void openProfileImagePicker() {
        profileImagePickerLauncher.launch(new androidx.activity.result.PickVisualMediaRequest.Builder()
                .setMediaType(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void clearFields() {
        editTextBusinessName.setText("");
        editTextBusinessDescription.setText("");
        editTextBusinessAddress.setText("");
        editTextBusinessPhone.setText("");
        editTextBusinessEmail.setText("");
        categoryPickerButton.setText(getString(R.string.select_category));
        selectedCategory = "";
        selectedCategoryIndex = -1;
        selectedBusinessId = null;
        newProfileImageUri = null;
        profileImageChanged = false;
        businessProfileImageView.setVisibility(View.GONE);
        profileImageSelectionLayout.setVisibility(View.VISIBLE);
    }
}
