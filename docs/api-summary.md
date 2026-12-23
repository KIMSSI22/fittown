# FitTown API 명세서 (요약)

대전 행정동의 생활 인프라를 분석해 동네를 추천하는 FitTown 백엔드의 REST API 목록이다.
요청, 응답 필드와 에러는 [상세 명세서](./api.md)에 있다.

- 기준일: 2026-12-23 (`master` 브랜치)
- API 수: 39개

## 1. 공통 사항

| 항목 | 내용 |
|---|---|
| 기본 주소 | `http://localhost:8080` (로컬) |
| 형식 | JSON (UTF-8) |
| 인증 | `Authorization: Bearer {accessToken}` |
| 토큰 재발급 | Refresh Token 쿠키(`HttpOnly`)로 `POST /api/auth/refresh` 호출 |
| 좌표 | WGS84 위도(`lat`), 경도(`lng`) |
| 중요도(`weights`) | 편의점, 정류장, 병원, 공원, 음식점, 안전 6개 항목. 1(하), 2(중), 3(상) |

에러 응답은 모두 같은 형식이다.

```json
{ "code": "INVALID_INPUT", "message": "입력값이 올바르지 않습니다" }
```

| HTTP | code | 뜻 |
|---|---|---|
| 400 | `INVALID_INPUT` | 입력값이 잘못됨 |
| 401 | `LOGIN_REQUIRED` | 로그인하지 않았거나 토큰이 만료됨 |
| 401 | `LOGIN_FAILED` | 아이디 또는 비밀번호가 틀림 |
| 403 | `FORBIDDEN` | 권한 없음 |
| 404 | `NOT_FOUND` | 대상이 없음 |
| 405 | `METHOD_NOT_ALLOWED` | 지원하지 않는 HTTP 메서드 |
| 409 | `DUPLICATE` | 중복 |
| 429 | `TOO_MANY_REQUESTS` | 하루 AI 사용 횟수를 모두 씀 |
| 500 | `INTERNAL_ERROR` | 서버 오류 |
| 502 | `EXTERNAL_API_ERROR` | 외부 API(TMAP, AI, 카카오) 실패 |

## 2. API 목록

로그인 표기: **O** 필요, **X** 불필요, **△** 없어도 되지만 있으면 수정/삭제 가능 여부를 함께 준다.

### 인증, 회원

| 기능 | 메서드 | 주소 | 로그인 | 설명 |
|---|---|---|---|---|
| 회원가입 | POST | `/api/auth/signup` | X | 아이디, 비밀번호, 닉네임, 이메일(선택)로 가입 |
| 아이디 중복 확인 | GET | `/api/auth/check-login-id` | X | 쓸 수 있는 아이디인지 확인 |
| 닉네임 중복 확인 | GET | `/api/auth/check-nickname` | X | 쓸 수 있는 닉네임인지 확인 |
| 로그인 | POST | `/api/auth/login` | X | Access Token과 Refresh Token 쿠키 발급 |
| 토큰 재발급 | POST | `/api/auth/refresh` | X | 쿠키로 두 토큰을 새로 발급 |
| 로그아웃 | POST | `/api/auth/logout` | X | Refresh Token 폐기 |
| 내 정보 조회 | GET | `/api/users/me` | O | 아이디, 닉네임, 이메일, 권한 |
| 내 정보 수정 | PUT | `/api/users/me` | O | 닉네임, 이메일, 비밀번호 변경 |
| 회원 탈퇴 | DELETE | `/api/users/me` | O | 현재 비밀번호 확인 후 탈퇴 |
| 내 가중치 조회 | GET | `/api/users/me/weights` | O | 저장한 중요도. 없으면 204 |
| 내 가중치 저장 | PUT | `/api/users/me/weights` | O | 중요도 6개 저장 (덮어쓰기) |

### 지역 추천, 비교

| 기능 | 메서드 | 주소 | 로그인 | 설명 |
|---|---|---|---|---|
| 시도 목록 | GET | `/api/regions/sidos` | X | 시도 코드와 이름 |
| 시군구 목록 | GET | `/api/regions/sigungus` | X | 시도에 속한 시군구 |
| 행정동 목록 | GET | `/api/regions/dongs` | X | 시군구에 속한 행정동 |
| 동네 추천 | POST | `/api/regions/recommend` | X | 중요도로 점수를 계산해 상위 5개 동 반환 |
| 저장한 지역 목록 | GET | `/api/saved-regions` | O | 최근 저장 순 |
| 지역 저장 | POST | `/api/saved-regions` | O | 최대 10개 |
| 지역 저장 해제 | DELETE | `/api/saved-regions/{admCode}` | O | 저장 목록에서 삭제 |
| 두 지역 비교 | POST | `/api/saved-regions/compare` | O | 저장한 지역 두 곳의 점수 비교와 AI 설명 |
| 자연어 조건 해석 | POST | `/api/ai/conditions` | O | 원하는 동네를 쓴 문장을 중요도 6개로 변환 |
| 챗봇 질문 | POST | `/api/ai/chat` | O | 장소나 조건으로 동네 추천, 자동차 이동 시간 답변 |
| 챗봇 추천 동 정보 | GET | `/api/ai/chat/regions/{admCode}` | O | 추천한 동을 지도에 그릴 경계와 시설 수 |

### 지도, 위치 분석, 길찾기

| 기능 | 메서드 | 주소 | 로그인 | 설명 |
|---|---|---|---|---|
| 시설 조회 | GET | `/api/infra/facilities` | X | 지도 영역 안의 시설. 최대 2,000개 |
| 위치 분석 | POST | `/api/locations/analyze` | X | 한 지점의 가까운 시설, 안전 등급, 총점 |
| 저장한 위치 목록 | GET | `/api/users/me/locations` | O | 최근 저장 순 |
| 위치 저장 | POST | `/api/users/me/locations` | O | 이름과 좌표 저장. 최대 10개 |
| 저장한 위치 삭제 | DELETE | `/api/users/me/locations/{id}` | O | 내 위치만 삭제 |
| 두 위치 비교 | POST | `/api/users/me/locations/compare` | O | 저장한 위치 두 곳의 분석 비교와 AI 설명 |
| 도보 길찾기 | POST | `/api/routes/walk` | X | 안전 우선, 거리 우선, 큰 길 우선 경로 3개 |

### 게시판

| 기능 | 메서드 | 주소 | 로그인 | 설명 |
|---|---|---|---|---|
| 게시글 목록 | GET | `/api/posts` | X | 말머리, 지역, 검색어로 조회. 페이지 단위 |
| 게시글 상세 | GET | `/api/posts/{id}` | △ | 본문 조회. 조회수 증가 |
| 게시글 작성 | POST | `/api/posts` | O | 공지는 관리자만 |
| 게시글 수정 | PUT | `/api/posts/{id}` | O | 작성자만 |
| 게시글 삭제 | DELETE | `/api/posts/{id}` | O | 작성자와 관리자 |
| 댓글 목록 | GET | `/api/posts/{postId}/comments` | △ | 댓글과 대댓글. 페이지 단위 |
| 댓글 작성 | POST | `/api/posts/{postId}/comments` | O | 대댓글은 1단계까지 |
| 댓글 수정 | PUT | `/api/comments/{id}` | O | 작성자만 |
| 댓글 삭제 | DELETE | `/api/comments/{id}` | O | 작성자와 관리자 |

### 기타

| 기능 | 메서드 | 주소 | 로그인 | 설명 |
|---|---|---|---|---|
| 서버 상태 확인 | GET | `/api/health` | X | 서버가 켜져 있는지 확인 |
