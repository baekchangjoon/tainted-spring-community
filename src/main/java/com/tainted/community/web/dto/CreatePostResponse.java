package com.tainted.community.web.dto;

public class CreatePostResponse {

    private final String postId;

    public CreatePostResponse(String postId) {
        this.postId = postId;
    }

    public String getPostId() { return postId; }
}
