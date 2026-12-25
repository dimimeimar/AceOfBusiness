package com.project.aceofbusiness.models;

import java.util.Date;

public class Like {
    private String userId;
    private String postId;
    private Date likedAt;

    public Like() {
        this.likedAt = new Date();
    }

    public Like(String userId, String postId) {
        this.userId = userId;
        this.postId = postId;
        this.likedAt = new Date();
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPostId() {
        return postId;
    }

    public void setPostId(String postId) {
        this.postId = postId;
    }

    public Date getLikedAt() {
        return likedAt;
    }

    public void setLikedAt(Date likedAt) {
        this.likedAt = likedAt;
    }
}