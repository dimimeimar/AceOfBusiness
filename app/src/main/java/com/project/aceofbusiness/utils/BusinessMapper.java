package com.project.aceofbusiness.utils;

import android.content.Context;

import com.project.aceofbusiness.models.Business;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class BusinessMapper {

    private BusinessMapper() {
    }

    public static Business fromJson(Context context, JSONObject json) {
        Business business = new Business();
        business.setId(JsonUtils.string(json, "id"));
        business.setName(JsonUtils.string(json, "name"));
        business.setDescription(JsonUtils.string(json, "description"));
        business.setAddress(JsonUtils.string(json, "address"));
        business.setPhone(JsonUtils.string(json, "phone"));
        business.setEmail(JsonUtils.string(json, "email"));
        business.setOwnerId(JsonUtils.string(json, "owner_id"));
        business.setFollowers(json.optInt("followers", 0));
        business.setRating(json.optInt("rating_sum", 0));
        business.setRatingCount(json.optInt("rating_count", 0));
        business.setProfileImageUrl(JsonUtils.string(json, "profile_image_url"));
        business.setLatitude(json.optDouble("latitude", 0));
        business.setLongitude(json.optDouble("longitude", 0));

        business.setAcceptsAppointments(json.isNull("accepts_appointments")
                || json.optBoolean("accepts_appointments", true));

        int categoryIndex = CategoryUtils.resolveIndex(context, json);
        business.setCategoryIndex(categoryIndex);
        business.setCategory(CategoryUtils.label(context, categoryIndex, JsonUtils.string(json, "category")));
        return business;
    }

    public static List<Business> fromJson(Context context, JSONArray rows) {
        List<Business> businesses = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.optJSONObject(i);
            if (row != null) businesses.add(fromJson(context, row));
        }
        return businesses;
    }
}
