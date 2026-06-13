package com.tainted.community.web.dto;

public class LikeResponse {

    private final String postId;
    private final int likes;

    public LikeResponse(String postId, int likes) {
        this.postId = postId;
        this.likes = likes;
    }

    public String getPostId() { return postId; }
    public int getLikes() { return likes; }
}
