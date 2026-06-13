package com.tainted.community.web.dto;

public class CommentResponse {

    private final String commentId;
    private final String postId;
    private final String role;

    public CommentResponse(String commentId, String postId, String role) {
        this.commentId = commentId;
        this.postId = postId;
        this.role = role;
    }

    public String getCommentId() { return commentId; }
    public String getPostId() { return postId; }
    public String getRole() { return role; }
}
