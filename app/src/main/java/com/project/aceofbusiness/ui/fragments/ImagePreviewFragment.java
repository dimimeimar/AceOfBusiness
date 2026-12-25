package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;

public class ImagePreviewFragment extends Fragment {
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
            loadImage(imageUrl);
        }

        return view;
    }

    private void loadImage(String imageUrl) {
        new Thread(() -> {
            try {
                java.net.URL url = new java.net.URL(imageUrl);
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(url.openConnection().getInputStream());
                getActivity().runOnUiThread(() -> {
                    if (bitmap != null) {
                        previewImageView.setImageBitmap(bitmap);
                    }
                });
            } catch (Exception e) {
                android.util.Log.e("ImagePreview", "Error: " + e.getMessage());
            }
        }).start();
    }
}