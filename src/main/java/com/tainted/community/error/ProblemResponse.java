package com.tainted.community.error;

/** RFC 7807 application/problem+json 본문. Boot 2.7 에는 내장 ProblemDetail 이 없어 직접 정의. */
public class ProblemResponse {

    private final String type;
    private final String title;
    private final int status;
    private final String detail;

    public ProblemResponse(String type, String title, int status, String detail) {
        this.type = type;
        this.title = title;
        this.status = status;
        this.detail = detail;
    }

    public String getType() { return type; }
    public String getTitle() { return title; }
    public int getStatus() { return status; }
    public String getDetail() { return detail; }
}
