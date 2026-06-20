package com.tainted.community.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tainted.community.domain.Comment;
import com.tainted.community.domain.Post;
import com.tainted.community.id.IdGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CommunityEventPublisher 단위 테스트. KafkaTemplate 을 대역으로 두고, 각 이벤트의 토픽/키/
 * JSON 페이로드(필드 값)를 실제 ObjectMapper 직렬화 결과로 검증한다. 직렬화 실패 경로도 다룬다.
 */
@ExtendWith(MockitoExtension.class)
class CommunityEventPublisherTest {

    @Mock KafkaTemplate<String, String> kafkaTemplate;
    @Mock IdGenerator idGenerator;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-06-20T12:00:00Z"), ZoneOffset.UTC);

    private CommunityEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new CommunityEventPublisher(kafkaTemplate, objectMapper, idGenerator, fixedClock,
                "post.created", "comment.created", "mood.logged");
    }

    private Post samplePost() {
        return new Post("post-1", "user-1", "title", "career", "content", "😔", "nick", 0,
                Instant.parse("2026-06-20T12:00:00Z"));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> capturePayload(String expectedTopic, String expectedKey) throws Exception {
        ArgumentCaptor<String> topic = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> value = ArgumentCaptor.forClass(String.class);
        verify(kafkaTemplate).send(topic.capture(), key.capture(), value.capture());
        assertEquals(expectedTopic, topic.getValue());
        assertEquals(expectedKey, key.getValue());
        return objectMapper.readValue(value.getValue(), Map.class);
    }

    @Test
    void publishPostCreatedSendsExpectedTopicKeyAndPayload() throws Exception {
        when(idGenerator.newId()).thenReturn("evt-1");

        publisher.publishPostCreated(samplePost());

        Map<String, Object> payload = capturePayload("post.created", "post-1");
        assertEquals("evt-1", payload.get("eventId"));
        assertEquals("post-1", payload.get("postId"));
        assertEquals("user-1", payload.get("userId"));
        assertEquals("career", payload.get("category"));
        assertEquals("😔", payload.get("moodEmoji"));
        assertEquals("2026-06-20T12:00:00Z", payload.get("occurredAt"));
    }

    @Test
    void publishMoodLoggedUsesUserIdKeyAndCommunitySource() throws Exception {
        when(idGenerator.newId()).thenReturn("evt-2");

        publisher.publishMoodLogged(samplePost());

        Map<String, Object> payload = capturePayload("mood.logged", "user-1");
        assertEquals("evt-2", payload.get("eventId"));
        assertEquals("user-1", payload.get("userId"));
        assertEquals("community", payload.get("source"));
        assertEquals("😔", payload.get("mood"));
        assertEquals(0, payload.get("score"));
        assertEquals("2026-06-20T12:00:00Z", payload.get("occurredAt"));
    }

    @Test
    void publishCommentCreatedIncludesPostAuthorUserId() throws Exception {
        when(idGenerator.newId()).thenReturn("evt-3");
        Comment comment = new Comment("comment-9", "post-1", "author", "empathic", "text",
                Instant.parse("2026-06-20T12:00:00Z"));

        publisher.publishCommentCreated(comment, "author-user-77");

        Map<String, Object> payload = capturePayload("comment.created", "post-1");
        assertEquals("evt-3", payload.get("eventId"));
        assertEquals("post-1", payload.get("postId"));
        assertEquals("comment-9", payload.get("commentId"));
        assertEquals("author-user-77", payload.get("postAuthorUserId"));
        assertEquals("empathic", payload.get("role"));
        assertEquals("2026-06-20T12:00:00Z", payload.get("occurredAt"));
    }

    @Test
    void serializationFailureIsWrappedInIllegalStateException() throws Exception {
        ObjectMapper boom = org.mockito.Mockito.mock(ObjectMapper.class);
        when(boom.writeValueAsString(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new JsonProcessingException("boom") {});
        when(idGenerator.newId()).thenReturn("evt-x");
        CommunityEventPublisher failing = new CommunityEventPublisher(kafkaTemplate, boom, idGenerator,
                fixedClock, "post.created", "comment.created", "mood.logged");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> failing.publishPostCreated(samplePost()));
        assertTrue(ex.getMessage().contains("post.created"));
    }
}
