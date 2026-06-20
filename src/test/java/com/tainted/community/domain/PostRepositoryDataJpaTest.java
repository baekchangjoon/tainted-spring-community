package com.tainted.community.domain;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PostRepository 커스텀 쿼리 슬라이스 테스트(@DataJpaTest, H2 인메모리).
 * findAllByOrderByCreatedAtDesc 의 정렬 계약을 실제 Hibernate 위에서 검증한다.
 * MySQL 컨테이너 없이 결정론적으로 도는 슬라이스라 CI 부담이 없다.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@TestPropertySource(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.datasource.url=jdbc:h2:mem:communitydb;DB_CLOSE_DELAY=-1"
})
class PostRepositoryDataJpaTest {

    @Autowired PostRepository postRepository;

    private Post post(String id, String createdAt) {
        return new Post(id, "u-" + id, "title-" + id, "daily", "content", "🙂", "nick", 0,
                Instant.parse(createdAt));
    }

    @Test
    void findAllByOrderByCreatedAtDescReturnsNewestFirst() {
        postRepository.saveAndFlush(post("a", "2026-06-18T00:00:00Z"));
        postRepository.saveAndFlush(post("b", "2026-06-20T00:00:00Z"));
        postRepository.saveAndFlush(post("c", "2026-06-19T00:00:00Z"));

        List<Post> result = postRepository.findAllByOrderByCreatedAtDesc();

        assertEquals(Arrays.asList("b", "c", "a"),
                result.stream().map(Post::getId).collect(java.util.stream.Collectors.toList()));
    }

    @Test
    void findAllByOrderByCreatedAtDescIsEmptyWhenNoPosts() {
        assertTrue(postRepository.findAllByOrderByCreatedAtDesc().isEmpty());
    }

    @Test
    void savedPostIsRetrievableById() {
        postRepository.saveAndFlush(post("z", "2026-06-20T00:00:00Z"));

        Optional<Post> found = postRepository.findById("z");
        assertTrue(found.isPresent());
        assertEquals("title-z", found.get().getTitle());
    }
}
