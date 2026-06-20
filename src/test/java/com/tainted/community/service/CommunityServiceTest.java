package com.tainted.community.service;

import com.tainted.community.domain.Comment;
import com.tainted.community.domain.CommentRepository;
import com.tainted.community.domain.Post;
import com.tainted.community.domain.PostRepository;
import com.tainted.community.error.PostNotFoundException;
import com.tainted.community.event.CommunityEventPublisher;
import com.tainted.community.id.IdGenerator;
import com.tainted.community.web.dto.CommentResponse;
import com.tainted.community.web.dto.CreateCommentRequest;
import com.tainted.community.web.dto.CreatePostRequest;
import com.tainted.community.web.dto.CreatePostResponse;
import com.tainted.community.web.dto.LikeResponse;
import com.tainted.community.web.dto.PostResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CommunityService 순수 단위 테스트(Mockito). 레포지토리/이벤트 퍼블리셔/ID 생성기/Clock 을
 * 모두 대역으로 교체해 서비스의 분기·이벤트 발행·예외 경로를 결정론적으로 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class CommunityServiceTest {

    @Mock PostRepository postRepository;
    @Mock CommentRepository commentRepository;
    @Mock CommunityEventPublisher eventPublisher;
    @Mock IdGenerator idGenerator;

    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-06-20T00:00:00Z"), ZoneOffset.UTC);

    private CommunityService service;

    @BeforeEach
    void setUp() {
        service = new CommunityService(postRepository, commentRepository, eventPublisher, idGenerator, fixedClock);
    }

    @Test
    void createPostPersistsPublishesTwoEventsAndReturnsId() {
        when(idGenerator.newId()).thenReturn("post-id-1");
        CreatePostRequest req = new CreatePostRequest();
        req.setUserId("user-1");
        req.setTitle("title");
        req.setCategory("career");
        req.setContent("content");
        req.setMoodEmoji("😔");
        req.setNickname("nick");

        CreatePostResponse resp = service.createPost(req);

        assertEquals("post-id-1", resp.getPostId());

        ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
        verify(postRepository).saveAndFlush(captor.capture());
        Post saved = captor.getValue();
        assertEquals("post-id-1", saved.getId());
        assertEquals("user-1", saved.getUserId());
        assertEquals("career", saved.getCategory());
        assertEquals(0, saved.getLikes());
        assertEquals(Instant.parse("2026-06-20T00:00:00Z"), saved.getCreatedAt());

        verify(eventPublisher).publishPostCreated(saved);
        verify(eventPublisher).publishMoodLogged(saved);
    }

    @Test
    void listPostsMapsAllFieldsAndPreservesOrder() {
        Post p1 = new Post("id-1", "u1", "t1", "career", "c1", "😔", "n1", 3,
                Instant.parse("2026-06-20T10:00:00Z"));
        Post p2 = new Post("id-2", "u2", "t2", "daily", "c2", "🙂", "n2", 0,
                Instant.parse("2026-06-19T10:00:00Z"));
        when(postRepository.findAllByOrderByCreatedAtDesc()).thenReturn(Arrays.asList(p1, p2));

        List<PostResponse> responses = service.listPosts();

        assertEquals(2, responses.size());
        PostResponse r1 = responses.get(0);
        assertEquals("id-1", r1.getId());
        assertEquals("u1", r1.getUserId());
        assertEquals("t1", r1.getTitle());
        assertEquals("career", r1.getCategory());
        assertEquals("c1", r1.getContent());
        assertEquals("😔", r1.getMoodEmoji());
        assertEquals("n1", r1.getNickname());
        assertEquals(3, r1.getLikes());
        assertEquals("2026-06-20T10:00:00Z", r1.getCreatedAt());
        assertEquals("id-2", responses.get(1).getId());
    }

    @Test
    void getPostReturnsMappedResponseWhenFound() {
        Post post = new Post("id-9", "u9", "t9", "mental", "c9", "😡", "n9", 5,
                Instant.parse("2026-06-18T08:00:00Z"));
        when(postRepository.findById("id-9")).thenReturn(Optional.of(post));

        PostResponse resp = service.getPost("id-9");

        assertEquals("id-9", resp.getId());
        assertEquals(5, resp.getLikes());
        assertEquals("2026-06-18T08:00:00Z", resp.getCreatedAt());
    }

    @Test
    void getPostThrowsWhenMissing() {
        when(postRepository.findById("missing")).thenReturn(Optional.empty());

        PostNotFoundException ex = assertThrows(PostNotFoundException.class, () -> service.getPost("missing"));
        assertTrue(ex.getMessage().contains("missing"));
    }

    @Test
    void addCommentPersistsPublishesWithPostAuthorAndReturnsResponse() {
        Post post = new Post("post-7", "author-7", "t", "relationship", "c", "😢", "nick", 0,
                Instant.parse("2026-06-20T00:00:00Z"));
        when(postRepository.findById("post-7")).thenReturn(Optional.of(post));
        when(idGenerator.newId()).thenReturn("comment-1");
        CreateCommentRequest req = new CreateCommentRequest();
        req.setAuthor("공감수현");
        req.setRole("empathic");
        req.setContent("힘내세요");

        CommentResponse resp = service.addComment("post-7", req);

        assertEquals("comment-1", resp.getCommentId());
        assertEquals("post-7", resp.getPostId());
        assertEquals("empathic", resp.getRole());

        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentRepository).saveAndFlush(captor.capture());
        Comment saved = captor.getValue();
        assertEquals("comment-1", saved.getId());
        assertEquals("post-7", saved.getPostId());
        assertEquals("empathic", saved.getRole());

        verify(eventPublisher).publishCommentCreated(saved, "author-7");
    }

    @Test
    void addCommentThrowsAndPublishesNothingWhenPostMissing() {
        when(postRepository.findById("nope")).thenReturn(Optional.empty());
        CreateCommentRequest req = new CreateCommentRequest();
        req.setAuthor("a");
        req.setRole("analytical");
        req.setContent("c");

        assertThrows(PostNotFoundException.class, () -> service.addComment("nope", req));

        verify(commentRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).publishCommentCreated(any(), any());
    }

    @Test
    void likeIncrementsLikesPersistsAndReturnsNewCount() {
        Post post = new Post("post-5", "u5", "t", "daily", "c", "🙂", "nick", 2,
                Instant.parse("2026-06-20T00:00:00Z"));
        when(postRepository.findById("post-5")).thenReturn(Optional.of(post));

        LikeResponse resp = service.like("post-5");

        assertEquals("post-5", resp.getPostId());
        assertEquals(3, resp.getLikes());
        verify(postRepository).saveAndFlush(post);
    }

    @Test
    void likeThrowsWhenPostMissing() {
        when(postRepository.findById("ghost")).thenReturn(Optional.empty());

        assertThrows(PostNotFoundException.class, () -> service.like("ghost"));
        verify(postRepository, never()).saveAndFlush(any());
    }
}
