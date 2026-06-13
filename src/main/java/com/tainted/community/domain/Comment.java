package com.tainted.community.domain;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "comment")
public class Comment {

    @Id
    @Column(length = 64)
    private String id;

    @Column(name = "post_id", nullable = false, length = 64)
    private String postId;

    @Column(nullable = false, length = 64)
    private String author;

    /** empathic/analytical/sincere/hopeful */
    @Column(nullable = false, length = 32)
    private String role;

    @Column(nullable = false, length = 4000)
    private String content;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Comment() {
    }

    public Comment(String id, String postId, String author, String role, String content, Instant createdAt) {
        this.id = id;
        this.postId = postId;
        this.author = author;
        this.role = role;
        this.content = content;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getPostId() { return postId; }
    public String getAuthor() { return author; }
    public String getRole() { return role; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
}
