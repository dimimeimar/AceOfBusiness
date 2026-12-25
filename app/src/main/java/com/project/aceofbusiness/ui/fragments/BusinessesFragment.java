package com.project.aceofbusiness.ui.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.BusinessAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class BusinessesFragment extends Fragment {
    private static final String ARG_CATEGORY = "category";

    private String selectedCategory;
    private ListView businessListView;
    private ProgressBar progressBar;
    private TextView emptyStateTxtView;
    private BusinessAdapter businessAdapter;
    private List<Business> businessList;
    private OnBussinessSelectedListener businessSelectedListener;

    public interface OnBussinessSelectedListener {
        void onBusinessSelected(Business business);
    }

    public BusinessesFragment() {
    }

    public static BusinessesFragment newInstance(String category) {
        BusinessesFragment fragment = new BusinessesFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        try {
            businessSelectedListener = (OnBussinessSelectedListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " Must implement OnBussinessSelectedListener");
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) selectedCategory = getArguments().getString(ARG_CATEGORY);
        businessList = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_businesses, container, false);
        initializeViews(view);
        setupBusinessListView();
        if (selectedCategory != null && !selectedCategory.isEmpty())
            loadBusinessesForCategory(selectedCategory);
        return view;
    }

    private void initializeViews(View view) {
        businessListView = view.findViewById(R.id.businessListView);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTxtView = view.findViewById(R.id.emptyStateTextView);
    }

    private void setupBusinessListView() {
        businessAdapter = new BusinessAdapter(getContext(), businessList);
        businessListView.setAdapter(businessAdapter);

        businessListView.setOnItemClickListener((parent, view, position, id) -> {
            Business selectedBusiness = businessList.get(position);
            if (businessSelectedListener != null) {
                businessSelectedListener.onBusinessSelected(selectedBusiness);
            }
        });
    }

    private void loadBusinessesForCategory(String category) {
        showLoading(true);

        SupabaseManager.getInstance().select(
                "businesses",
                "category=eq." + category,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            showLoading(false);
                            businessList.clear();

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
                                    businessList.add(business);
                                } catch (Exception e) {
                                    android.util.Log.e("BusinessesFragment", "Parse error: " + e.getMessage());
                                }
                            }

                            businessAdapter.updateList(businessList);

                            if (businessList.isEmpty()) showEmptyState(getString(R.string.no_businesses_found_for_category, category));
                            else hideEmptyState();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            showLoading(false);
                            Toast.makeText(getContext(), getString(R.string.error_loading_businesses), Toast.LENGTH_SHORT).show();
                            showEmptyState(getString(R.string.error_loading_businesses_retry));
                        });
                    }
                }
        );
    }

    private void showLoading(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            businessListView.setVisibility(View.GONE);
            emptyStateTxtView.setVisibility(View.GONE);
        } else {
            progressBar.setVisibility(View.GONE);
            businessListView.setVisibility(View.VISIBLE);
        }
    }

    private void showEmptyState(String message) {
        emptyStateTxtView.setText(message);
        emptyStateTxtView.setVisibility(View.VISIBLE);
        businessListView.setVisibility(View.GONE);
    }

    private void hideEmptyState() {
        emptyStateTxtView.setVisibility(View.GONE);
        businessListView.setVisibility(View.VISIBLE);
    }

    private void runOnUI(Runnable action) {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }
}