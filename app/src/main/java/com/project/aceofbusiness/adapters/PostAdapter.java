package com.project.aceofbusiness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.models.Post;
import com.project.aceofbusiness.ui.views.RatioImageView;
import com.project.aceofbusiness.utils.ImageRatios;
import com.project.aceofbusiness.utils.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {
    private Context context;
    private List<Post> posts;
    private OnPostClickListener listener;

    public interface OnPostClickListener {
        void onPostClick(Post post);
    }

    public PostAdapter(Context context, List<Post> posts, OnPostClickListener listener) {
        this.context = context;
        this.posts = new ArrayList<>(posts);
        this.listener = listener;
    }

    public void submit(List<Post> updated) {
        List<Post> previous = posts;
        List<Post> next = new ArrayList<>(updated);
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return previous.size();
            }

            @Override
            public int getNewListSize() {
                return next.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPosition, int newPosition) {
                return Objects.equals(previous.get(oldPosition).getId(), next.get(newPosition).getId());
            }

            @Override
            public boolean areContentsTheSame(int oldPosition, int newPosition) {
                Post before = previous.get(oldPosition);
                Post after = next.get(newPosition);
                return Objects.equals(before.getThumbnailUrl(), after.getThumbnailUrl())
                        && Objects.equals(before.getBusinessName(), after.getBusinessName())
                        && before.getImageCount() == after.getImageCount();
            }
        });
        posts = next;
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.post_pinterest_item, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);

        holder.businessNameTextView.setText(post.getBusinessName() != null && !post.getBusinessName().isEmpty()
                ? post.getBusinessName() : "");

        if (post.getImageCount() > 1) {
            holder.multiImageBadge.setText(String.valueOf(post.getImageCount()));
            holder.multiImageLayout.setVisibility(View.VISIBLE);
        } else {
            holder.multiImageLayout.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPostClick(post);
            }
        });

        holder.postImageView.setRatio(ImageRatios.get(context, post.getThumbnailUrl()));
        UiUtils.loadImage(holder.postImageView, post.getThumbnailUrl());
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        RatioImageView postImageView;
        TextView businessNameTextView;
        TextView multiImageBadge;
        View multiImageLayout;

        PostViewHolder(@NonNull View itemView) {
            super(itemView);
            postImageView = itemView.findViewById(R.id.postImageView);
            businessNameTextView = itemView.findViewById(R.id.businessNameTextView);
            multiImageLayout = itemView.findViewById(R.id.multiImageLayout);
            multiImageBadge = itemView.findViewById(R.id.multiImageBadge);
        }
    }
}
