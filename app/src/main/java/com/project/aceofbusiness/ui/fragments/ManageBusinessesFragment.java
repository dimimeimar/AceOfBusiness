package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.utils.Screens;

public class ManageBusinessesFragment extends BaseFragment {
    Button createNewBusinessBtn, createPostBtn, editBusinessBtn, previewBusinessBtn;
    Button manageAppointmentsBtn;

    public ManageBusinessesFragment() {
    }

    public static ManageBusinessesFragment newInstance() {
        return new ManageBusinessesFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manage_businesses, container, false);

        initializeViews(view);
        setupClickListeners();

        return view;
    }

    private void initializeViews(View view) {
        createNewBusinessBtn = view.findViewById(R.id.createNewBusinessBtn);
        createPostBtn = view.findViewById(R.id.createPostBtn);
        editBusinessBtn = view.findViewById(R.id.editBusinessBtn);
        previewBusinessBtn = view.findViewById(R.id.previewBusinessBtn);
        manageAppointmentsBtn = view.findViewById(R.id.manageAppointmentsBtn);
    }

    private void setupClickListeners() {
        createNewBusinessBtn.setOnClickListener(v -> {
            Screens.open(getParentFragmentManager(), CreateBusinessFragment.newInstance(), "create_business_fragment");
        });

        createPostBtn.setOnClickListener(v -> {
            Screens.open(getParentFragmentManager(), CreatePostFragment.newInstance(), "create_post_fragment");
        });

        editBusinessBtn.setOnClickListener(v -> {
            Screens.open(getParentFragmentManager(), EditBusinessFragment.newInstance(), "edit_business_fragment");
        });

        previewBusinessBtn.setOnClickListener(v -> {
            Screens.open(getParentFragmentManager(), PreviewBusinessFragment.newInstance(), "preview_business_fragment");
        });

        manageAppointmentsBtn.setOnClickListener(v -> {
            Screens.open(getParentFragmentManager(), ManageAppointmentsFragment.newInstance(), "manage_appointments_fragment");
        });
    }
}
