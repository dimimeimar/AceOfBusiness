package com.project.aceofbusiness.models;

import java.util.Date;

public class Rating {
    private String userId;
    private String businessId;
    private float rating;
    private Date ratedAt;

    public Rating() {
        this.ratedAt = new Date();
    }

    public Rating(String userId, String businessId, float rating) {
        this.userId = userId;
        this.businessId = businessId;
        this.rating = rating;
        this.ratedAt = new Date();
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getBusinessId() {
        return businessId;
    }

    public void setBusinessId(String businessId) {
        this.businessId = businessId;
    }

    public float getRating() {
        return rating;
    }

    public void setRating(float rating) {
        this.rating = rating;
    }

    public Date getRatedAt() {
        return ratedAt;
    }

    public void setRatedAt(Date ratedAt) {
        this.ratedAt = ratedAt;
    }
}