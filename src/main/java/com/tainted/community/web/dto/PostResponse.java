package com.tainted.community.web.dto;

public class PostResponse {

    private final String id;
    private final String userId;
    private final String title;
    private final String category;
    private final String content;
    private final String moodEmoji;
    private final String nickname;
    private final int likes;
    private final String createdAt;

    public PostResponse(String id, String userId, String title, String category, String content,
                        String moodEmoji, String nickname, int likes, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.title = title;
        this.category = category;
        this.content = content;
        this.moodEmoji = moodEmoji;
        this.nickname = nickname;
        this.likes = likes;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getContent() { return content; }
    public String getMoodEmoji() { return moodEmoji; }
    public String getNickname() { return nickname; }
    public int getLikes() { return likes; }
    public String getCreatedAt() { return createdAt; }
}
