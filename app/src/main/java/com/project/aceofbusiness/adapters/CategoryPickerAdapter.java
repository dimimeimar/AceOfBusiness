package com.project.aceofbusiness.adapters;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CategoryPickerAdapter extends RecyclerView.Adapter<CategoryPickerAdapter.ViewHolder> {

    public interface OnCategorySelectedListener {
        void onCategorySelected(String category, int index);
    }

    private final List<String> categories;
    private final OnCategorySelectedListener listener;

    public CategoryPickerAdapter(List<String> categories, OnCategorySelectedListener listener) {
        this.categories = categories;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_1, parent, false);
        view.setBackgroundColor(0x00000000);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String category = categories.get(position);
        holder.textView.setText(com.project.aceofbusiness.utils.CategoryUtils.display(category));
        holder.textView.setTextColor(0xFFFFFFFF);
        int horizontal = com.project.aceofbusiness.utils.UiUtils.dp(holder.textView.getContext(), 8);
        int vertical = com.project.aceofbusiness.utils.UiUtils.dp(holder.textView.getContext(), 12);
        holder.textView.setPadding(horizontal, vertical, horizontal, vertical);
        holder.textView.setTextSize(15f);
        holder.itemView.setOnClickListener(v -> listener.onCategorySelected(category, position));
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textView;
        ViewHolder(View view) {
            super(view);
            textView = view.findViewById(android.R.id.text1);
        }
    }
}
