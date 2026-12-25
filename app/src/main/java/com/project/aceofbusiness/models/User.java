package com.project.aceofbusiness.models;

import java.util.Date;

public class User {
    private String email;
    private String displayName;
    private boolean isBusinessAccount;
    private Date createdAt;

    public User() {

    }

    public User(String email, boolean isBusinessAccount, Date createdAt) {
        this.email = email;
        this.isBusinessAccount = isBusinessAccount;
        this.createdAt = createdAt;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isBusinessAccount() {
        return isBusinessAccount;
    }

    public void setBusinessAccount(boolean businessAccount) {
        this.isBusinessAccount = businessAccount;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return "User{" +
                "email='" + email + '\'' +
                ", isBusinessAccount=" + isBusinessAccount +
                ", createdAt=" + createdAt +
                '}';
    }
}
