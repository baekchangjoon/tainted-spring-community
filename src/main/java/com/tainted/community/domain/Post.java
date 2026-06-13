package com.tainted.community.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "post")
public class Post {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(nullable = false, length = 200)
    private String title;

    /** relationship/career/family/mental/daily */
    @Column(nullable = false, length = 32)
    private String category;

    @Column(nullable = false, length = 4000)
    private String content;

    @Column(name = "mood_emoji", length = 32)
    private String moodEmoji;

    @Column(nullable = false, length = 64)
    private String nickname;

    @Column(nullable = false)
    private int likes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Post() {
    }

    public Post(String id, String userId, String title, String category, String content,
                String moodEmoji, String nickname, int likes, Instant createdAt) {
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
    public Instant getCreatedAt() { return createdAt; }

    public void incrementLikes() {
        this.likes = this.likes + 1;
    }
}
