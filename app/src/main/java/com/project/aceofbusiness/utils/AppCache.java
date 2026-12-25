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

    private static List<Business> ownBusinesses = new ArrayList<>();
    private static List<Business> following = new ArrayList<>();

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

    public static List<Business> getOwnBusinesses() {
        return ownBusinesses;
    }

    public static void setOwnBusinesses(List<Business> businesses) {
        ownBusinesses = businesses;
    }

    public static List<Business> getFollowing() {
        return following;
    }

    public static void setFollowing(List<Business> businesses) {
        following = businesses;
    }

    public static void removeBusiness(String businessId) {
        BUSINESSES.remove(businessId);
        ownBusinesses = new ArrayList<>();
        following = new ArrayList<>();
        List<Post> remaining = new ArrayList<>();
        for (Post post : feed) {
            if (!businessId.equals(post.getBusinessId())) remaining.add(post);
        }
        feed = remaining;
    }

    public static void clear() {
        ownBusinesses = new ArrayList<>();
        following = new ArrayList<>();
        feed = new ArrayList<>();
        BUSINESSES.clear();
    }
}
