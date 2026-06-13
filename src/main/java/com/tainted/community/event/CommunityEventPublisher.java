package com.tainted.community.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tainted.community.domain.Comment;
import com.tainted.community.domain.Post;
import com.tainted.community.id.IdGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * community 가 발행하는 세 이벤트(post.created / comment.created / mood.logged)를
 * JSON 문자열로 Kafka 에 발행한다. 추적 헤더 없음, 페이로드는 자기완결적.
 */
@Component
public class CommunityEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final IdGenerator idGenerator;
    private final Clock clock;
    private final String postCreatedTopic;
    private final String commentCreatedTopic;
    private final String moodLoggedTopic;

    public CommunityEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                   ObjectMapper objectMapper,
                                   IdGenerator idGenerator,
                                   Clock clock,
                                   @Value("${community.topics.post-created}") String postCreatedTopic,
                                   @Value("${community.topics.comment-created}") String commentCreatedTopic,
                                   @Value("${community.topics.mood-logged}") String moodLoggedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.idGenerator = idGenerator;
        this.clock = clock;
        this.postCreatedTopic = postCreatedTopic;
        this.commentCreatedTopic = commentCreatedTopic;
        this.moodLoggedTopic = moodLoggedTopic;
    }

    /** post.created {eventId, postId, userId, category, moodEmoji, occurredAt} */
    public void publishPostCreated(Post post) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("eventId", idGenerator.newId());
        payload.put("postId", post.getId());
        payload.put("userId", post.getUserId());
        payload.put("category", post.getCategory());
        payload.put("moodEmoji", post.getMoodEmoji());
        payload.put("occurredAt", Instant.now(clock).toString());
        send(postCreatedTopic, post.getId(), payload);
    }

    /** mood.logged {eventId, userId, source, mood, score, occurredAt} (source='community', mood=moodEmoji, score=0) */
    public void publishMoodLogged(Post post) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("eventId", idGenerator.newId());
        payload.put("userId", post.getUserId());
        payload.put("source", "community");
        payload.put("mood", post.getMoodEmoji());
        payload.put("score", 0);
        payload.put("occurredAt", Instant.now(clock).toString());
        send(moodLoggedTopic, post.getUserId(), payload);
    }

    /** comment.created {eventId, postId, commentId, postAuthorUserId, role, occurredAt} */
    public void publishCommentCreated(Comment comment, String postAuthorUserId) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("eventId", idGenerator.newId());
        payload.put("postId", comment.getPostId());
        payload.put("commentId", comment.getId());
        payload.put("postAuthorUserId", postAuthorUserId);
        payload.put("role", comment.getRole());
        payload.put("occurredAt", Instant.now(clock).toString());
        send(commentCreatedTopic, comment.getPostId(), payload);
    }

    private void send(String topic, String key, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            kafkaTemplate.send(topic, key, json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to serialize event for topic " + topic, e);
        }
    }
}
