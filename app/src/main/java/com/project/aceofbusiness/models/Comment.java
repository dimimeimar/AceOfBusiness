package com.project.aceofbusiness.models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Comment {
    private String id;
    private String postId;
    private String userId;
    private String parentId;
    private String content;
    private String displayName;
    private Date createdAt;
    private List<Comment> replies;

    public Comment() {
        replies = new ArrayList<>();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPostId() { return postId; }
    public void setPostId(String postId) { this.postId = postId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getParentId() { return parentId; }
    public void setParentId(String parentId) { this.parentId = parentId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Date getCreatedAt() { return createdAt; }
    public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    public List<Comment> getReplies() { return replies; }
    public void setReplies(List<Comment> replies) { this.replies = replies; }
    public void addReply(Comment reply) { this.replies.add(reply); }
}