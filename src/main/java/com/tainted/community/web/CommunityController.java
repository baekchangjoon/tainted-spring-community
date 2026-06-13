package com.tainted.community.web;

import com.tainted.community.service.CommunityService;
import com.tainted.community.web.dto.CommentResponse;
import com.tainted.community.web.dto.CreateCommentRequest;
import com.tainted.community.web.dto.CreatePostRequest;
import com.tainted.community.web.dto.CreatePostResponse;
import com.tainted.community.web.dto.LikeResponse;
import com.tainted.community.web.dto.PostResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/internal/posts")
public class CommunityController {

    private final CommunityService communityService;

    public CommunityController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatePostResponse createPost(@Valid @RequestBody CreatePostRequest request) {
        return communityService.createPost(request);
    }

    @GetMapping
    public List<PostResponse> listPosts() {
        return communityService.listPosts();
    }

    @GetMapping("/{id}")
    public PostResponse getPost(@PathVariable String id) {
        return communityService.getPost(id);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable String id,
                                      @Valid @RequestBody CreateCommentRequest request) {
        return communityService.addComment(id, request);
    }

    @PostMapping("/{id}/like")
    public LikeResponse like(@PathVariable String id) {
        return communityService.like(id);
    }
}
