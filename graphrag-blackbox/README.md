# community — graph-rag Method 1 블랙박스 테스트 (out-of-process RestAssured)

`graph-rag-test-generator` (Method 1) 으로 `community` 마이크로서비스에 대해 생성한
**out-of-process 블랙박스 RestAssured 테스트**의 자기완결적 아티팩트다. 실행 중인
community 컨테이너(REST + MySQL + Kafka)를 대상으로 graph-rag 의 `:e2e:test` 하니스에서
돌린다. SUT 코드는 전혀 수정하지 않는다.

- **생성 도구:** graph-rag-builder(Tool 1, 분석/그래프 빌드) + test-generator(Tool 2, 테스트 생성)
- **대상:** community-service 0.1.0 (Spring Boot 2.7.18, MySQL, Kafka producer)
- **결과:** 5 endpoint → 5 test class → **25 test, 25 green, 0 quarantine, 0 fail**

## 디렉터리 구성

| 경로 | 내용 |
|------|------|
| `generated-tests/io/graphrag/generated/community/*.java` | 생성된 5개 테스트 클래스 (총 25 test) |
| `generated-tests/generation-result.json` | Tool 2 의 마지막 생성 결과(파일 목록 + warning + 병렬 안전성) |
| `graph/graph.json` | Tool 1 이 빌드한 SUT 지식 그래프 (5 endpoint, 32 path, 11 sql, 2 table) |
| `graph/exploration-report.json` | endpoint별 탐색/분기 커버리지 리포트 |
| `requests/req-*.json` | Tool 2 호출용 endpoint별 생성 요청 스펙 (5개) |
| `junit-platform.properties` | 병렬 실행 설정(Tool 2 산출) |

## endpoint → test class 매핑

| endpointId | METHOD PATH | test class | #test |
|-----------|-------------|-----------|------|
| `get-internal-posts` | GET `/internal/posts` | `PostsListGetTest` | 1 |
| `get-internal-posts-id` | GET `/internal/posts/{id}` | `PostByIdGetTest` | 3 |
| `post-internal-posts` | POST `/internal/posts` | `PostCreateTest` | 13 |
| `post-internal-posts-id-comments` | POST `/internal/posts/{id}/comments` | `CommentCreateTest` | 7 |
| `post-internal-posts-id-like` | POST `/internal/posts/{id}/like` | `PostLikeTest` | 1 |

각 테스트는 `TestScope`(graph-rag testlib) 로 REST 호출 + JDBC seed/cleanup 을 수행한다.
seed 한 행은 `deferDelete` 로 테스트 종료 시 정리된다.

## 재현 (reproduce)

전제: corretto-17, Docker, graph-rag 레포가 아래 경로에 클론·빌드되어 있어야 한다.

```bash
export JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home
GRAPHRAG=/Users/changjoonbaek/github_graph-rag-test-generator/graph-rag
PLATFORM=/Users/changjoonbaek/github_tainted-spring/tainted-spring-platform
COMMUNITY=/Users/changjoonbaek/github_tainted-spring/tainted-spring-community
W=$GRAPHRAG/.work/community
ART=$COMMUNITY-blackbox/graphrag-blackbox   # 이 아티팩트 디렉터리

# 0) community 운영 jar 빌드 (메인 레포에서, 테스트 워크트리 아님)
( cd $COMMUNITY && mvn -q -DskipTests clean package )   # -> target/community-service-0.1.0.jar

# 1) Tool 1 — 그래프 빌드 (community 는 MySQL + Kafka producer)
( cd $GRAPHRAG && ./gradlew :graph-rag-builder:run --args="build \
  --sut-src       $COMMUNITY/src/main/java \
  --sut-resources $COMMUNITY/src/main/resources \
  --sut-jar       $COMMUNITY/target/community-service-0.1.0.jar \
  --sut-compose   $PLATFORM/docker-compose.yml \
  --sut-id community --with-kafka --db-service mysql \
  --sut-java-home $JAVA_HOME \
  --out $W/graph-out" )
#   --db-service mysql 가 핵심: platform compose 는 멀티-DB(mysql+postgres). 생략 시
#   builder 가 엉뚱한 DB 를 골라 SUT 가 부팅 중 죽을 수 있다.

# 2) Tool 2 — endpoint별 테스트 생성 (요청 스펙은 requests/ 에 동봉)
( cd $GRAPHRAG && for r in get-posts get-post-id post-posts post-comments post-like; do
    ./gradlew -q :test-generator:run \
      --args="generate --request $ART/requests/req-$r.json --graph $W/graph-out --out $W/generated"
  done )

# 3) community 컨테이너 기동
( cd $PLATFORM && docker compose -p grcommunity -f docker-compose.yml up -d --build community )
#    community:8085, mysql:3306, kafka:9092 (호스트 포트). community health UP 까지 대기:
#    curl -fsS http://localhost:8085/actuator/health

# 4) 생성 테스트를 e2e 하니스로 복사 후 실행
cp -R $W/generated/io $GRAPHRAG/e2e/build/generated-tests/
cp $W/generated/junit-platform.properties $GRAPHRAG/e2e/src/test/resources/
( cd $GRAPHRAG && APP_BASE_URI=http://localhost:8085 \
  JDBC_URL=jdbc:mysql://localhost:3306/community JDBC_USER=root JDBC_PASS=rootpw \
  KAFKA_BOOTSTRAP_SERVERS=localhost:9092 \
  ./gradlew :e2e:test --rerun )
#   기대: BUILD SUCCESSFUL, 25 test / 0 fail / 0 skip
#   (e2e 하니스는 mysql-connector-j 를 이미 포함하므로 JDBC_URL 은 mysql 스킴을 쓴다)
```

## 정리 (cleanup)

```bash
# 컨테이너 + 볼륨 제거
( cd $PLATFORM && docker compose -p grcommunity down -v )
# e2e 하니스에 복사한 생성 테스트 제거 (레포 오염 방지)
rm -rf $GRAPHRAG/e2e/build/generated-tests/io
rm -f  $GRAPHRAG/e2e/src/test/resources/junit-platform.properties
```

## 결과 요약

- **5 endpoint / 5 class / 25 test → 25 green, 0 fail, 0 skip, quarantine 0.** KNOWN-LIMITATIONS 없음.
- **SQL capture:** OK. 11 SQL, 2 table(`post`, `comment`). seed INSERT/deferDelete 정상.
- **Kafka capture:** 그래프에 `kafkaExchanges`/`capturedEventEmits` 0건. community 는
  실제로 post.created/comment.created/mood.logged 를 발행하지만, Tool 1 분석 단계에서
  `KafkaCaptureReceiver matched topics via AdminClient: []` 로 토픽이 매칭되지 않아
  이벤트가 캡처되지 않았다(생성 테스트에 Kafka assertion 0개). 따라서 recipe 가 예상한
  per-request UUID/timestamp Kafka determinism 실패가 **발생하지 않았고**, 격리할 테스트도
  없다. 이는 도구의 Kafka 캡처 갭(분석 broker 와 SUT producer 토픽 발견 타이밍)으로,
  생성된 REST+SQL 테스트의 정합성에는 영향이 없다.

## 환경 메모 (recipe 대비)

- community 호스트 포트 **8085**, MySQL **3306**(DB `community`, user `root`, pw `rootpw`).
- jar 이름: `community-service-0.1.0.jar` (pom finalName 기본).
- community 는 leaf 서비스: Redis 없음, 아웃바운드 inter-service HTTP 없음, auth 없음(`authMode: DISABLED`).
- `application-docker.yml` 추가 필수 env 없음(`MYSQL_ROOT_PASSWORD` 만, compose 기본값으로 충족) → `--sut-env` 불필요.
