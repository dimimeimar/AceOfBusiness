package com.project.aceofbusiness.ui.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.BusinessAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.utils.BusinessMapper;
import com.project.aceofbusiness.utils.CategoryUtils;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class BusinessesFragment extends BaseFragment {
    private static final String ARG_CATEGORY = "category";
    private static final String ARG_CATEGORY_INDEX = "category_index";

    private String selectedCategory;
    private int selectedCategoryIndex = -1;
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

    public static BusinessesFragment newInstance(String category, int categoryIndex) {
        BusinessesFragment fragment = new BusinessesFragment();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category);
        args.putInt(ARG_CATEGORY_INDEX, categoryIndex);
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
        if (getArguments() != null) {
            selectedCategory = getArguments().getString(ARG_CATEGORY);
            selectedCategoryIndex = getArguments().getInt(ARG_CATEGORY_INDEX, -1);
            selectedCategory = CategoryUtils.label(requireContext(), selectedCategoryIndex, selectedCategory);
        }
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
        ((TextView) view.findViewById(R.id.categoryTitleTV)).setText(CategoryUtils.display(selectedCategory));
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
        if (businessList.isEmpty()) showLoading(true);

        SupabaseManager.getInstance().select(
                "businesses",
                CategoryUtils.filterFor(requireContext(), selectedCategoryIndex) + "&order=followers.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            showLoading(false);
                            businessList.clear();

                            for (Business business : BusinessMapper.fromJson(requireContext(), results)) {
                                if (business.getCategoryIndex() == selectedCategoryIndex) businessList.add(business);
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
}
