package com.project.aceofbusiness.models;

import java.util.ArrayList;
import java.util.List;

public class Business {
    private String name;
    private String id;
    private String description;
    private String address;
    private String phone;
    private String email;
    private String ownerId;
    private String category;
    private String profileImageUrl;
    private int followers;
    private int rating;
    private int ratingCount;
    private int categoryIndex;
    private List<String> photos;
    private List<VideoClip> videoClips;
    private List<String> videos;
    private boolean acceptsAppointments = true;
    private double latitude;
    private double longitude;


    public Business() {
        this.followers = 0;
        this.rating = 0;
        this.ratingCount = 0;
        this.photos = new ArrayList<>();
        this.videoClips = new ArrayList<>();
        this.videos = new ArrayList<>();
    }

    public Business(String name, String description, String address, String phone, String email, String ownerId, String category, int rating, int ratingCount, List<String> photos, List<VideoClip> videoClips, List<String> videos) {
        this.name = name;
        this.description = description;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.ownerId = ownerId;
        this.category = category;
        this.rating = rating;
        this.ratingCount = ratingCount;
        this.photos = photos;
        this.videoClips = videoClips;
        this.videos = videos;
    }

    public Business(String name, String description, String address, String phone, String email, String currentUserId, String selectedCategory) {
        this.name = name;
        this.description = description;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.ownerId = currentUserId;
        this.category = selectedCategory;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public void setRatingCount(int ratingCount) {
        this.ratingCount = ratingCount;
    }

    public List<String> getPhotos() {
        return photos;
    }

    public void setPhotos(List<String> photos) {
        this.photos = photos;
    }

    public List<VideoClip> getVideoClips() {
        return videoClips;
    }

    public void setVideoClips(List<VideoClip> videoClips) {
        this.videoClips = videoClips;
    }

    public List<String> getVideos() {
        return videos;
    }

    public void setVideos(List<String> videos) {
        this.videos = videos;
    }

    public int getFollowers() {
        return followers;
    }

    public void setFollowers(int followers) {
        this.followers = followers;
    }

    public int getCategoryIndex() {
        return categoryIndex;
    }

    public void setCategoryIndex(int categoryIndex) {
        this.categoryIndex = categoryIndex;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }


    @Override
    public String toString() {
        return "Business{" +
                "name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", address='" + address + '\'' +
                ", phone='" + phone + '\'' +
                ", email='" + email + '\'' +
                ", ownerId='" + ownerId + '\'' +
                ", category='" + category + '\'' +
                ", profileImageUrl='" + profileImageUrl + '\'' +
                ", followers=" + followers +
                ", rating=" + rating +
                ", ratingCount=" + ratingCount +
                ", categoryIndex=" + categoryIndex +
                ", photos=" + photos +
                ", videoClips=" + videoClips +
                ", videos=" + videos +
                '}';
    }

    public boolean acceptsAppointments() {
        return acceptsAppointments;
    }

    public void setAcceptsAppointments(boolean acceptsAppointments) {
        this.acceptsAppointments = acceptsAppointments;
    }
}
