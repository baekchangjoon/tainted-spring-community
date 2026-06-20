package com.tainted.community.error;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/** ProblemResponse(RFC 7807 본문)와 PostNotFoundException 의 값 노출/메시지 전달 검증. */
class ErrorTypesTest {

    @Test
    void problemResponseExposesAllFields() {
        ProblemResponse body = new ProblemResponse("about:blank", "Post not found", 404, "missing id");
        assertEquals("about:blank", body.getType());
        assertEquals("Post not found", body.getTitle());
        assertEquals(404, body.getStatus());
        assertEquals("missing id", body.getDetail());
    }

    @Test
    void postNotFoundExceptionCarriesMessage() {
        PostNotFoundException ex = new PostNotFoundException("post not found: x");
        assertEquals("post not found: x", ex.getMessage());
    }

    @Test
    void postNotFoundExceptionIsRuntimeException() {
        PostNotFoundException ex = new PostNotFoundException("y");
        assertSame(RuntimeException.class, ex.getClass().getSuperclass());
    }
}
