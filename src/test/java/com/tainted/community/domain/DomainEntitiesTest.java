package com.tainted.community.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Post / Comment 엔티티의 생성자 매핑·접근자 및 Post.incrementLikes 로직 검증. */
class DomainEntitiesTest {

    @Test
    void postExposesAllConstructorFields() {
        Instant now = Instant.parse("2026-06-20T00:00:00Z");
        Post post = new Post("p1", "u1", "title", "career", "content", "😔", "nick", 2, now);

        assertEquals("p1", post.getId());
        assertEquals("u1", post.getUserId());
        assertEquals("title", post.getTitle());
        assertEquals("career", post.getCategory());
        assertEquals("content", post.getContent());
        assertEquals("😔", post.getMoodEmoji());
        assertEquals("nick", post.getNickname());
        assertEquals(2, post.getLikes());
        assertEquals(now, post.getCreatedAt());
    }

    @Test
    void incrementLikesAddsOneEachCall() {
        Post post = new Post("p1", "u1", "t", "daily", "c", "🙂", "n", 0,
                Instant.parse("2026-06-20T00:00:00Z"));

        post.incrementLikes();
        assertEquals(1, post.getLikes());
        post.incrementLikes();
        assertEquals(2, post.getLikes());
    }

    @Test
    void commentExposesAllConstructorFields() {
        Instant now = Instant.parse("2026-06-20T01:00:00Z");
        Comment comment = new Comment("c1", "p1", "author", "empathic", "body", now);

        assertEquals("c1", comment.getId());
        assertEquals("p1", comment.getPostId());
        assertEquals("author", comment.getAuthor());
        assertEquals("empathic", comment.getRole());
        assertEquals("body", comment.getContent());
        assertEquals(now, comment.getCreatedAt());
    }
}
