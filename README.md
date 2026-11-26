# spring-board

> 개인 프로젝트 · 2025.08 ~ 2026.02
> Spring Boot 게시판 REST API — JWT 인증, Redis 토큰 관리, 댓글·좋아요

## 기술 스택

| 분류 | 기술 |
|---|---|
| Language / Framework | Java 17, Spring Boot 3.5.5 |
| Persistence | Spring Data JPA, MySQL |
| Auth | Spring Security, JWT (JJWT 0.11.5) |
| Cache / Token | Redis |
| View | Thymeleaf |
| Infra | Docker Compose (Redis) |
| Review | CodeRabbit (PR 자동 리뷰) |

## 구조

```
com.kms.springboard
├── auth/      # 로그인·로그아웃·토큰 재발급, JWT 필터, Redis 토큰 저장소
├── member/    # 회원가입·조회
├── post/      # 게시글 CRUD
├── comment/   # 댓글 CRUD, 사용자별 댓글 조회
├── like/      # 좋아요 토글·개수
├── security/  # UserDetailsService
├── config/    # SecurityConfig, RedisConfig
└── common/    # ApiResponse, SecurityUtils
```

## API

| 도메인 | Method · Path |
|---|---|
| 회원 | `POST /api/users/register`, `GET /api/users/{userId}` |
| 인증 | `POST /api/auth/login`, `POST /api/auth/logout`, `POST /api/auth/refresh` |
| 게시글 | `GET/POST /api/boards`, `GET/PUT/DELETE /api/boards/{boardId}` |
| 댓글 | `POST/GET /api/boards/{boardId}/comments`, `PUT/DELETE /api/boards/{boardId}/{commentId}`, `GET /api/boards/{boardId}/users/{userId}` |
| 좋아요 | `POST /api/boards/{boardId}/like`, `GET /api/boards/{boardId}/like/count`, `GET /api/boards/{boardId}/likes`, `GET /api/users/{userId}/likes` |

## 인증 설계

| 항목 | 구현 |
|---|---|
| Access Token | JWT, `Authorization` 헤더로만 받음 (쿠키 인증은 CSRF 보호가 필요해 사용하지 않음) |
| Refresh Token | **HttpOnly + Secure + SameSite=Strict 쿠키**(`REFRESH_TOKEN`, path `/api/auth`)로만 전달하고 응답 body에는 넣지 않음. Redis에 `refresh_token:{userId}` 키로 만료시간과 함께 저장 |
| 토큰 타입 구분 | 두 토큰에 `typ` 클레임(`access`/`refresh`)을 넣어, refresh token을 Bearer access token으로 쓰지 못하게 함 |
| 재발급 | 쿠키의 Refresh Token을 Redis 저장값과 비교 후 재발급 (rotation) |
| 로그아웃 | Redis Refresh Token 삭제 + Access Token을 `blacklist:{token}`으로 등록, 인증 필터가 블랙리스트를 확인 → 만료 전 토큰 재사용 차단 |
| 로그인 실패 | 없는 아이디와 틀린 비밀번호를 같은 메시지로 응답해 아이디 존재 여부를 노출하지 않음 |
| 에러 응답 | `GlobalExceptionHandler`에서 401/403/404/409/400을 공통 `ApiResponse` 포맷으로 응답 |

## 좋아요

- `(board_id, user_id)` **유니크 제약**(`uk_likes_board_user`)으로 한 사용자가 같은 글에 중복으로 좋아요를 누르지 못하게 DB에서 막는다
- 토글 방식: 이미 있으면 취소, 없으면 추가. 같은 사용자의 동시 요청은 유니크 제약 위반 → 409
- 좋아요 수는 Redis에 TTL 캐시, 없으면 DB `count` 후 캐싱. 좋아요가 바뀌면 **커밋 후** 캐시를 지우고 다음 조회에서 다시 센다 (캐시가 없을 때 `INCR`하면 실제 개수와 무관하게 1부터 시작하는 문제를 피함)
- 게시글 삭제 시 댓글·좋아요를 먼저 지우고 글을 삭제

## 진행 기록

- 2025.09: 회원·게시글 → 코드 리뷰 반영(REST API 전환) → 댓글 CRUD → JWT 로그인 → Redis 토큰·블랙리스트 → 좋아요
- 2026.02: Board–Member FK로 DB 설계 수정, 쿠키 처리를 Controller로 이동, `SecurityUtils` 추가, Security URL·HTTP 메서드 매핑 수정
- 2026.11: 전체 코드 리뷰 후 수정 — 로그아웃 블랙리스트 미동작(조건식 `!` 누락 + 필터에서 블랙리스트 미확인), refresh token의 access 사용 차단, 회원가입 경로 인증 요구 해제, 좋아요 캐시 개수 오류, 댓글·좋아요가 있는 글 삭제 실패, 목록 N+1, 같은 경로의 좋아요 API 2개, 토큰 로그 출력, BASE64가 아닌 JWT secret에서 기동 실패 등

## 개선할 점

- 좋아요 캐시: 커밋 직전에 DB를 읽은 조회가 캐시 삭제 뒤에 이전 값을 쓰는 좁은 경합이 남아 있다(TTL로 회복)
- 블랙리스트 TTL이 남은 만료 시간이 아니라 access token 전체 수명으로 고정되어 있다
- 테스트: 인증 필터·로그아웃·로그인 실패·좋아요 캐시·보안 설정은 단위/`@WebMvcTest`로 검증. DB·Redis를 띄우는 통합 테스트(Testcontainers)는 아직 없다

## 실행

```bash
docker compose up -d      # Redis
# 환경변수: DB_USERNAME, DB_PASSWORD, JWT_SECRET(32바이트 이상)
./gradlew bootRun
./gradlew test --tests '*Test'   # DB·Redis 없이 도는 테스트 (contextLoads는 MySQL·Redis 필요)
```
