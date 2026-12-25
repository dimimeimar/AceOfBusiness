package com.project.aceofbusiness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.utils.CategoryUtils;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
    private Context context;
    private List<String> categories;
    private final List<String> originalCategories;
    private OnCategoryClickListener listener;

    private static final int[] CATEGORY_ICONS = {
            R.drawable.ic_cat_00_scissors,
            R.drawable.ic_cat_01_hanger,
            R.drawable.ic_cat_02_shopping_bag,
            R.drawable.ic_cat_03_stethoscope,
            R.drawable.ic_cat_04_school,
            R.drawable.ic_cat_05_armchair,
            R.drawable.ic_cat_06_messages,
            R.drawable.ic_cat_07_briefcase,
            R.drawable.ic_cat_08_tool,
            R.drawable.ic_cat_09_building_bank,
            R.drawable.ic_cat_10_paw,
            R.drawable.ic_cat_11_bolt,
            R.drawable.ic_cat_12_bed,
            R.drawable.ic_cat_13_tools_kitchen_2,
            R.drawable.ic_cat_14_coffee,
            R.drawable.ic_cat_15_glass_full,
            R.drawable.ic_cat_16_bread,
            R.drawable.ic_cat_17_shopping_cart,
            R.drawable.ic_cat_18_shirt,
            R.drawable.ic_cat_19_books,
            R.drawable.ic_cat_20_pill,
            R.drawable.ic_cat_21_barbell,
            R.drawable.ic_cat_22_bath,
            R.drawable.ic_cat_23_aperture,
            R.drawable.ic_cat_24_confetti,
            R.drawable.ic_cat_25_key,
            R.drawable.ic_cat_26_crane,
            R.drawable.ic_cat_27_droplet,
            R.drawable.ic_cat_28_hammer,
            R.drawable.ic_cat_29_spray,
            R.drawable.ic_cat_30_cpu,
            R.drawable.ic_cat_31_code,
            R.drawable.ic_cat_32_ruler_2,
            R.drawable.ic_cat_33_scale,
            R.drawable.ic_cat_34_calculator,
            R.drawable.ic_cat_35_shield_check,
            R.drawable.ic_cat_36_plane,
            R.drawable.ic_cat_37_language,
            R.drawable.ic_cat_38_shoe,
            R.drawable.ic_cat_39_music,
            R.drawable.ic_cat_40_needle,
            R.drawable.ic_cat_41_palette,
            R.drawable.ic_cat_42_masks_theater,
            R.drawable.ic_cat_43_movie,
            R.drawable.ic_cat_44_flower,
            R.drawable.ic_cat_45_bone,
            R.drawable.ic_cat_46_tractor,
            R.drawable.ic_cat_47_bottle,
            R.drawable.ic_cat_48_heart_handshake,
            R.drawable.ic_cat_49_truck_delivery,
            R.drawable.ic_cat_50_coin
    };

    public interface OnCategoryClickListener {
        void onCategoryClick(String category, int categoryIndex);
    }

    public CategoryAdapter(Context context, List<String> categories, OnCategoryClickListener listener) {
        this.context = context;
        this.categories = categories;
        this.originalCategories = new java.util.ArrayList<>(categories);
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.category_item, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        String category = categories.get(position);
        holder.categoryName.setText(CategoryUtils.display(category));

        int iconIndex = originalCategories.indexOf(category);
        if (iconIndex >= 0 && iconIndex < CATEGORY_ICONS.length) {
            holder.categoryIcon.setImageResource(CATEGORY_ICONS[iconIndex]);
        } else {
            holder.categoryIcon.setImageResource(R.drawable.ic_building_store);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCategoryClick(category, iconIndex);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        ImageView categoryIcon;
        TextView categoryName;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryIcon = itemView.findViewById(R.id.categoryIcon);
            categoryName = itemView.findViewById(R.id.categoryName);
        }
    }

    public void updateCategories(List<String> newCategories) {
        this.categories = newCategories;
        notifyDataSetChanged();
    }
}
