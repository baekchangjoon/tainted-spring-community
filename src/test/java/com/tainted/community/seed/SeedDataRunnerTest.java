package com.tainted.community.seed;

import com.tainted.community.domain.Post;
import com.tainted.community.domain.PostRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** SeedDataRunner 단위 테스트. idempotent(이미 존재 시 미삽입) 및 12개 시드 삽입을 검증. */
@ExtendWith(MockitoExtension.class)
class SeedDataRunnerTest {

    @Mock PostRepository postRepository;

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-06-20T00:00:00Z"), ZoneOffset.UTC);

    @Test
    void insertsTwelveSeedsWhenNonePresent() {
        when(postRepository.existsById(anyString())).thenReturn(false);

        new SeedDataRunner(postRepository, fixedClock).run();

        ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository, org.mockito.Mockito.times(12)).save(captor.capture());
        List<Post> saved = captor.getAllValues();
        assertEquals("seed-1", saved.get(0).getId());
        assertEquals("career", saved.get(0).getCategory());
        assertEquals(0, saved.get(0).getLikes());
        assertEquals(Instant.parse("2026-06-20T00:00:00Z"), saved.get(0).getCreatedAt());
        assertEquals("seed-12", saved.get(11).getId());
        // 모든 시드는 5개 카테고리 중 하나에 속한다.
        for (Post p : saved) {
            assertTrue(Arrays.asList("career", "mental", "relationship", "family", "daily")
                    .contains(p.getCategory()));
        }
    }

    @Test
    void skipsSeedsThatAlreadyExist() {
        // seed-1 만 이미 존재 → 나머지 11개만 삽입된다.
        when(postRepository.existsById(anyString())).thenReturn(false);
        when(postRepository.existsById("seed-1")).thenReturn(true);

        new SeedDataRunner(postRepository, fixedClock).run();

        verify(postRepository, never()).save(org.mockito.ArgumentMatchers.argThat(
                p -> "seed-1".equals(p.getId())));
        verify(postRepository, org.mockito.Mockito.times(11)).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void insertsNothingWhenAllExist() {
        when(postRepository.existsById(anyString())).thenReturn(true);

        new SeedDataRunner(postRepository, fixedClock).run();

        verify(postRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
