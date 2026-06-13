package com.tainted.community;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class CommunityIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4").withDatabaseName("community");

    @Container
    static KafkaContainer kafka =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    private final ObjectMapper objectMapper = new ObjectMapper();

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", mysql::getJdbcUrl);
        r.add("spring.datasource.username", mysql::getUsername);
        r.add("spring.datasource.password", mysql::getPassword);
        r.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @LocalServerPort
    int port;

    @BeforeEach
    void setUp() {
        RestAssured.port = port;
    }

    private KafkaConsumer<String, String> newConsumer(String topic) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + topic + "-" + System.nanoTime());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        KafkaConsumer<String, String> consumer = new KafkaConsumer<String, String>(props);
        consumer.subscribe(Collections.singletonList(topic));
        return consumer;
    }

    private Map<String, Object> pollOne(KafkaConsumer<String, String> consumer) throws Exception {
        long deadline = System.currentTimeMillis() + 20000L;
        while (System.currentTimeMillis() < deadline) {
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
            for (ConsumerRecord<String, String> record : records) {
                @SuppressWarnings("unchecked")
                Map<String, Object> parsed = objectMapper.readValue(record.value(), HashMap.class);
                return parsed;
            }
        }
        return null;
    }

    @Test
    void createPostReturns201AndPublishesPostCreatedAndMoodLogged() throws Exception {
        KafkaConsumer<String, String> postConsumer = newConsumer("post.created");
        KafkaConsumer<String, String> moodConsumer = newConsumer("mood.logged");
        try {
            String postId = given().contentType(ContentType.JSON)
                    .body("{\"userId\":\"user-1\",\"title\":\"t\",\"category\":\"career\","
                            + "\"content\":\"c\",\"moodEmoji\":\"😔\",\"nickname\":\"nick\"}")
                    .when().post("/internal/posts")
                    .then().statusCode(201)
                    .body("postId", not(emptyOrNullString()))
                    .extract().path("postId");

            Map<String, Object> postEvent = pollOne(postConsumer);
            assertNotNull(postEvent, "post.created 메시지가 발행되어야 한다");
            assertEquals(postId, postEvent.get("postId"));
            assertEquals("user-1", postEvent.get("userId"));
            assertEquals("career", postEvent.get("category"));

            Map<String, Object> moodEvent = pollOne(moodConsumer);
            assertNotNull(moodEvent, "mood.logged 메시지가 발행되어야 한다");
            assertEquals("community", moodEvent.get("source"));
            assertEquals("user-1", moodEvent.get("userId"));
        } finally {
            postConsumer.close();
            moodConsumer.close();
        }
    }

    @Test
    void addCommentPublishesCommentCreatedWithPostAuthorUserId() throws Exception {
        String postId = given().contentType(ContentType.JSON)
                .body("{\"userId\":\"author-9\",\"title\":\"t\",\"category\":\"mental\","
                        + "\"content\":\"c\",\"moodEmoji\":\"😡\",\"nickname\":\"nick\"}")
                .when().post("/internal/posts")
                .then().statusCode(201)
                .extract().path("postId");

        KafkaConsumer<String, String> commentConsumer = newConsumer("comment.created");
        try {
            given().contentType(ContentType.JSON)
                    .body("{\"author\":\"공감 수현\",\"role\":\"empathic\",\"content\":\"힘내세요\"}")
                    .when().post("/internal/posts/" + postId + "/comments")
                    .then().statusCode(201)
                    .body("postId", equalTo(postId))
                    .body("role", equalTo("empathic"));

            Map<String, Object> commentEvent = pollOne(commentConsumer);
            assertNotNull(commentEvent, "comment.created 메시지가 발행되어야 한다");
            assertEquals(postId, commentEvent.get("postId"));
            assertEquals("author-9", commentEvent.get("postAuthorUserId"));
            assertEquals("empathic", commentEvent.get("role"));
        } finally {
            commentConsumer.close();
        }
    }

    @Test
    void likeIncrementsAndGetReflectsIt() {
        String postId = given().contentType(ContentType.JSON)
                .body("{\"userId\":\"user-2\",\"title\":\"t\",\"category\":\"daily\","
                        + "\"content\":\"c\",\"moodEmoji\":\"🙂\",\"nickname\":\"nick\"}")
                .when().post("/internal/posts")
                .then().statusCode(201)
                .extract().path("postId");

        given().when().post("/internal/posts/" + postId + "/like")
                .then().statusCode(200)
                .body("likes", equalTo(1));

        given().when().get("/internal/posts/" + postId)
                .then().statusCode(200)
                .body("likes", greaterThanOrEqualTo(1));
    }
}
