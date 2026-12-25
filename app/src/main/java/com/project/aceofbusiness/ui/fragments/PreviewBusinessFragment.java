package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.utils.BusinessMapper;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class PreviewBusinessFragment extends BaseFragment {
    private Spinner previewBusinessSpinner;
    private FrameLayout previewContainer;
    private LinearLayout emptyPreviewState;

    private UserManager userManager;
    private List<Business> userBusinesses;
    private Business selectedBusiness;

    public PreviewBusinessFragment() {
    }

    public static PreviewBusinessFragment newInstance() {
        return new PreviewBusinessFragment();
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
        View view = inflater.inflate(R.layout.fragment_preview_business, container, false);
        initializeViews(view);
        setupBusinessSpinner();
        loadUserBusinesses();
        return view;
    }

    private void initializeViews(View view) {
        previewBusinessSpinner = view.findViewById(R.id.previewBusinessSpinner);
        previewContainer = view.findViewById(R.id.previewContainer);
        emptyPreviewState = view.findViewById(R.id.emptyPreviewState);
    }

    private void setupBusinessSpinner() {
        previewBusinessSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0 && userBusinesses.size() > position - 1) {
                    selectedBusiness = userBusinesses.get(position - 1);
                    showBusinessPreview(selectedBusiness);
                } else {
                    selectedBusiness = null;
                    hideBusinessPreview();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedBusiness = null;
                hideBusinessPreview();
            }
        });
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

    private void updateBusinessSpinner() {
        List<String> businessNames = new ArrayList<>();
        businessNames.add(getString(R.string.select_a_business_to_preview));
        for (Business business : userBusinesses) businessNames.add(business.getName());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                getContext(), android.R.layout.simple_spinner_item, businessNames);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        previewBusinessSpinner.setAdapter(adapter);

        if (userBusinesses.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.no_businesses_to_preview), Toast.LENGTH_LONG).show();
        }
    }

    private void showBusinessPreview(Business business) {
        emptyPreviewState.setVisibility(View.GONE);
        BusinessDisplayFragment previewFragment = BusinessDisplayFragment.newInstance(business);
        FragmentManager fragmentManager = getChildFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.previewContainer, previewFragment, "preview_display_fragment");
        transaction.commit();
    }

    private void hideBusinessPreview() {
        emptyPreviewState.setVisibility(View.VISIBLE);
        FragmentManager fragmentManager = getChildFragmentManager();
        BusinessDisplayFragment currentFragment =
                (BusinessDisplayFragment) fragmentManager.findFragmentByTag("preview_display_fragment");
        if (currentFragment != null) {
            FragmentTransaction transaction = fragmentManager.beginTransaction();
            transaction.remove(currentFragment);
            transaction.commit();
        }
    }
}
