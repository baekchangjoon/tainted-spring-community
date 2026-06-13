# community-service — 익명 커뮤니티 게시판 마이크로서비스

> tainted-spring MSA 테스트베드의 일부. 익명 게시글·댓글·좋아요를 처리하고 Kafka 이벤트를 발행합니다.

전체 시스템: [baekchangjoon/tainted-spring-msa](https://github.com/baekchangjoon/tainted-spring-msa)

---

## 역할

- 카테고리별 익명 게시글 작성·조회
- 역할(role) 기반 댓글 작성
- 게시글 좋아요
- Kafka 이벤트 발행: `post.created` / `comment.created` / `mood.logged`

---

## 기술 스택

| 항목 | 버전 / 비고 |
|---|---|
| Java | **1.8 (레거시)** — `javax.*` 패키지, plain class(record/var 미사용) |
| Spring Boot | **2.7.18 (레거시)** |
| Spring Data JPA | Hibernate 5 |
| Spring Kafka | 이벤트 발행 전용 |
| MySQL | 8.x, 데이터베이스명 `community` |
| springdoc-openapi | **1.x** (`/swagger-ui.html`) |
| 에러 응답 | manual RFC 7807 (`ProblemResponse`) |
| 포트 | **8085** |
| 컨테이너 이미지 | `tainted-spring/community:0.1.0` |

---

## 빌드 & 테스트

> 통합 테스트는 **Testcontainers(MySQL + Kafka)** 를 사용하므로 **Docker 데몬이 필요**합니다.

```bash
# Java 8 환경 지정 후 전체 빌드·테스트
export JAVA_HOME=$(/usr/libexec/java_home -v 1.8)
mvn verify
```

테스트는 RestAssured 로 작성된 5개의 통합 테스트를 포함합니다.

---

## 주요 API

모든 엔드포인트는 `/internal` 접두사를 사용합니다.

| 메서드 | 경로 | 설명 |
|---|---|---|
| `POST` | `/internal/posts` | 게시글 작성 |
| `GET` | `/internal/posts` | 게시글 목록 조회 |
| `GET` | `/internal/posts/{id}` | 게시글 단건 조회 |
| `POST` | `/internal/posts/{id}/comments` | 댓글 작성 |
| `POST` | `/internal/posts/{id}/like` | 좋아요 |

### 게시글 작성

요청 본문 필드: `userId`, `title`, `category`, `content`, `moodEmoji`, `nickname`  
`category` 허용값: `relationship` | `career` | `family` | `mental` | `daily`

```bash
curl -s -X POST http://localhost:8085/internal/posts \
  -H "Content-Type: application/json" \
  -d '{
    "userId": "user-001",
    "title": "오늘 힘들었어요",
    "category": "mental",
    "content": "별거 아닌데 괜히 눈물이 나네요.",
    "moodEmoji": "😢",
    "nickname": "익명"
  }'
```

### 댓글 작성

요청 본문 필드: `author`, `role`, `content`  
`role` 허용값: `empathic` | `analytical` | `sincere` | `hopeful`

```bash
curl -s -X POST http://localhost:8085/internal/posts/{id}/comments \
  -H "Content-Type: application/json" \
  -d '{
    "author": "위로봇",
    "role": "empathic",
    "content": "많이 힘드셨겠어요. 충분히 그럴 수 있어요."
  }'
```

### 좋아요

```bash
curl -s -X POST http://localhost:8085/internal/posts/{id}/like
```

---

## 이벤트

| 토픽 | 발행 시점 | 주요 필드 |
|---|---|---|
| `post.created` | 게시글 작성 후 | `eventId`, `postId`, `userId`, `category`, `moodEmoji`, `occurredAt` |
| `comment.created` | 댓글 작성 후 | `eventId`, `postId`, `commentId`, `postAuthorUserId`, `role`, `occurredAt` |
| `mood.logged` | 게시글 작성 후 | `eventId`, `userId`, `source("community")`, `mood`, `score(0)`, `occurredAt` |

---

## 시드 데이터

`seed` 프로파일 활성화 시 애플리케이션 시작 시점에 약 12개의 게시글·댓글 데이터를 idempotent하게 적재합니다.

```bash
SPRING_PROFILES_ACTIVE=docker,seed java -jar community-service-0.1.0.jar
```

---

## Docker

이미지 태그: `tainted-spring/community:0.1.0`

```bash
# 이미지 빌드
docker build -t tainted-spring/community:0.1.0 .

# 단독 실행 (MySQL·Kafka 별도 필요)
docker run -p 8085:8085 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/community \
  -e SPRING_KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9092 \
  tainted-spring/community:0.1.0
```

전체 스택 실행은 [tainted-spring-msa](https://github.com/baekchangjoon/tainted-spring-msa) 루트의 `docker-compose.yml` 을 사용하세요.

---

## 라이선스

[MIT](LICENSE) © 2026 baekchangjoon
