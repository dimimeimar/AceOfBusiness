package com.project.aceofbusiness.utils;

import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AppCache {
    private static List<Post> feed = new ArrayList<>();
    private static final Map<String, Business> BUSINESSES = new HashMap<>();

    private AppCache() {
    }

    public static List<Post> getFeed() {
        return new ArrayList<>(feed);
    }

    public static void setFeed(List<Post> posts) {
        feed = new ArrayList<>(posts);
    }

    public static Business getBusiness(String id) {
        return BUSINESSES.get(id);
    }

    public static void putBusinesses(List<Business> businesses) {
        for (Business business : businesses) BUSINESSES.put(business.getId(), business);
    }

    public static void clear() {
        feed = new ArrayList<>();
        BUSINESSES.clear();
    }
}
