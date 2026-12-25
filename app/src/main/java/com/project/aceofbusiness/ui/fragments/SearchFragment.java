package com.project.aceofbusiness.ui.fragments;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.BusinessAdapter;
import com.project.aceofbusiness.managers.GeocodingManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SearchFragment extends Fragment {
    private EditText searchEditText;
    private ListView searchResultsListView;
    private ProgressBar progressBar;
    private TextView emptyStateTextView;
    private MaterialButton nearbyToggleBtn;
    private SeekBar distanceSeekBar;
    private TextView distanceLabel;

    private BusinessAdapter businessAdapter;
    private List<Business> allBusinesses;
    private List<Business> filteredBusinesses;
    private BusinessesFragment.OnBussinessSelectedListener businessSelectedListener;

    private boolean nearbyEnabled = false;
    private double userLat = 0, userLng = 0;
    private int selectedDistance = 5;

    private FusedLocationProviderClient fusedLocationClient;
    private ActivityResultLauncher<String> locationPermissionLauncher;

    public SearchFragment() {
    }

    public static SearchFragment newInstance() {
        return new SearchFragment();
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        try {
            businessSelectedListener = (BusinessesFragment.OnBussinessSelectedListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " Must implement OnBussinessSelectedListener");
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        allBusinesses = new ArrayList<>();
        filteredBusinesses = new ArrayList<>();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> { if (granted) getUserLocation(null); }
        );
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_search, container, false);
        initializeViews(view);
        setupSearchListener();
        setupListView();
        setupNearbyControls();
        loadAllBusinesses();
        return view;
    }

    private void initializeViews(View view) {
        searchEditText = view.findViewById(R.id.searchEditText);
        searchResultsListView = view.findViewById(R.id.searchResultsListView);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        nearbyToggleBtn = view.findViewById(R.id.nearbyToggleBtn);
        distanceSeekBar = view.findViewById(R.id.distanceSeekBar);
        distanceLabel = view.findViewById(R.id.distanceLabel);
        businessAdapter = new BusinessAdapter(getContext(), filteredBusinesses);
        searchResultsListView.setAdapter(businessAdapter);

    }

    private void setupNearbyControls() {
        distanceSeekBar.setMax(9);
        distanceSeekBar.setProgress(4);
        distanceLabel.setText(getString(R.string.distance_km, 5));

        nearbyToggleBtn.setOnClickListener(v -> {
            android.util.Log.d("Nearby", "Button clicked, nearbyEnabled: " + nearbyEnabled + " userLat: " + userLat);
            if (!nearbyEnabled) {
                if (ContextCompat.checkSelfPermission(requireContext(),
                        Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
                    return;
                }
                if (userLat == 0 && userLng == 0) {
                    nearbyToggleBtn.setText(getString(R.string.locating_with_pin));
                    nearbyToggleBtn.setEnabled(false);
                    getUserLocation(() -> {
                        nearbyEnabled = true;
                        runOnUI(() -> {
                            nearbyToggleBtn.setText(getString(R.string.nearby_with_pin));
                            nearbyToggleBtn.setEnabled(true);
                            distanceSeekBar.setVisibility(View.VISIBLE);
                            distanceLabel.setVisibility(View.VISIBLE);
                            nearbyToggleBtn.setBackgroundTintList(
                                    android.content.res.ColorStateList.valueOf(0xFF555555));
                            applyFilters();
                        });
                    });
                    return;
                }
            }
            nearbyEnabled = !nearbyEnabled;
            distanceSeekBar.setVisibility(nearbyEnabled ? View.VISIBLE : View.GONE);
            distanceLabel.setVisibility(nearbyEnabled ? View.VISIBLE : View.GONE);
            nearbyToggleBtn.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            nearbyEnabled ? 0xFF555555 : 0xFF333333));
            applyFilters();
        });

        distanceSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                selectedDistance = progress + 1;
                distanceLabel.setText(getString(R.string.distance_km, selectedDistance));
                if (nearbyEnabled) applyFilters();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getUserLocation(null);
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void getUserLocation(Runnable onSuccess) {
        android.util.Log.d("Nearby", "getUserLocation called");
        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            android.util.Log.d("Nearby", "No permission");
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            android.util.Log.d("Nearby", "getLastLocation result: " + location);
            if (location != null) {
                userLat = location.getLatitude();
                userLng = location.getLongitude();
                android.util.Log.d("Nearby", "Got location: " + userLat + ", " + userLng);
                if (onSuccess != null) onSuccess.run();
            } else {
                android.util.Log.d("Nearby", "Location null, requesting updates...");
                com.google.android.gms.location.LocationRequest locationRequest =
                        com.google.android.gms.location.LocationRequest.create()
                                .setPriority(com.google.android.gms.location.LocationRequest.PRIORITY_HIGH_ACCURACY)
                                .setNumUpdates(1)
                                .setInterval(0);

                fusedLocationClient.requestLocationUpdates(
                        locationRequest,
                        new com.google.android.gms.location.LocationCallback() {
                            @Override
                            public void onLocationResult(com.google.android.gms.location.LocationResult result) {
                                fusedLocationClient.removeLocationUpdates(this);
                                android.util.Log.d("Nearby", "LocationCallback result: " + result);
                                if (result != null && result.getLastLocation() != null) {
                                    userLat = result.getLastLocation().getLatitude();
                                    userLng = result.getLastLocation().getLongitude();
                                    android.util.Log.d("Nearby", "Got location from updates: " + userLat + ", " + userLng);
                                    if (onSuccess != null) onSuccess.run();
                                } else {
                                    runOnUI(() -> android.widget.Toast.makeText(getContext(),
                                            getString(R.string.could_not_get_location),
                                            android.widget.Toast.LENGTH_LONG).show());
                                }
                            }
                        },
                        android.os.Looper.getMainLooper()
                );
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                    if (userLat == 0 && userLng == 0) {
                        runOnUI(() -> android.widget.Toast.makeText(getContext(),
                                getString(R.string.could_not_get_location),
                                android.widget.Toast.LENGTH_LONG).show());
                    }
                }, 10000);
            }
        });
    }
    private void setupSearchListener() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }
        });
    }

    private void setupListView() {
        searchResultsListView.setOnItemClickListener((parent, view, position, id) -> {
            Business selectedBusiness = filteredBusinesses.get(position);
            if (businessSelectedListener != null) {
                businessSelectedListener.onBusinessSelected(selectedBusiness);
            }
        });
    }

    private void loadAllBusinesses() {
        showLoading(true);

        SupabaseManager.getInstance().select(
                "businesses",
                "order=followers.desc&limit=50",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            showLoading(false);
                            allBusinesses.clear();
                            filteredBusinesses.clear();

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
                                    business.setFollowers(obj.optInt("followers", 0));
                                    business.setRating(obj.optInt("rating_sum", 0));
                                    business.setRatingCount(obj.optInt("rating_count", 0));
                                    business.setProfileImageUrl(obj.optString("profile_image_url"));
                                    business.setLatitude(obj.optDouble("latitude", 0));
                                    business.setLongitude(obj.optDouble("longitude", 0));
                                    allBusinesses.add(business);
                                    filteredBusinesses.add(business);
                                } catch (Exception e) {
                                    android.util.Log.e("SearchFragment", "Parse error: " + e.getMessage());
                                }
                            }

                            businessAdapter.updateList(filteredBusinesses);
                            if (filteredBusinesses.isEmpty()) showEmptyState(getString(R.string.no_businesses_available_yet));
                            else hideEmptyState();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            showLoading(false);
                            showEmptyState(getString(R.string.failed_to_load_businesses));
                        });
                    }
                }
        );
    }

    private void applyFilters() {
        String query = searchEditText.getText().toString().toLowerCase().trim();
        filteredBusinesses.clear();

        for (Business b : allBusinesses) {
            boolean textMatch = query.isEmpty() ||
                    (b.getName() != null && b.getName().toLowerCase().contains(query)) ||
                    (b.getCategory() != null && b.getCategory().toLowerCase().contains(query)) ||
                    (b.getAddress() != null && b.getAddress().toLowerCase().contains(query)) ||
                    (b.getDescription() != null && b.getDescription().toLowerCase().contains(query));

            boolean distanceMatch = true;
            if (nearbyEnabled) {
                if (userLat == 0 && userLng == 0) {
                    distanceMatch = false;
                } else if (b.getLatitude() != 0 && b.getLongitude() != 0) {
                    double distance = GeocodingManager.calculateDistance(
                            userLat, userLng, b.getLatitude(), b.getLongitude());
                    distanceMatch = distance <= selectedDistance;
                } else {
                    distanceMatch = false;
                }
            }
            android.util.Log.d("Nearby", "User: " + userLat + ", " + userLng);
            android.util.Log.d("Nearby", "Business: " + b.getName() + " lat:" + b.getLatitude() + " lng:" + b.getLongitude());
            android.util.Log.d("Nearby", "Distance: " + GeocodingManager.calculateDistance(userLat, userLng, b.getLatitude(), b.getLongitude()) + " km, limit: " + selectedDistance);

            if (textMatch && distanceMatch) filteredBusinesses.add(b);
        }

        businessAdapter.updateList(filteredBusinesses);

        if (filteredBusinesses.isEmpty()) {
            showEmptyState(nearbyEnabled ?
                    getString(R.string.no_businesses_found_within_km, selectedDistance) :
                    getString(R.string.no_businesses_found));
        } else {
            hideEmptyState();
        }

    }

    private void showLoading(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            searchResultsListView.setVisibility(View.GONE);
            emptyStateTextView.setVisibility(View.GONE);
        } else {
            progressBar.setVisibility(View.GONE);
        }
    }

    private void showEmptyState(String message) {
        emptyStateTextView.setText(message);
        emptyStateTextView.setVisibility(View.VISIBLE);
        searchResultsListView.setVisibility(View.GONE);
    }

    private void hideEmptyState() {
        emptyStateTextView.setVisibility(View.GONE);
        searchResultsListView.setVisibility(View.VISIBLE);
    }

    private void runOnUI(Runnable action) {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }
}