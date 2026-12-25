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
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
import com.project.aceofbusiness.utils.ImageUtils;
import com.project.aceofbusiness.utils.UiUtils;
import com.project.aceofbusiness.utils.CategoryUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CreateBusinessFragment extends BaseFragment {
    private EditText editTextBusinessName, editTextBusinessDescription,
            editTextBusinessAddress, editTextBusinessPhone, editTextBusinessEmail;
    private MaterialButton categoryPickerButton;
    private Button addBusinessButton;
    private MaterialSwitch acceptAppointmentsSwitch;
    private UserManager userManager;
    private List<String> categoriesList;
    private String selectedCategory = "";
    private int selectedCategoryIndex = 0;
    private ImageView businessProfileImageView;
    private LinearLayout profileImageSelectionLayout;
    private Uri selectedProfileImageUri;
    private ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> profileImagePickerLauncher;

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
        acceptAppointmentsSwitch = view.findViewById(R.id.acceptAppointmentsSwitch);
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

        if (!UiUtils.isValidEmail(email)) {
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

        ImageUtils.prepare(requireContext(), selectedProfileImageUri, ImageUtils.PROFILE_SIZE, new ImageUtils.ImageCallback() {
            @Override
            public void onReady(android.graphics.Bitmap image, android.graphics.Bitmap thumbnail) {
                String fileName = ImageUtils.newFileName("business_profile") + ".jpg";
                SupabaseManager.getInstance().uploadImage(image, fileName, new SupabaseManager.UploadCallback() {
                    @Override
                    public void onSuccess(String publicUrl) {
                        saveBusinessToSupabase(name, description, address, phone, email, publicUrl);
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            resetAddButton();
                            Toast.makeText(getContext(), getString(R.string.image_upload_failed, error), Toast.LENGTH_LONG).show();
                        });
                    }
                });
            }

            @Override
            public void onError() {
                runOnUI(() -> {
                    resetAddButton();
                    Toast.makeText(getContext(), getString(R.string.failed_to_process_image), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void resetAddButton() {
        addBusinessButton.setEnabled(true);
        addBusinessButton.setText(getString(R.string.add_business));
    }

    private void saveBusinessToSupabase(String name, String description, String address, String phone, String email, String profileImageUrl) {
        runOnUI(() -> {
            addBusinessButton.setEnabled(false);
            addBusinessButton.setText(getString(R.string.saving));
        });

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
            data.put("accepts_appointments", acceptAppointmentsSwitch.isChecked());
            data.put("latitude", latitude);
            data.put("longitude", longitude);
            if (profileImageUrl != null) {
                data.put("profile_image_url", profileImageUrl);
            }

            sendBusiness(data, R.string.business_added_successfully);
        } catch (Exception e) {
            runOnUI(() -> {
                addBusinessButton.setEnabled(true);
                addBusinessButton.setText(getString(R.string.add_business));
                Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void sendBusiness(JSONObject data, int successMessage) {
        SupabaseManager.getInstance().insert("businesses", data, new SupabaseManager.DbCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                runOnUI(() -> {
                    addBusinessButton.setEnabled(true);
                    addBusinessButton.setText(getString(R.string.add_business));
                    Toast.makeText(getContext(), getString(successMessage), Toast.LENGTH_LONG).show();
                    clearFields();
                    closeScreen();
                });
            }

            @Override
            public void onError(String error) {
                if (data.has("accepts_appointments") && error != null && error.contains("accepts_appointments")) {
                    boolean accepted = data.optBoolean("accepts_appointments");
                    data.remove("accepts_appointments");
                    sendBusiness(data, accepted ? successMessage : R.string.appointments_setting_not_saved);
                    return;
                }
                runOnUI(() -> {
                    addBusinessButton.setEnabled(true);
                    addBusinessButton.setText(getString(R.string.add_business));
                    Toast.makeText(getContext(), getString(R.string.failed_to_add_business, error), Toast.LENGTH_SHORT).show();
                });
            }
        });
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

    private void setupProfileImagePickerLauncher() {
        profileImagePickerLauncher = registerForActivityResult(
                new androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri == null) return;
                    selectedProfileImageUri = uri;
                    if (getView() != null) showSelectedProfileImage();
                }
        );
    }

    private void showSelectedProfileImage() {
        com.bumptech.glide.Glide.with(this).load(selectedProfileImageUri).centerCrop().into(businessProfileImageView);
        businessProfileImageView.setVisibility(View.VISIBLE);
        profileImageSelectionLayout.setVisibility(View.GONE);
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
