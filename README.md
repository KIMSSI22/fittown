# FitTown

**내 기준으로 고르는 동네 추천 서비스**

편의점, 정류장, 병원, 공원, 음식점, 안전의 중요도를 정하면 대전에서 나에게 맞는 동네를 추천합니다.

| 자료 | 링크 |
|---|---|
| 시연 영상 | [영상 보기](https://www.youtube.com/watch?v=KruTRYNKrJo) |
| 발표 자료 | [PDF 보기](docs/FitTown_최종발표_7팀_김민서_유채은.pdf) |
| API 명세서 | [요약](docs/api-summary.md) · [상세](docs/api.md) |
| ERD | [ERD 문서](docs/FitTown_ERD.md) |


## 폴더 구조

```
final_project/
    backend/            # Spring Boot 서버
    db/
        loader/         # 지역/인프라 데이터 적재 스크립트
        data/           # 원본 공공데이터 (git 제외)
    docs/               # 기획, 설계 문서
    frontend/           # 웹 화면
    .gitignore
    docker-compose.yml  # 로컬 개발용 DB (PostgreSQL + PostGIS)
    README.md
```
백엔드 구조는 backend/README.md 참고

## API 규칙

### 주소와 메서드

- 모든 API는 `/api`로 시작한다. (프론트 개발 서버가 `/api` 요청만 백엔드 8080으로 넘긴다)
- 기능 이름은 복수형 명사로 쓴다. 예: `regions`, `locations`, `posts`, `users`
- 조회는 `GET`, 생성과 복잡한 계산은 `POST`, 수정은 `PUT`, 삭제는 `DELETE`

| 하는 일 | 메서드와 주소 (예시) |
|---|---|
| 지역 추천 (중요도를 보내서 계산) | `POST /api/regions/recommend` |
| 저장한 지역 목록 | `GET /api/users/me/regions` |
| 지역 저장 / 삭제 | `POST /api/users/me/regions`, `DELETE /api/users/me/regions/{admCode}` |
| 위치 분석 | `POST /api/locations/analyze` |
| 게시글 목록 / 상세 | `GET /api/posts?page=0&size=20`, `GET /api/posts/{id}` |

### 데이터 형식

| 항목 | 규칙 | 예시 |
|---|---|---|
| JSON 필드 이름 | camelCase | `admCode`, `facilityCount` |
| 좌표 | 순서가 아니라 이름으로 주고받는다 | `{ "lat": 36.3504, "lng": 127.3845 }` |
| 날짜·시간 | ISO 8601 | `"2026-12-12T10:00:00+09:00"` |

DB(PostGIS)는 `(경도, 위도)`, 카카오 지도는 `LatLng(위도, 경도)` 순서다. 순서 변환은 백엔드에서만 한다.

### 응답 형식

| 상황 | HTTP 상태 | 본문 |
|---|---|---|
| 조회, 수정 성공 | 200 | 데이터를 그대로 반환 (`{ success, data }`로 감싸지 않음) |
| 생성 성공 | 201 | 만든 데이터 |
| 삭제 성공 | 204 | 없음 |
| 실패 (모든 경우) | 4xx, 5xx | `{ "code": "LOGIN_REQUIRED", "message": "로그인이 필요합니다" }` |

실패 응답의 `code` 목록 (`backend/.../common/exception/ErrorCode.java`)

| code | HTTP 상태 | 의미 |
|---|---|---|
| `INVALID_INPUT` | 400 | 입력값 오류, JSON 형식 오류, 필수 파라미터 누락 |
| `LOGIN_REQUIRED` | 401 | 로그인 필요 |
| `LOGIN_FAILED` | 401 | 로그인 실패 (아이디 또는 비밀번호 오류, 탈퇴한 계정) |
| `FORBIDDEN` | 403 | 권한 없음 (예: 남의 게시글 수정) |
| `NOT_FOUND` | 404 | 대상 없음, 없는 주소 |
| `METHOD_NOT_ALLOWED` | 405 | 지원하지 않는 요청 방식 |
| `DUPLICATE` | 409 | 중복 (아이디, 닉네임, 이미 저장한 지역) |
| `EXTERNAL_API_ERROR` | 502 | 외부 API(TMAP, LLM, 카카오) 호출 실패 |
| `INTERNAL_ERROR` | 500 | 예상하지 못한 서버 오류 |

새 오류가 필요하면 `ErrorCode`에 추가하고 이 표도 함께 고친다.

### 프론트에서 API 호출

- API 함수는 기능별 파일로 나눈다. 예: `src/api/region.js`, `src/api/location.js`
- 모든 요청은 `src/api/http.js`의 axios 인스턴스로 보낸다. (`baseURL: '/api'`)
- 오류는 인터셉터가 `{ status, code, message }`로 바꿔서 넘긴다. 화면에서는 `message`를 그대로 보여 주고, 필요하면 `code`로 분기한다.

```js
try {
  const { data } = await http.post('/regions/recommend', weights)
} catch (e) {
  alert(e.message)
}
```
