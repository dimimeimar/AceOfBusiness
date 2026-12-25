package com.project.aceofbusiness.models;

import java.util.Date;

public class Post {
    private String id;
    private String businessId;
    private String ownerId;
    private String caption;
    private String imageUrl;
    private String thumbnailUrl;
    private int imageCount;
    private Date createdAt;
    private int likes;
    private String postId;
    private String businessName;

    public Post() {
        this.likes = 0;
        this.createdAt = new Date();
    }

    public Post(String businessId, String ownerId, String caption, String imageUrl) {
        this.businessId = businessId;
        this.ownerId = ownerId;
        this.caption = caption;
        this.imageUrl = imageUrl;
        this.likes = 0;
        this.createdAt = new Date();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBusinessId() {
        return businessId;
    }

    public void setBusinessId(String businessId) {
        this.businessId = businessId;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getCaption() {
        return caption;
    }

    public void setCaption(String caption) {
        this.caption = caption;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getThumbnailUrl() {
        return thumbnailUrl != null && !thumbnailUrl.isEmpty() ? thumbnailUrl : imageUrl;
    }

    public void setThumbnailUrl(String thumbnailUrl) {
        this.thumbnailUrl = thumbnailUrl;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public int getLikes() {
        return likes;
    }

    public void setLikes(int likes) {
        this.likes = likes;
    }

    public String getPostId() {
        return postId;
    }

    public void setPostId(String postId) {
        this.postId = postId;
    }

    public String getBusinessName() {
        return businessName;
    }

    public void setBusinessName(String businessName) {
        this.businessName = businessName;
    }

    public int getImageCount() {
        return imageCount > 0 ? imageCount : 1;
    }

    public void setImageCount(int imageCount) {
        this.imageCount = imageCount;
    }

    @Override
    public String toString() {
        return "Post{" +
                "id='" + id + '\'' +
                ", businessId='" + businessId + '\'' +
                ", ownerId='" + ownerId + '\'' +
                ", caption='" + caption + '\'' +
                ", imageUrl='" + imageUrl + '\'' +
                ", createdAt=" + createdAt +
                ", likes=" + likes +
                '}';
    }
}