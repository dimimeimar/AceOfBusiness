package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.utils.UiUtils;

public class ImagePreviewFragment extends BaseFragment {
    private static final String ARG_IMAGE_URL = "image_url";
    private ImageView previewImageView;
    private View closeButton;

    public static ImagePreviewFragment newInstance(String imageUrl) {
        ImagePreviewFragment fragment = new ImagePreviewFragment();
        Bundle args = new Bundle();
        args.putString(ARG_IMAGE_URL, imageUrl);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_image_preview, container, false);

        previewImageView = view.findViewById(R.id.previewImageView);
        closeButton = view.findViewById(R.id.closeButton);

        closeButton.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        String imageUrl = getArguments() != null ? getArguments().getString(ARG_IMAGE_URL) : null;

        if (imageUrl != null && !imageUrl.isEmpty()) {
            UiUtils.loadImage(previewImageView, imageUrl);
        }

        return view;
    }
}
