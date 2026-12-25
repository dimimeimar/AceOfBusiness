package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;

public class ManageBusinessesFragment extends Fragment {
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
            getParentFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right,
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right
                    )
                    .replace(R.id.fragment_container, CreateBusinessFragment.newInstance(), "create_business_fragment")
                    .addToBackStack("create_business_fragment")
                    .commit();
        });

        createPostBtn.setOnClickListener(v -> {
            getParentFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right,
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right
                    )
                    .replace(R.id.fragment_container, CreatePostFragment.newInstance(), "create_post_fragment")
                    .addToBackStack("create_post_fragment")
                    .commit();
        });

        editBusinessBtn.setOnClickListener(v -> {
            getParentFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right,
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right
                    )
                    .replace(R.id.fragment_container, EditBusinessFragment.newInstance(), "edit_business_fragment")
                    .addToBackStack("edit_business_fragment")
                    .commit();
        });

        previewBusinessBtn.setOnClickListener(v -> {
            getParentFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right,
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right
                    )
                    .replace(R.id.fragment_container, PreviewBusinessFragment.newInstance(), "preview_business_fragment")
                    .addToBackStack("preview_business_fragment")
                    .commit();
        });

        manageAppointmentsBtn.setOnClickListener(v -> {
            getParentFragmentManager()
                    .beginTransaction()
                    .setCustomAnimations(
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right,
                            android.R.anim.slide_in_left,
                            android.R.anim.slide_out_right
                    )
                    .replace(R.id.fragment_container, ManageAppointmentsFragment.newInstance(), "manage_appointments_fragment")
                    .addToBackStack("manage_appointments_fragment")
                    .commit();
        });
    }
}