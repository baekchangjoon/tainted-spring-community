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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CommunityService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final CommunityEventPublisher eventPublisher;
    private final IdGenerator idGenerator;
    private final Clock clock;

    public CommunityService(PostRepository postRepository,
                            CommentRepository commentRepository,
                            CommunityEventPublisher eventPublisher,
                            IdGenerator idGenerator,
                            Clock clock) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.eventPublisher = eventPublisher;
        this.idGenerator = idGenerator;
        this.clock = clock;
    }

    @Transactional
    public CreatePostResponse createPost(CreatePostRequest request) {
        Post post = new Post(
                idGenerator.newId(),
                request.getUserId(),
                request.getTitle(),
                request.getCategory(),
                request.getContent(),
                request.getMoodEmoji(),
                request.getNickname(),
                0,
                Instant.now(clock));
        postRepository.saveAndFlush(post);
        eventPublisher.publishPostCreated(post);
        eventPublisher.publishMoodLogged(post);
        return new CreatePostResponse(post.getId());
    }

    @Transactional(readOnly = true)
    public List<PostResponse> listPosts() {
        return postRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PostResponse getPost(String id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new PostNotFoundException("post not found: " + id));
        return toResponse(post);
    }

    @Transactional
    public CommentResponse addComment(String postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException("post not found: " + postId));
        Comment comment = new Comment(
                idGenerator.newId(),
                postId,
                request.getAuthor(),
                request.getRole(),
                request.getContent(),
                Instant.now(clock));
        commentRepository.saveAndFlush(comment);
        eventPublisher.publishCommentCreated(comment, post.getUserId());
        return new CommentResponse(comment.getId(), postId, comment.getRole());
    }

    @Transactional
    public LikeResponse like(String postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException("post not found: " + postId));
        post.incrementLikes();
        postRepository.saveAndFlush(post);
        return new LikeResponse(post.getId(), post.getLikes());
    }

    private PostResponse toResponse(Post post) {
        return new PostResponse(
                post.getId(),
                post.getUserId(),
                post.getTitle(),
                post.getCategory(),
                post.getContent(),
                post.getMoodEmoji(),
                post.getNickname(),
                post.getLikes(),
                post.getCreatedAt().toString());
    }
}
