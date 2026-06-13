package com.tainted.community.web.dto;

import javax.validation.constraints.NotBlank;

public class CreateCommentRequest {

    @NotBlank
    private String author;
    @NotBlank
    private String role;
    @NotBlank
    private String content;

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
