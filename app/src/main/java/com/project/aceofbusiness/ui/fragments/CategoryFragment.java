package com.project.aceofbusiness.ui.fragments;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.CategoryAdapter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


public class CategoryFragment extends Fragment {
    private RecyclerView categoriesRecyclerView;
    private CategoryAdapter categoryAdapter;
    private CategoryAdapter.OnCategoryClickListener categoryClickListener;
    private android.widget.EditText categorySearchEditText;
    private List<String> allCategories;
    private android.widget.TextView titleTextView;

    public CategoryFragment() {
    }

    public static CategoryFragment newInstance(String param1, String param2) {
        CategoryFragment fragment = new CategoryFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        try {
            categoryClickListener = (CategoryAdapter.OnCategoryClickListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + "Must implement onCategoryClickListener");
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_category , container , false);

        initializeViews(view);
        setupCategoriesGrid();


        return view;
    }

    private void initializeViews(View view) {
        categoriesRecyclerView = view.findViewById(R.id.categoriesRecyclerView);
        categorySearchEditText = view.findViewById(R.id.categorySearchEditText);
        titleTextView = view.findViewById(R.id.titleTextView);
        applyTitleFont();
    }

    private void applyTitleFont() {
        String lang = com.project.aceofbusiness.managers.LanguageManager.getLanguage(getContext());
        if ("el".equals(lang)) {
            titleTextView.setTypeface(android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD_ITALIC);
        } else {
            android.graphics.Typeface font = androidx.core.content.res.ResourcesCompat.getFont(getContext(), R.font.great_vibes);
            titleTextView.setTypeface(font);
        }
    }

    private void setupCategoriesGrid() {
        String [] categoriesArray = getResources().getStringArray(R.array.categories);
        allCategories = new ArrayList<>(Arrays.asList(categoriesArray));
        List<String> categories = new ArrayList<>(allCategories);

        GridLayoutManager gridLayoutManager = new GridLayoutManager(getContext(),3);
        categoriesRecyclerView.setLayoutManager(gridLayoutManager);

        categoryAdapter = new CategoryAdapter(getContext() , categories , categoryClickListener);
        categoriesRecyclerView.setAdapter(categoryAdapter);

        setupCategorySearch();
    }

    private void setupCategorySearch() {
        categorySearchEditText.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterCategories(s.toString());
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private void filterCategories(String query) {
        List<String> filteredList = new ArrayList<>();

        if (query.trim().isEmpty()) {
            filteredList.addAll(allCategories);
        } else {
            String lowerCaseQuery = query.toLowerCase().trim();
            for (String category : allCategories) {
                if (category.toLowerCase().contains(lowerCaseQuery)) {
                    filteredList.add(category);
                }
            }
        }

        categoryAdapter.updateCategories(filteredList);
    }

}