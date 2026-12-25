package com.project.aceofbusiness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.models.Business;

import java.util.List;

public class BusinessAdapter extends BaseAdapter {
    private Context context;
    private List<Business> businessList;
    private LayoutInflater inflater;

    public BusinessAdapter(Context context , List<Business> businessList) {
        this.context = context;
        this.businessList = businessList;
        this.inflater = LayoutInflater.from(context);
    }


    @Override
    public int getCount() {
        return businessList.size();
    }

    @Override
    public Object getItem(int position) {
        return businessList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.bussiness_item,parent,false);
            holder = new ViewHolder();
            holder.profileImageView = convertView.findViewById(R.id.businessProfileImage);
            holder.nameTextView = convertView.findViewById(R.id.businessName);
            holder.categoryTextView = convertView.findViewById(R.id.businessCategory);
            holder.descriptionTextView = convertView.findViewById(R.id.businessDescription);
            holder.ratingTextView = convertView.findViewById(R.id.businessRating);
            holder.followersTextView = convertView.findViewById(R.id.businessFollowers);
            convertView.setTag(holder);

        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Business business = businessList.get(position);
        holder.nameTextView.setText(business.getName());
        holder.categoryTextView.setText(business.getCategory() != null ? business.getCategory() : "");
        holder.descriptionTextView.setText(business.getDescription() != null ? business.getDescription() : "");

        double rating = business.getRatingCount() > 0 ? (double) business.getRating() / business.getRatingCount() : 0.0;
        holder.ratingTextView.setText(String.format("%.1f", rating));

        int followers = business.getFollowers();
        String followersText;
        if (followers >= 1000000) {
            followersText = String.format("%.1fM", followers / 1000000.0);
        } else if (followers >= 1000) {
            followersText = String.format("%.1fK", followers / 1000.0);
        } else {
            followersText = String.valueOf(followers);
        }
        holder.followersTextView.setText(followersText);

        Glide.with(context)
                .load(business.getProfileImageUrl())
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.no_image_placeholder)
                .error(R.drawable.no_image_placeholder)
                .into(holder.profileImageView);

        return convertView;
    }

    public void updateList(List<Business> newList) {
        this.businessList = newList;
        notifyDataSetChanged();
    }


    private static class ViewHolder {
        ImageView profileImageView;
        TextView nameTextView;
        TextView categoryTextView;
        TextView descriptionTextView;
        TextView ratingTextView;
        TextView followersTextView;
    }
}