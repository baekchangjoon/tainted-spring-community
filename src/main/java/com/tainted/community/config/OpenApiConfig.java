package com.tainted.community.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI communityOpenApi() {
        return new OpenAPI().info(new Info()
                .title("community-service API")
                .version("0.1.0")
                .description("익명 게시판 — 글/댓글/좋아요, post.created/comment.created/mood.logged 발행"));
    }
}
