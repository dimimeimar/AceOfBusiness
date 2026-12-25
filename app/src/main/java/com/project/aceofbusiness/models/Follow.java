package com.project.aceofbusiness.models;

import java.util.Date;

public class Follow {
    private String userId;
    private String businessId;
    private Date followedAt;

    public Follow() {
        this.followedAt = new Date();
    }

    public Follow(String userId, String businessId) {
        this.userId = userId;
        this.businessId = businessId;
        this.followedAt = new Date();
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

    public Date getFollowedAt() {
        return followedAt;
    }

    public void setFollowedAt(Date followedAt) {
        this.followedAt = followedAt;
    }

    @Override
    public String toString() {
        return "Follow{" +
                "userId='" + userId + '\'' +
                ", businessId='" + businessId + '\'' +
                ", followedAt=" + followedAt +
                '}';
    }
}