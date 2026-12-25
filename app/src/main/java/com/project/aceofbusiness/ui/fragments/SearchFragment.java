package com.project.aceofbusiness.ui.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.button.MaterialButton;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.BusinessAdapter;
import com.project.aceofbusiness.managers.GeocodingManager;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.utils.BusinessMapper;
import com.project.aceofbusiness.utils.CategoryUtils;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class SearchFragment extends BaseFragment {
    private static final int RESULTS_LIMIT = 100;
    private static final long SEARCH_DELAY_MS = 350;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private String currentQuery = "";
    private int searchRequest = 0;

    private EditText searchEditText;
    private ListView searchResultsListView;
    private ProgressBar progressBar;
    private TextView emptyStateTextView;
    private MaterialButton nearbyToggleBtn;
    private SeekBar distanceSeekBar;
    private TextView distanceLabel;

    private BusinessAdapter businessAdapter;
    private List<Business> businesses;
    private BusinessesFragment.OnBussinessSelectedListener businessSelectedListener;

    private boolean nearbyEnabled = false;
    private double userLat = 0, userLng = 0;
    private int selectedDistance = 5;

    private FusedLocationProviderClient fusedLocationClient;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;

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
        businesses = new ArrayList<>();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                granted -> {
                    if (granted.containsValue(true)) runOnUI(() -> locateUser());
                    else if (getContext() != null) showLocationError();
                }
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
        loadBusinesses();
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
        businessAdapter = new BusinessAdapter(getContext(), businesses);
        searchResultsListView.setAdapter(businessAdapter);
    }

    private void setupNearbyControls() {
        distanceSeekBar.setMax(9);
        distanceSeekBar.setProgress(selectedDistance - 1);
        distanceLabel.setText(getString(R.string.distance_km, selectedDistance));

        updateNearbyControls();
        nearbyToggleBtn.setOnClickListener(v -> {
            if (nearbyEnabled) {
                nearbyEnabled = false;
                updateNearbyControls();
                loadBusinesses();
            } else if (hasLocationPermission()) {
                locateUser();
            } else {
                locationPermissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION});
            }
        });

        distanceSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                selectedDistance = progress + 1;
                distanceLabel.setText(getString(R.string.distance_km, selectedDistance));
                if (nearbyEnabled) scheduleSearch();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void updateNearbyControls() {
        nearbyToggleBtn.setEnabled(true);
        nearbyToggleBtn.setText(getString(R.string.nearby_with_pin));
        nearbyToggleBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                requireContext().getColor(nearbyEnabled ? R.color.accent_dim : R.color.surface)));
        distanceSeekBar.setVisibility(nearbyEnabled ? View.VISIBLE : View.GONE);
        distanceLabel.setVisibility(nearbyEnabled ? View.VISIBLE : View.GONE);
    }

    @SuppressLint("MissingPermission")
    private void locateUser() {
        nearbyToggleBtn.setText(getString(R.string.locating_with_pin));
        nearbyToggleBtn.setEnabled(false);

        CurrentLocationRequest request = new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
                .setMaxUpdateAgeMillis(5 * 60 * 1000)
                .setDurationMillis(15000)
                .build();

        fusedLocationClient.getCurrentLocation(request, null)
                .addOnSuccessListener(location -> {
                    if (location != null) onLocationFound(location);
                    else useLastLocation();
                })
                .addOnFailureListener(e -> useLastLocation());
    }

    @SuppressLint("MissingPermission")
    private void useLastLocation() {
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) onLocationFound(location);
                    else runOnUI(() -> onLocationMissing());
                })
                .addOnFailureListener(e -> runOnUI(() -> onLocationMissing()));
    }

    private void onLocationFound(Location location) {
        userLat = location.getLatitude();
        userLng = location.getLongitude();
        nearbyEnabled = true;
        runOnUI(() -> {
            updateNearbyControls();
            loadBusinesses();
        });
    }

    private void onLocationMissing() {
        updateNearbyControls();
        showLocationError();
    }

    private void showLocationError() {
        Toast.makeText(getContext(), getString(R.string.could_not_get_location), Toast.LENGTH_LONG).show();
    }

    private void scheduleSearch() {
        searchHandler.removeCallbacksAndMessages(null);
        searchHandler.postDelayed(() -> runOnUI(() -> loadBusinesses()), SEARCH_DELAY_MS);
    }

    @Override
    public void onDestroyView() {
        searchHandler.removeCallbacksAndMessages(null);
        searchRequest++;
        super.onDestroyView();
    }

    private void setupSearchListener() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!s.toString().trim().equals(currentQuery)) scheduleSearch();
            }
        });
    }

    private void setupListView() {
        searchResultsListView.setOnItemClickListener((parent, view, position, id) -> {
            Business selectedBusiness = businesses.get(position);
            if (businessSelectedListener != null) {
                businessSelectedListener.onBusinessSelected(selectedBusiness);
            }
        });
    }

    private String buildQuery(String text) {
        StringBuilder query = new StringBuilder("order=followers.desc&limit=" + RESULTS_LIMIT);

        String term = text.replaceAll("[,()\"\\\\*%:]", " ").trim();
        if (!term.isEmpty()) {
            String pattern = "*" + Uri.encode(term) + "*";
            query.append("&or=(name.ilike.").append(pattern)
                    .append(",description.ilike.").append(pattern)
                    .append(",address.ilike.").append(pattern)
                    .append(",category.ilike.").append(pattern);
            List<Integer> categories = CategoryUtils.indexesMatching(requireContext(), term);
            if (!categories.isEmpty()) {
                query.append(",category_index.in.(");
                for (int i = 0; i < categories.size(); i++) {
                    if (i > 0) query.append(",");
                    query.append(categories.get(i));
                }
                query.append(")");
            }
            query.append(")");
        }

        if (nearbyEnabled) {
            double latDelta = selectedDistance / 110.0;
            double lngDelta = selectedDistance / (110.0 * Math.max(0.1, Math.cos(Math.toRadians(userLat))));
            query.append("&latitude=gte.").append(userLat - latDelta)
                    .append("&latitude=lte.").append(userLat + latDelta)
                    .append("&longitude=gte.").append(userLng - lngDelta)
                    .append("&longitude=lte.").append(userLng + lngDelta);
        }
        return query.toString();
    }

    private void loadBusinesses() {
        currentQuery = searchEditText.getText().toString().trim();
        int request = ++searchRequest;
        if (businesses.isEmpty()) showLoading(true);

        SupabaseManager.getInstance().select("businesses", buildQuery(currentQuery),
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (request != searchRequest) return;
                        runOnUI(() -> {
                            showLoading(false);
                            showBusinesses(BusinessMapper.fromJson(requireContext(), results));
                        });
                    }

                    @Override
                    public void onError(String error) {
                        if (request != searchRequest) return;
                        runOnUI(() -> {
                            showLoading(false);
                            showEmptyState(getString(R.string.failed_to_load_businesses));
                        });
                    }
                }
        );
    }

    private void showBusinesses(List<Business> loaded) {
        businesses.clear();
        for (Business business : loaded) {
            if (!nearbyEnabled || GeocodingManager.calculateDistance(userLat, userLng,
                    business.getLatitude(), business.getLongitude()) <= selectedDistance) {
                businesses.add(business);
            }
        }
        businessAdapter.updateList(businesses);

        if (!businesses.isEmpty()) {
            hideEmptyState();
        } else if (nearbyEnabled) {
            showEmptyState(getString(R.string.no_businesses_found_within_km, selectedDistance));
        } else {
            showEmptyState(getString(currentQuery.isEmpty()
                    ? R.string.no_businesses_available_yet : R.string.no_businesses_found));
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
}
