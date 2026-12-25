package com.project.aceofbusiness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.models.Comment;

import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    public interface CommentActionListener {
        void onReply(Comment comment);
        void onDelete(Comment comment);
        boolean canDelete(Comment comment);
    }

    private final Context context;
    private final List<Comment> comments;
    private final CommentActionListener listener;
    private final LayoutInflater inflater;

    public CommentAdapter(Context context, List<Comment> comments, CommentActionListener listener) {
        this.context = context;
        this.comments = comments;
        this.listener = listener;
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = inflater.inflate(R.layout.comment_item, parent, false);
        return new CommentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        Comment comment = comments.get(position);
        bindComment(holder, comment, 0);
    }

    private void bindComment(CommentViewHolder holder, Comment comment, int depth) {
        holder.userNameTV.setText(comment.getDisplayName() != null ? comment.getDisplayName() : context.getString(R.string.default_user_label));
        holder.initialTV.setText(com.project.aceofbusiness.utils.UiUtils.initial(holder.userNameTV.getText().toString()));
        holder.contentTV.setText(comment.getContent());
        holder.timeTV.setText(com.project.aceofbusiness.utils.DateUtils.timeAgo(context, comment.getCreatedAt()));

        if (listener.canDelete(comment)) {
            holder.deleteBtn.setVisibility(View.VISIBLE);
            holder.deleteBtn.setOnClickListener(v -> listener.onDelete(comment));
        } else {
            holder.deleteBtn.setVisibility(View.GONE);
        }

        holder.replyBtn.setOnClickListener(v -> listener.onReply(comment));

        holder.repliesContainer.removeAllViews();
        for (Comment reply : comment.getReplies()) {
            View replyView = inflater.inflate(R.layout.comment_item, holder.repliesContainer, false);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            replyView.setLayoutParams(params);

            CommentViewHolder replyHolder = new CommentViewHolder(replyView);
            if (depth >= 2) replyHolder.repliesContainer.setPaddingRelative(0, 0, 0, 0);
            bindComment(replyHolder, reply, depth + 1);
            holder.repliesContainer.addView(replyView);
        }
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    public void updateComments(List<Comment> newComments) {
        comments.clear();
        comments.addAll(newComments);
        notifyDataSetChanged();
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        TextView initialTV, userNameTV, contentTV, timeTV, replyBtn;
        View deleteBtn;
        LinearLayout repliesContainer;

        CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            initialTV = itemView.findViewById(R.id.commentInitialTV);
            userNameTV = itemView.findViewById(R.id.commentUserNameTV);
            contentTV = itemView.findViewById(R.id.commentContentTV);
            timeTV = itemView.findViewById(R.id.commentTimeTV);
            replyBtn = itemView.findViewById(R.id.replyBtn);
            deleteBtn = itemView.findViewById(R.id.deleteCommentBtn);
            repliesContainer = itemView.findViewById(R.id.repliesContainer);
        }
    }
}
