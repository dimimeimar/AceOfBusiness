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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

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
        holder.userNameTV.setText(comment.getDisplayName() != null ? comment.getDisplayName() : "User");
        holder.contentTV.setText(comment.getContent());
        holder.timeTV.setText(getTimeAgo(comment.getCreatedAt()));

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
            params.setMarginStart(depth < 3 ? 24 : 0);
            replyView.setLayoutParams(params);

            CommentViewHolder replyHolder = new CommentViewHolder(replyView);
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


    private String getTimeAgo(Date date) {
        if (date == null) return "";
        long diff = System.currentTimeMillis() - date.getTime();
        if (diff < TimeUnit.MINUTES.toMillis(1)) return context.getString(R.string.just_now);
        else if (diff < TimeUnit.HOURS.toMillis(1)) return TimeUnit.MILLISECONDS.toMinutes(diff) + context.getString(R.string.time_minutes);
        else if (diff < TimeUnit.DAYS.toMillis(1)) return TimeUnit.MILLISECONDS.toHours(diff) + context.getString(R.string.time_hours);
        else if (diff < TimeUnit.DAYS.toMillis(7)) return TimeUnit.MILLISECONDS.toDays(diff) + context.getString(R.string.time_days);
        else return new SimpleDateFormat("MMM dd", Locale.getDefault()).format(date);
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        TextView userNameTV, contentTV, timeTV, replyBtn, deleteBtn;
        LinearLayout repliesContainer;

        CommentViewHolder(@NonNull View itemView) {
            super(itemView);
            userNameTV = itemView.findViewById(R.id.commentUserNameTV);
            contentTV = itemView.findViewById(R.id.commentContentTV);
            timeTV = itemView.findViewById(R.id.commentTimeTV);
            replyBtn = itemView.findViewById(R.id.replyBtn);
            deleteBtn = itemView.findViewById(R.id.deleteCommentBtn);
            repliesContainer = itemView.findViewById(R.id.repliesContainer);
        }
    }
}