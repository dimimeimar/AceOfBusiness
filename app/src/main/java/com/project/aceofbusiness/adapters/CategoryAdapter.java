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

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
    private Context context;
    private List<String> categories;
    private final List<String> originalCategories;
    private OnCategoryClickListener listener;

    private int[] categoryIcons = {
            R.drawable.beautician,                      // 1: beautician
            R.drawable.fashion,                         // 2: fashion
            R.drawable.shop,                            // 3: shop
            R.drawable.doctor,                          // 4: doctor
            R.drawable.private_school,            // 5: private school
            R.drawable.decorator,            // 6: decorator
            R.drawable.counsilor,          // 7: councilor
            R.drawable.office,     // 8: office
            R.drawable.mechanic,     // 9: mechanic
            R.drawable.museum,                          // 10: museum
            R.drawable.animal_trainer,         // 11: animal trainer
            R.drawable.electrician,     // 12: electrician
            R.drawable.hotel,           // 13: hotel
            R.drawable.restaurant,    // 14: restaurant
            R.drawable.cafe,    // 15: cafe
            R.drawable.bar,    // 16: bar
            R.drawable.bakery,    // 17: bakery
            R.drawable.supermarket,            // 18: supermarket
            R.drawable.clothing_store,         // 19: clothing store
            R.drawable.bookshop,            // 20: bookshop
            R.drawable.pharmachy,             // 21: pharmacy
            R.drawable.gym, // 22: gym
            R.drawable.spa,                 // 23: spa
            R.drawable.photographer,          // 24: photographer
            R.drawable.event_planner,          // 25: event planner
            R.drawable.real_estate_agency,     // 26: real estate agency
            R.drawable.construction_company,          // 27: construction company
            R.drawable.plumber,     // 28: plumber
            R.drawable.carpenter,     // 29: carpenter
            R.drawable.cleaning_services,          // 30: cleaning services
            R.drawable.it_services,          // 31: it services
            R.drawable.web_develper,          // 32: web developer
            R.drawable.engineer,          // 33: engineer
            R.drawable.lawyer,          // 34: lawyer
            R.drawable.accountant,          // 35: accountant
            R.drawable.insurance_agency,     // 36: insurance agency
            R.drawable.travel_agency,           // 37: travel agency
            R.drawable.language_school,            // 38: language school
            R.drawable.dance_school,            // 39: dance school
            R.drawable.music_school,            // 40: music school
            R.drawable.tattoo_studio,            // 41: tattoo studio
            R.drawable.art_gallery,            // 42: art gallery
            R.drawable.theater,       // 43: theater
            R.drawable.cinema,       // 44: cinema
            R.drawable.florist,        // 45: florist
            R.drawable.pet_shop,            // 46: pet shop
            R.drawable.farm,         // 47: farm
            R.drawable.winery,  // 48: winery
            R.drawable.ngo,           // 49: ngo
            R.drawable.courier,      // 50: courier
            R.drawable.bank      // 51: bank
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
        holder.categoryName.setText(category);

        int iconIndex = originalCategories.indexOf(category);
        if (iconIndex >= 0 && iconIndex < categoryIcons.length) {
            holder.categoryIcon.setImageResource(categoryIcons[iconIndex]);
        } else {
            holder.categoryIcon.setImageResource(android.R.drawable.ic_menu_info_details);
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
