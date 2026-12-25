package com.project.aceofbusiness.models;

public class PostImage {
    private String id;
    private String postId;
    private String imageUrl;
    private String thumbnailUrl;
    private int sortOrder;

    public PostImage() {
    }

    public PostImage(String postId, String imageUrl, String thumbnailUrl, int sortOrder) {
        this.postId = postId;
        this.imageUrl = imageUrl;
        this.thumbnailUrl = thumbnailUrl;
        this.sortOrder = sortOrder;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPostId() {
        return postId;
    }

    public void setPostId(String postId) {
        this.postId = postId;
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

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}