package com.project.aceofbusiness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.models.PostImage;
import com.project.aceofbusiness.utils.UiUtils;

import java.util.List;

public class PostImageCarouselAdapter extends RecyclerView.Adapter<PostImageCarouselAdapter.CarouselViewHolder> {
    private final Context context;
    private final List<PostImage> images;

    public PostImageCarouselAdapter(Context context, List<PostImage> images) {
        this.context = context;
        this.images = images;
    }

    @NonNull
    @Override
    public CarouselViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.post_image_carousel_item, parent, false);
        return new CarouselViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CarouselViewHolder holder, int position) {
        PostImage image = images.get(position);
        Glide.with(context)
                .load(image.getImageUrl())
                .thumbnail(Glide.with(context)
                        .load(image.getThumbnailUrl())
                        .diskCacheStrategy(DiskCacheStrategy.ALL))
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .error(R.drawable.no_image_placeholder)
                .transition(DrawableTransitionOptions.withCrossFade(UiUtils.FADE_MS))
                .into(holder.imageView);
    }

    @Override
    public int getItemCount() {
        return images.size();
    }

    static class CarouselViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        CarouselViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.carouselImageView);
        }
    }
}
