# FitTown API 명세서

대전 행정동의 생활 인프라를 분석해 동네를 추천하는 FitTown 백엔드의 REST API 문서다.

- 기준일: 2026-12-23 (`master` 브랜치)
- API 수: 39개
- 예시의 값(코드, 좌표, 개수)은 형식을 보여 주기 위한 것으로 실제 데이터와 다를 수 있다.

## 목차

1. [공통 사항](#1-공통-사항)
2. [API 목록](#2-api-목록)
3. [인증](#3-인증)
4. [회원](#4-회원)
5. [내 가중치](#5-내-가중치)
6. [지역](#6-지역)
7. [저장한 지역](#7-저장한-지역)
8. [시설](#8-시설)
9. [위치 분석](#9-위치-분석)
10. [저장한 위치](#10-저장한-위치)
11. [길찾기](#11-길찾기)
12. [AI](#12-ai)
13. [게시글](#13-게시글)
14. [댓글](#14-댓글)
15. [서버 상태](#15-서버-상태)
16. [코드값](#16-코드값)

---

## 1. 공통 사항

### 1.1 기본 정보

| 항목 | 내용 |
|---|---|
| 기본 주소 | `http://localhost:8080` (로컬) |
| 요청, 응답 형식 | JSON (`Content-Type: application/json`, UTF-8) |
| 좌표 | WGS84 위도(`lat`), 경도(`lng`) |
| 경계(`boundary`) | GeoJSON geometry 객체. 좌표 순서는 `[경도, 위도]` |
| 게시글, 댓글 시각 | 시간대 표기가 없는 ISO 8601 (예: `2026-12-22T10:30:00`) |
| 저장한 위치 시각 | 시간대를 포함한 ISO 8601 (예: `2026-12-22T01:30:00Z`) |

### 1.2 인증

로그인하면 토큰 두 개를 받는다.

| 토큰 | 받는 곳 | 쓰는 방법 |
|---|---|---|
| Access Token (JWT) | 응답 본문 `accessToken` | 요청 헤더 `Authorization: Bearer {accessToken}` |
| Refresh Token | 응답 헤더 `Set-Cookie` | 브라우저가 쿠키로 보낸다. 재발급과 로그아웃에 쓴다 |

- Access Token이 만료되면 `POST /api/auth/refresh`로 새로 받는다.
- Refresh Token 쿠키는 이름이 `refresh_token`이고 `HttpOnly`, `SameSite=Lax`, 경로 `/api/auth`다. 자바스크립트로 읽을 수 없고 `/api/auth` 아래 요청에만 실린다.
- Refresh Token은 한 번만 쓸 수 있다. 재발급하면 이전 토큰은 못 쓴다.
- 로그인이 필요 없는 API라도 만료되거나 잘못된 토큰을 헤더에 넣으면 401 `LOGIN_REQUIRED`가 난다.

이 문서의 "로그인" 표기는 다음과 같다.

| 표기 | 뜻 |
|---|---|
| 불필요 | 토큰 없이 호출한다 |
| 선택 | 토큰 없이도 되고, 있으면 응답에 수정/삭제 가능 여부가 반영된다 |
| 필요 | 토큰이 없으면 401 |

### 1.3 에러 응답

모든 에러는 같은 형식이다.

```json
{
  "code": "INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다"
}
```

| HTTP | code | 기본 메시지 | 언제 |
|---|---|---|---|
| 400 | `INVALID_INPUT` | 입력값이 올바르지 않습니다 | 값 검사 실패, JSON 문법 오류, 필수 파라미터 누락, 타입 불일치 |
| 401 | `LOGIN_REQUIRED` | 로그인이 필요합니다 | 로그인하지 않음, 토큰이 만료되거나 잘못됨 |
| 401 | `LOGIN_FAILED` | 아이디 또는 비밀번호가 올바르지 않습니다 | 로그인 실패 |
| 403 | `FORBIDDEN` | 권한이 없습니다 | 로그인했지만 권한 없음 |
| 404 | `NOT_FOUND` | 대상을 찾을 수 없습니다 | 대상이 없거나 없는 주소 |
| 405 | `METHOD_NOT_ALLOWED` | 지원하지 않는 요청 방식입니다 | 지원하지 않는 HTTP 메서드 |
| 409 | `DUPLICATE` | 이미 존재합니다 | 중복 |
| 429 | `TOO_MANY_REQUESTS` | 사용 횟수를 모두 썼습니다 | 하루 AI 사용 횟수 초과 |
| 500 | `INTERNAL_ERROR` | 서버 오류가 발생했습니다 | 예상하지 못한 오류 |
| 502 | `EXTERNAL_API_ERROR` | 외부 서비스 호출에 실패했습니다 | TMAP, AI, 카카오 등 외부 API 실패 |

- `message`는 상황에 따라 더 구체적인 문구로 바뀐다. 분기 처리는 `code`로 한다.
- 요청 본문의 값 검사에 걸리면 `message`가 `필드명: 이유` 형식이다. 여러 개가 틀려도 하나만 알려 준다.
- 아래 각 API의 에러 표에는 그 API에 특별한 경우만 적는다. 로그인이 필요한 API의 401과 공통 400, 500은 생략한다.

### 1.4 중요도 (Weights)

추천, 분석, 비교에서 함께 쓰는 객체다. 값은 `1`(하), `2`(중), `3`(상)이고 6개를 모두 보낸다. 범위를 벗어난 값이 있으면 400 `INVALID_INPUT`이다.

| 필드 | 타입 | 설명 |
|---|---|---|
| convenience | int | 편의점 |
| busStop | int | 버스 정류장 |
| hospital | int | 병원 |
| park | int | 공원 |
| restaurant | int | 음식점 |
| safety | int | 안전 (CCTV와 경찰) |

```json
{ "convenience": 2, "busStop": 3, "hospital": 1, "park": 3, "restaurant": 2, "safety": 3 }
```

---

## 2. API 목록

| 분류 | 기능 | 메서드 | 주소 | 로그인 |
|---|---|---|---|---|
| 인증 | 회원가입 | POST | `/api/auth/signup` | 불필요 |
| 인증 | 아이디 중복 확인 | GET | `/api/auth/check-login-id` | 불필요 |
| 인증 | 닉네임 중복 확인 | GET | `/api/auth/check-nickname` | 불필요 |
| 인증 | 로그인 | POST | `/api/auth/login` | 불필요 |
| 인증 | 토큰 재발급 | POST | `/api/auth/refresh` | 불필요 (쿠키) |
| 인증 | 로그아웃 | POST | `/api/auth/logout` | 불필요 (쿠키) |
| 회원 | 내 정보 조회 | GET | `/api/users/me` | 필요 |
| 회원 | 내 정보 수정 | PUT | `/api/users/me` | 필요 |
| 회원 | 회원 탈퇴 | DELETE | `/api/users/me` | 필요 |
| 내 가중치 | 가중치 조회 | GET | `/api/users/me/weights` | 필요 |
| 내 가중치 | 가중치 저장 | PUT | `/api/users/me/weights` | 필요 |
| 지역 | 시도 목록 | GET | `/api/regions/sidos` | 불필요 |
| 지역 | 시군구 목록 | GET | `/api/regions/sigungus` | 불필요 |
| 지역 | 행정동 목록 | GET | `/api/regions/dongs` | 불필요 |
| 지역 | 동네 추천 | POST | `/api/regions/recommend` | 불필요 |
| 저장한 지역 | 목록 | GET | `/api/saved-regions` | 필요 |
| 저장한 지역 | 저장 | POST | `/api/saved-regions` | 필요 |
| 저장한 지역 | 저장 해제 | DELETE | `/api/saved-regions/{admCode}` | 필요 |
| 저장한 지역 | 두 지역 비교 | POST | `/api/saved-regions/compare` | 필요 |
| 시설 | 지도 영역 안 시설 조회 | GET | `/api/infra/facilities` | 불필요 |
| 위치 분석 | 위치 분석 | POST | `/api/locations/analyze` | 불필요 |
| 저장한 위치 | 목록 | GET | `/api/users/me/locations` | 필요 |
| 저장한 위치 | 저장 | POST | `/api/users/me/locations` | 필요 |
| 저장한 위치 | 삭제 | DELETE | `/api/users/me/locations/{id}` | 필요 |
| 저장한 위치 | 두 위치 비교 | POST | `/api/users/me/locations/compare` | 필요 |
| 길찾기 | 도보 길찾기 | POST | `/api/routes/walk` | 불필요 |
| AI | 자연어 조건 해석 | POST | `/api/ai/conditions` | 필요 |
| AI | 챗봇 질문 | POST | `/api/ai/chat` | 필요 |
| AI | 챗봇 추천 동 정보 | GET | `/api/ai/chat/regions/{admCode}` | 필요 |
| 게시글 | 목록 | GET | `/api/posts` | 불필요 |
| 게시글 | 상세 | GET | `/api/posts/{id}` | 선택 |
| 게시글 | 작성 | POST | `/api/posts` | 필요 |
| 게시글 | 수정 | PUT | `/api/posts/{id}` | 필요 |
| 게시글 | 삭제 | DELETE | `/api/posts/{id}` | 필요 |
| 댓글 | 목록 | GET | `/api/posts/{postId}/comments` | 선택 |
| 댓글 | 작성 | POST | `/api/posts/{postId}/comments` | 필요 |
| 댓글 | 수정 | PUT | `/api/comments/{id}` | 필요 |
| 댓글 | 삭제 | DELETE | `/api/comments/{id}` | 필요 |
| 서버 상태 | 상태 확인 | GET | `/api/health` | 불필요 |

---

## 3. 인증

### 3.1 회원가입

`POST /api/auth/signup` · 로그인 불필요

**요청 본문**

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| loginId | string | O | 4~20자. 영문, 숫자, `_`만 |
| password | string | O | 8~50자. 영문, 숫자, 특수문자를 각각 1자 이상 포함. 한글과 공백은 불가 |
| nickname | string | O | 2~20자 |
| email | string | X | 이메일 형식, 최대 255자 |

```json
{
  "loginId": "fittown01",
  "password": "example-Pw1!",
  "nickname": "둔산주민",
  "email": "user@example.com"
}
```

**응답** `201 Created`

```json
{ "id": 1, "loginId": "fittown01", "nickname": "둔산주민" }
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 형식이나 길이가 맞지 않음 |
| 409 | `DUPLICATE` | 이미 쓰는 아이디 또는 닉네임 |

### 3.2 아이디 중복 확인

`GET /api/auth/check-login-id` · 로그인 불필요

| 쿼리 파라미터 | 타입 | 필수 | 설명 |
|---|---|---|---|
| loginId | string | O | 확인할 아이디 |

**응답** `200 OK`

```json
{ "available": true }
```

`true`면 쓸 수 있고 `false`면 이미 쓰는 아이디다. 형식이 틀리면 400 `INVALID_INPUT`이다.

### 3.3 닉네임 중복 확인

`GET /api/auth/check-nickname` · 로그인 불필요

| 쿼리 파라미터 | 타입 | 필수 | 설명 |
|---|---|---|---|
| nickname | string | O | 확인할 닉네임 |

응답은 [아이디 중복 확인](#32-아이디-중복-확인)과 같다. 앞뒤 공백을 빼고 2~20자가 아니면 400 `INVALID_INPUT`이다.

### 3.4 로그인

`POST /api/auth/login` · 로그인 불필요

| 필드 | 타입 | 필수 |
|---|---|---|
| loginId | string | O |
| password | string | O |

**응답** `200 OK` + `Set-Cookie`(Refresh Token)

| 필드 | 타입 | 설명 |
|---|---|---|
| accessToken | string | Access Token (JWT) |
| tokenType | string | 항상 `Bearer` |
| expiresIn | long | Access Token 유효 시간(초) |

```json
{ "accessToken": "eyJhbGciOi...", "tokenType": "Bearer", "expiresIn": 1800 }
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 401 | `LOGIN_FAILED` | 아이디 또는 비밀번호가 틀림. 어느 쪽이 틀렸는지는 알려 주지 않는다 |

### 3.5 토큰 재발급

`POST /api/auth/refresh` · Refresh Token 쿠키 필요

요청 본문은 없다. 성공하면 Access Token과 Refresh Token을 모두 새로 발급한다.

**응답** `200 OK` + `Set-Cookie`(새 Refresh Token). 본문은 [로그인](#34-로그인)과 같다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 401 | `LOGIN_REQUIRED` | 쿠키가 없거나, 만료됐거나, 이미 사용한 토큰이거나, 탈퇴한 회원 |

### 3.6 로그아웃

`POST /api/auth/logout` · Refresh Token 쿠키 사용

요청 본문은 없다. 브라우저의 Refresh Token 쿠키도 지운다.

**응답** `204 No Content`. 쿠키가 없거나 이미 로그아웃한 상태여도 204다.

---

## 4. 회원

### 4.1 내 정보 조회

`GET /api/users/me` · 로그인 필요

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| id | long | 회원 번호 |
| loginId | string \| null | 아이디. 소셜 전용 계정이면 null |
| nickname | string | 닉네임 |
| email | string \| null | 이메일. 없으면 null |
| role | string | `USER` 또는 `ADMIN` |
| hasPassword | boolean | 비밀번호가 있는 계정인지 |

```json
{
  "id": 1,
  "loginId": "fittown01",
  "nickname": "둔산주민",
  "email": "user@example.com",
  "role": "USER",
  "hasPassword": true
}
```

### 4.2 내 정보 수정

`PUT /api/users/me` · 로그인 필요

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| currentPassword | string | O | 현재 비밀번호 |
| nickname | string | O | 2~20자 |
| email | string | X | 이메일 형식, 최대 255자. **보내지 않으면 저장된 이메일이 지워진다** |
| newPassword | string | X | 바꿀 때만 보낸다. 규칙은 회원가입과 같다 |

**응답** `200 OK`. 본문은 [내 정보 조회](#41-내-정보-조회)와 같다. 비밀번호를 바꾸면 모든 기기의 Refresh Token을 폐기하고, 현재 기기에만 새 토큰을 `Set-Cookie`로 보낸다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 현재 비밀번호가 틀림 |
| 403 | `FORBIDDEN` | 비밀번호가 없는 소셜 전용 계정 |
| 409 | `DUPLICATE` | 이미 쓰는 닉네임 |

### 4.3 회원 탈퇴

`DELETE /api/users/me` · 로그인 필요

| 필드 | 타입 | 필수 | 설명 |
|---|---|---|---|
| currentPassword | string | O | 현재 비밀번호 |

**응답** `204 No Content`. Refresh Token 쿠키도 지운다. 탈퇴한 회원이 쓴 글과 댓글의 작성자는 "탈퇴한 사용자"로 표시된다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 현재 비밀번호가 틀림 |
| 403 | `FORBIDDEN` | 비밀번호가 없는 소셜 전용 계정 |

---

## 5. 내 가중치

### 5.1 가중치 조회

`GET /api/users/me/weights` · 로그인 필요

**응답**

| HTTP | 상황 | 본문 |
|---|---|---|
| 200 | 저장한 가중치가 있음 | [Weights](#14-중요도-weights) |
| 204 | 저장한 적이 없음 | 없음 |

### 5.2 가중치 저장

`PUT /api/users/me/weights` · 로그인 필요

요청 본문은 [Weights](#14-중요도-weights)다. 이미 저장한 값이 있으면 덮어쓴다.

**응답** `204 No Content`

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 1~3을 벗어난 값이 있음 |

---

## 6. 지역

### 6.1 시도 목록

`GET /api/regions/sidos` · 로그인 불필요

**응답** `200 OK`

```json
[ { "code": "30", "name": "대전광역시" } ]
```

### 6.2 시군구 목록

`GET /api/regions/sigungus` · 로그인 불필요

| 쿼리 파라미터 | 타입 | 필수 | 설명 |
|---|---|---|---|
| sidoCode | string | O | 시도 코드. 숫자 2자리 |

**응답** `200 OK`. 코드 형식이 틀리면 400 `INVALID_INPUT`이다.

```json
[ { "code": "30170", "name": "서구" } ]
```

### 6.3 행정동 목록

`GET /api/regions/dongs` · 로그인 불필요

| 쿼리 파라미터 | 타입 | 필수 | 설명 |
|---|---|---|---|
| sigunguCode | string | O | 시군구 코드. 숫자 5자리 |

**응답** `200 OK`. `code`는 행정동 코드 10자리다. 코드 형식이 틀리면 400 `INVALID_INPUT`이다.

```json
[ { "code": "3017064000", "name": "둔산1동" } ]
```

### 6.4 동네 추천

`POST /api/regions/recommend` · 로그인 불필요

중요도로 행정동 점수를 계산해 높은 순서로 돌려준다.

**요청 본문**

| 필드 | 타입 | 필수 | 설명 |
|---|---|---|---|
| sidoCode | string | O | 시도 코드. 숫자 2자리 |
| sigunguCode | string | X | 시군구 코드. 시도 코드로 시작하는 숫자 5자리. 보내면 그 시군구 안에서만 추천한다 |
| weights | [Weights](#14-중요도-weights) | X | 보내지 않으면 모두 2 |

```json
{
  "sidoCode": "30",
  "sigunguCode": "30170",
  "weights": { "convenience": 2, "busStop": 3, "hospital": 1, "park": 3, "restaurant": 2, "safety": 3 }
}
```

**응답** `200 OK`. 점수가 높은 순서로 최대 5개다. 점수가 같으면 행정동 코드가 작은 쪽이 먼저다. 해당하는 지역이 없으면 `regions`가 빈 배열이다.

| 필드 | 타입 | 설명 |
|---|---|---|
| regions[].rank | int | 순위 |
| regions[].admCode | string | 행정동 코드 |
| regions[].sidoName | string | 시도 이름 |
| regions[].sigunguName | string | 시군구 이름 |
| regions[].dongName | string | 행정동 이름 |
| regions[].score | int | 총점 (0~100) |
| regions[].facilityCounts | object | 동 안의 시설 수 ([FacilityCounts](#facilitycounts)) |
| regions[].center | object | 중심 좌표 (`lat`, `lng`) |
| regions[].boundary | object | 동 경계 (GeoJSON geometry) |

```json
{
  "regions": [
    {
      "rank": 1,
      "admCode": "3017064000",
      "sidoName": "대전광역시",
      "sigunguName": "서구",
      "dongName": "둔산1동",
      "score": 80,
      "facilityCounts": {
        "convenience": 28, "busStop": 35, "hospital": 44, "park": 3,
        "restaurant": 480, "cctv": 80, "police": 1
      },
      "center": { "lat": 36.3512, "lng": 127.3845 },
      "boundary": {
        "type": "MultiPolygon",
        "coordinates": [[[[127.38, 36.35], [127.39, 36.35], [127.39, 36.36], [127.38, 36.35]]]]
      }
    }
  ]
}
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 요청 본문이 없거나, 지역 코드 형식이 틀리거나, 중요도가 1~3을 벗어남 |

#### FacilityCounts

| 필드 | 타입 | 설명 |
|---|---|---|
| convenience | int | 편의점 |
| busStop | int | 버스 정류장 |
| hospital | int | 병원 |
| park | int | 공원 |
| restaurant | int | 음식점 |
| cctv | int | CCTV |
| police | int | 지구대·파출소 |

---

## 7. 저장한 지역

### 7.1 저장한 지역 목록

`GET /api/saved-regions` · 로그인 필요

최근에 저장한 순서다. 저장한 지역이 없으면 빈 배열이다.

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| admCode | string | 행정동 코드 |
| sidoName, sigunguName, dongName | string | 지역 이름 |
| center | object | 중심 좌표 (`lat`, `lng`) |
| facilityCounts | object | 동 안의 시설 수 ([FacilityCounts](#facilitycounts)) |
| boundary | object | 동 경계 (GeoJSON geometry) |

응답은 위 객체의 배열이며, 각 값의 모양은 [동네 추천](#64-동네-추천) 예시와 같다.

### 7.2 지역 저장

`POST /api/saved-regions` · 로그인 필요

| 필드 | 타입 | 필수 | 설명 |
|---|---|---|---|
| admCode | string | O | 행정동 코드. 숫자 10자리 |

```json
{ "admCode": "3017064000" }
```

**응답** `201 Created` (본문 없음)

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 행정동 코드 형식이 틀리거나, 이미 10개를 저장함 |
| 404 | `NOT_FOUND` | 없는 지역 |
| 409 | `DUPLICATE` | 이미 저장한 지역 |

### 7.3 지역 저장 해제

`DELETE /api/saved-regions/{admCode}` · 로그인 필요

**응답** `204 No Content`. 저장돼 있지 않은 지역이어도 204다. 행정동 코드가 숫자 10자리가 아니면 400 `INVALID_INPUT`이다.

### 7.4 두 지역 비교

`POST /api/saved-regions/compare` · 로그인 필요

저장한 지역 두 곳의 점수를 비교하고 AI 설명을 함께 돌려준다.

**요청 본문**

| 필드 | 타입 | 필수 | 설명 |
|---|---|---|---|
| admCodeA | string | O | 지역 1. 내 저장 목록에 있는 행정동 코드 |
| admCodeB | string | O | 지역 2. 내 저장 목록에 있는 행정동 코드 |
| weights | [Weights](#14-중요도-weights) | X | 보내지 않으면 모두 2 |

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| better | string | 총점이 더 높은 쪽. `A`, `B`, `TIE`(같음) |
| a, b | object | 지역 1, 지역 2의 결과 |
| a.admCode, sidoName, sigunguName, dongName | string | 지역 코드와 이름 |
| a.totalScore | int | 중요도로 가중 평균한 총점 (0~100) |
| a.categories[] | array | 편의점, 정류장, 병원, 공원, 음식점 순서 |
| a.categories[].categoryCode, categoryName | string | 분류 코드와 이름 |
| a.categories[].count | int | 동 안의 시설 수 |
| a.categories[].densityPerKm2 | double | 1km²당 시설 수 |
| a.categories[].score | int | 항목 점수 (0~100) |
| a.safety.grade | string | 안전 등급. `HIGH`, `MID`, `LOW` |
| a.safety.score | int | 안전 점수 (0~100) |
| a.safety.cctvCount | int | CCTV 수 |
| a.safety.densityPerKm2 | double | 1km²당 CCTV 수 |
| a.safety.policeCount | int | 지구대·파출소 수 |
| report.summaryA, summaryB | string | 지역 1, 지역 2의 강점과 약점 (AI) |
| report.conclusion | string | 비교 결론 (AI) |

```json
{
  "better": "A",
  "a": {
    "admCode": "3017064000",
    "sidoName": "대전광역시",
    "sigunguName": "서구",
    "dongName": "둔산1동",
    "totalScore": 80,
    "categories": [
      { "categoryCode": "CONVENIENCE", "categoryName": "편의점", "count": 28, "densityPerKm2": 28.0, "score": 90 },
      { "categoryCode": "BUS_STOP", "categoryName": "정류장", "count": 35, "densityPerKm2": 35.0, "score": 75 }
    ],
    "safety": { "grade": "HIGH", "score": 95, "cctvCount": 80, "densityPerKm2": 80.0, "policeCount": 1 }
  },
  "b": { "설명": "a와 같은 구조" },
  "report": {
    "summaryA": "편의점과 병원이 많아 생활이 편리해요.",
    "summaryB": "공원이 많지만 정류장은 적은 편이에요.",
    "conclusion": "전체 점수는 지역 1이 더 높아요."
  }
}
```

위 예시의 `categories`는 두 항목만 적었다. 실제로는 5개다.

- `weights`가 모두 2이면 AI 설명을 데이터 버전별로 저장해 두고 다시 쓴다. 그 외에는 요청할 때마다 새로 만든다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 같은 지역 두 곳을 보냄, 코드 형식이 틀림, 중요도가 1~3을 벗어남 |
| 404 | `NOT_FOUND` | 내가 저장하지 않은 지역 |
| 502 | `EXTERNAL_API_ERROR` | AI 호출 실패, 사용량 초과, 시간 초과 |

---

## 8. 시설

### 8.1 지도 영역 안 시설 조회

`GET /api/infra/facilities` · 로그인 불필요

지도 화면의 남서쪽과 북동쪽 모서리 안에 있는 시설을 돌려준다.

| 쿼리 파라미터 | 타입 | 필수 | 설명 |
|---|---|---|---|
| categories | string 목록 | O | [시설 분류 코드](#161-시설-분류). 쉼표로 여러 개 |
| swLat, swLng | double | O | 남서쪽 모서리의 위도, 경도 |
| neLat, neLng | double | O | 북동쪽 모서리의 위도, 경도 |

```
GET /api/infra/facilities?categories=CONVENIENCE,POLICE&swLat=36.34&swLng=127.37&neLat=36.36&neLng=127.40
```

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| id | long | 시설 번호 |
| categoryCode | string | 분류 코드 |
| name | string | 시설 이름 |
| address | string \| null | 주소. 정류장은 원본에 주소가 없어 null |
| lat, lng | double | 좌표 |

```json
[
  {
    "id": 101,
    "categoryCode": "CONVENIENCE",
    "name": "예시편의점 둔산점",
    "address": "대전광역시 서구 예시로 1",
    "lat": 36.3512,
    "lng": 127.3845
  }
]
```

- 지도 필터에 노출하는 분류만 조회된다. CCTV는 노출하지 않아 결과에 나오지 않는다.
- 한 번에 최대 2,000개까지 돌려준다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | `categories`가 비어 있음 |
| 400 | `INVALID_INPUT` | 좌표가 위도, 경도 범위를 벗어남 |
| 400 | `INVALID_INPUT` | 남서쪽 좌표가 북동쪽 좌표보다 크거나 같음 |

---

## 9. 위치 분석

### 9.1 위치 분석

`POST /api/locations/analyze` · 로그인 불필요

지도에서 고른 한 지점의 주변 시설을 분석한다.

**요청 본문**

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| lat | double | O | -90 ~ 90 |
| lng | double | O | -180 ~ 180 |
| weights | [Weights](#14-중요도-weights) | X | 보내지 않으면 모두 2 |

```json
{ "lat": 36.3512, "lng": 127.3845 }
```

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| lat, lng | double | 분석한 좌표 |
| admCode, dongName | string | 지점이 속한 행정동 |
| categories[] | array | 편의점, 정류장, 병원, 공원, 음식점 순서 |
| categories[].categoryCode, categoryName | string | 분류 코드와 이름 |
| categories[].countWithin500m | int | 반경 500m(직선) 안의 시설 수 |
| categories[].nearest | object \| null | 직선거리로 가장 가까운 시설 (`id`, `name`, `lat`, `lng`). 시설이 없으면 null |
| categories[].distanceM | int \| null | 가장 가까운 시설까지 거리(m). 2km를 넘거나 시설이 없으면 null |
| categories[].distanceType | string \| null | `WALK`(도보 거리), `STRAIGHT`(직선거리로 대신함). 거리가 없으면 null |
| categories[].overTwoKm | boolean | true면 화면에 "2km 이상"으로 표시 |
| categories[].score | int | 항목 점수 (0~100) |
| safety.cctvCountWithin500m | int | 반경 500m 안 CCTV 수 |
| safety.policeCountWithin500m | int | 반경 500m 안 지구대·파출소 수 |
| safety.grade | string | 안전 등급. `HIGH`, `MID`, `LOW` |
| safety.score | int | 안전 점수. 등급에 따라 정해진 값 |
| totalScore | int | 중요도로 가중 평균한 총점 (0~100) |

```json
{
  "lat": 36.3512,
  "lng": 127.3845,
  "admCode": "3017064000",
  "dongName": "둔산1동",
  "categories": [
    {
      "categoryCode": "CONVENIENCE",
      "categoryName": "편의점",
      "countWithin500m": 9,
      "nearest": { "id": 101, "name": "예시편의점 둔산점", "lat": 36.3515, "lng": 127.3849 },
      "distanceM": 85,
      "distanceType": "WALK",
      "overTwoKm": false,
      "score": 95
    }
  ],
  "safety": { "cctvCountWithin500m": 12, "policeCountWithin500m": 1, "grade": "MID", "score": 60 },
  "totalScore": 78
}
```

위 예시의 `categories`는 한 항목만 적었다. 실제로는 5개다.

- 가장 가까운 시설까지 직선거리가 50m 이하이면 도보 거리를 구하지 않고 직선거리를 쓴다.
- TMAP 호출이 실패하거나 하루 한도가 부족해도 에러가 아니다. 직선거리로 대신하고 `distanceType`이 `STRAIGHT`가 된다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 대전 밖의 좌표 |
| 400 | `INVALID_INPUT` | 중요도가 1~3을 벗어남 |

---

## 10. 저장한 위치

### 10.1 저장한 위치 목록

`GET /api/users/me/locations` · 로그인 필요

최근에 저장한 순서다.

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| id | long | 저장한 위치 번호 |
| alias | string | 사용자가 붙인 이름 |
| lat, lng | double | 좌표 |
| dongName | string \| null | 좌표가 속한 행정동. 조회할 때 계산한다 |
| createdAt | string | 저장한 시각 |

```json
[
  {
    "id": 7,
    "alias": "자취방 후보 1",
    "lat": 36.3512,
    "lng": 127.3845,
    "dongName": "둔산1동",
    "createdAt": "2026-12-22T01:30:00Z"
  }
]
```

### 10.2 위치 저장

`POST /api/users/me/locations` · 로그인 필요

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| alias | string | O | 최대 50자. 앞뒤 공백은 빼고 저장한다 |
| lat | double | O | -90 ~ 90 |
| lng | double | O | -180 ~ 180 |

**응답** `201 Created`. 본문은 [목록](#101-저장한-위치-목록)의 항목 하나와 같다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 대전 밖의 좌표 |
| 400 | `INVALID_INPUT` | 이미 10개를 저장함 |
| 409 | `DUPLICATE` | 같은 이름으로 저장한 위치가 있음 |

### 10.3 저장한 위치 삭제

`DELETE /api/users/me/locations/{id}` · 로그인 필요

**응답** `204 No Content`

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 404 | `NOT_FOUND` | 없는 위치이거나 다른 사람의 위치 |

### 10.4 두 위치 비교

`POST /api/users/me/locations/compare` · 로그인 필요

저장한 위치 두 곳을 분석해 비교하고 AI 설명을 함께 돌려준다.

| 필드 | 타입 | 필수 | 설명 |
|---|---|---|---|
| idA | long | O | 위치 1의 번호 |
| idB | long | O | 위치 2의 번호 |
| weights | [Weights](#14-중요도-weights) | X | 보내지 않으면 모두 2 |

```json
{ "idA": 7, "idB": 8 }
```

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| a, b | object | 위치 1, 위치 2의 결과 |
| a.id | long | 저장한 위치 번호 |
| a.alias | string | 사용자가 붙인 이름. AI에는 보내지 않는다 |
| a.analysis | object | [위치 분석](#91-위치-분석) 응답과 같은 구조 |
| better | string | 총점이 더 높은 쪽. `A`, `B`, `TIE`(같음) |
| report.summaryA, summaryB | string | 위치 1, 위치 2의 강점과 약점 (AI) |
| report.conclusion | string | 비교 결론 (AI) |

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 같은 위치 두 곳을 보냄, 중요도가 1~3을 벗어남 |
| 404 | `NOT_FOUND` | 없는 위치이거나 다른 사람의 위치 |
| 502 | `EXTERNAL_API_ERROR` | AI 호출 실패, 사용량 초과, 시간 초과 |

---

## 11. 길찾기

### 11.1 도보 길찾기

`POST /api/routes/walk` · 로그인 불필요

경로 3개를 안전 우선, 거리 우선, 큰 길 우선 순서로 돌려준다. 경로는 TMAP 보행자 경로 API로 구한다.

**요청 본문**

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| startLat, endLat | double | O | -90 ~ 90 |
| startLng, endLng | double | O | -180 ~ 180 |

```json
{ "startLat": 36.3512, "startLng": 127.3845, "endLat": 36.3551, "endLng": 127.3902 }
```

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| routes[].type | string | [경로 종류](#165-경로-종류) |
| routes[].distanceM | int | 총 거리(m) |
| routes[].timeSec | int | 예상 시간(초) |
| routes[].safetyScore | int | 안전 점수 (0~100) |
| routes[].cctvCount | int | 경로에서 30m 안의 CCTV 수 |
| routes[].policeCount | int | 경로에서 200m 안의 경찰 수 |
| routes[].crosswalkCount | int | 횡단보도 수 |
| routes[].stairsCount | int | 계단 수 |
| routes[].underpassCount | int | 지하보도 수 |
| routes[].path[] | array | 경로 좌표 (`lat`, `lng`), 출발에서 도착 순서 |
| routes[].cctvs[] | array | 경로 주변 CCTV 좌표 |
| routes[].polices[] | array | 경로 주변 경찰 좌표 |

```json
{
  "routes": [
    {
      "type": "SAFE",
      "distanceM": 820,
      "timeSec": 690,
      "safetyScore": 72,
      "cctvCount": 1,
      "policeCount": 1,
      "crosswalkCount": 2,
      "stairsCount": 0,
      "underpassCount": 0,
      "path": [ { "lat": 36.3512, "lng": 127.3845 }, { "lat": 36.3551, "lng": 127.3902 } ],
      "cctvs": [ { "lat": 36.3520, "lng": 127.3860 } ],
      "polices": [ { "lat": 36.3530, "lng": 127.3870 } ]
    }
  ]
}
```

위 예시는 경로 하나만 적었다. 실제로는 3개다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 출발지와 도착지의 직선거리가 20m보다 가까움 |
| 400 | `INVALID_INPUT` | 직선거리가 10km를 넘음 |
| 502 | `EXTERNAL_API_ERROR` | TMAP 호출 실패, 경로 결과 없음, 하루 호출 한도 초과 |

---

## 12. AI

자연어 조건 해석(12.1)과 챗봇 질문(12.2)은 하루 사용 횟수를 함께 센다.

- 한 사람당 하루 30회다. 서버 설정 `llm.daily-limit-per-user`로 바꿀 수 있다.
- 한국 시간 자정에 0부터 다시 센다. 서버를 다시 켜도 0이 된다.
- AI 호출이 실패한 요청도 센다. 관리자(`ADMIN`)는 세지 않는다.

### 12.1 자연어 조건 해석

`POST /api/ai/conditions` · 로그인 필요

"아이 키우기 좋은 조용한 동네" 같은 문장을 6개 항목 중요도로 바꾼다.

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| text | string | O | 최대 200자 |

```json
{ "text": "아이 키우기 좋은 조용한 동네" }
```

**응답** `200 OK`. 본문은 [Weights](#14-중요도-weights)다. 서버 설정에서 AI를 끄면(`llm.enabled=false`) 모든 값이 2다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 문장이 비어 있거나 200자를 넘음 |
| 429 | `TOO_MANY_REQUESTS` | 하루 AI 사용 횟수를 모두 씀 |
| 502 | `EXTERNAL_API_ERROR` | AI 호출 실패, 사용량 초과, 시간 초과 |

### 12.2 챗봇 질문

`POST /api/ai/chat` · 로그인 필요

대전 동네에 대한 질문에 답한다. AI는 질문의 종류, 장소, 지역을 해석하고, 답변의 숫자는 서버가 DB와 카카오 API에서 조회한다.

| 질문 종류 | 예 | 답변 근거 |
|---|---|---|
| 장소로 추천 | 유성구에서 유치원 가까운 동네 추천해줘 | 카카오 장소 검색. 장소는 최대 3개 |
| 조건으로 추천 | 중구에서 공원 많고 안전한 동네 추천해줘 | [동네 추천](#64-동네-추천)과 같은 점수 |
| 교통 | 대전역에서 충남대까지 많이 막혀? | 카카오모빌리티 자동차 길찾기. 지금, 출근, 낮, 퇴근, 새벽 비교 |
| 그 외 | | 답할 수 없다는 안내와 질문 예시 |

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| question | string | O | 최대 200자 |

```json
{ "question": "유성구에서 유치원 가까운 동네 추천해줘" }
```

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| message | string | 답변. 줄바꿈(`\n`)이 있을 수 있다 |
| regions | array | 추천한 동. 최대 3개이고 추천 순서다. 교통 질문이거나 추천할 동이 없으면 빈 배열 |
| regions[].admCode | string | 행정동 코드 |
| regions[].sigunguName | string | 시군구 이름 |
| regions[].dongName | string | 행정동 이름 |
| regions[].reason | string | 추천 이유. 장소가 여러 개면 장소마다 한 줄 |
| notice | string \| null | 기준과 출처 안내 |

```json
{
  "message": "유성구에서 '유치원' 기준으로 찾은 동네예요.",
  "regions": [
    {
      "admCode": "3020052600",
      "sigunguName": "유성구",
      "dongName": "학하동",
      "reason": "1km 안에 6곳, 가장 가까운 곳은 240m (OO유치원)"
    }
  ],
  "notice": "카카오맵 검색 결과이고, 거리는 동네의 편의점·음식점이 모인 중심에서 잰 직선거리예요. 실제 운영 여부는 확인해 주세요."
}
```

- 답할 수 없는 질문, 검색 결과가 없는 장소, 찾을 수 없는 출발지나 도착지는 에러가 아니다. `message`로 안내한다.
- 카카오 조회 결과와 대화 내용은 서버에 저장하지 않는다.
- 서버 설정에서 AI를 끄면(`llm.enabled=false`) 모든 질문을 "유성구 유치원"으로 해석한다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 질문이 비어 있거나 200자를 넘음 |
| 429 | `TOO_MANY_REQUESTS` | 하루 AI 사용 횟수를 모두 씀 |
| 502 | `EXTERNAL_API_ERROR` | AI 또는 카카오 호출 실패, 카카오 REST 키가 설정되지 않음 |

### 12.3 챗봇 추천 동 정보

`GET /api/ai/chat/regions/{admCode}` · 로그인 필요

챗봇이 추천한 동을 지도에 그릴 때 쓴다. AI를 부르지 않으므로 사용 횟수에 들어가지 않는다.

| 경로 변수 | 타입 | 설명 |
|---|---|---|
| admCode | string | 행정동 코드 |

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| admCode | string | 행정동 코드 |
| sidoName | string | 시도 이름 |
| sigunguName | string | 시군구 이름 |
| dongName | string | 행정동 이름 |
| center | object | 중심 좌표 (`lat`, `lng`) |
| facilityCounts | object | 동 안의 시설 수 ([FacilityCounts](#facilitycounts)) |
| boundary | object | 동 경계 (GeoJSON geometry) |

```json
{
  "admCode": "3020052600",
  "sidoName": "대전광역시",
  "sigunguName": "유성구",
  "dongName": "학하동",
  "center": { "lat": 36.342, "lng": 127.296 },
  "facilityCounts": {
    "convenience": 24, "busStop": 54, "hospital": 11, "park": 20,
    "restaurant": 327, "cctv": 104, "police": 1
  },
  "boundary": {
    "type": "MultiPolygon",
    "coordinates": [[[[127.29, 36.34], [127.30, 36.34], [127.30, 36.35], [127.29, 36.34]]]]
  }
}
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 404 | `NOT_FOUND` | 없는 행정동 코드 |

---

## 13. 게시글

### 13.1 게시글 목록

`GET /api/posts` · 로그인 불필요

| 쿼리 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| page | int | X | 1 | 페이지 번호. 1부터 |
| size | int | X | 10 | 한 페이지의 글 수. 1~50 |
| category | string | X | 전체 | [말머리 코드](#163-게시글-말머리) |
| sidoCode | string | X | 전체 | 시도 코드 |
| sigunguCode | string | X | 전체 | 시군구 코드 |
| admCode | string | X | 전체 | 행정동 코드 |
| searchType | string | X | `ALL` | [검색 범위](#164-게시글-검색-범위) |
| keyword | string | X | 없음 | 검색어. 최대 100자 |

`page`와 `size`가 범위를 벗어나면 에러 대신 범위 안의 값으로 맞춘다.

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| notices[] | array | 공지 목록. 검색 조건과 상관없이 항상 같다 |
| posts[] | array | 조건에 맞는 일반 글. 최신순 |
| total | long | 조건에 맞는 일반 글 수 (공지 제외) |
| page, size, totalPages | int | 페이지 정보 |

`notices`와 `posts`의 항목은 구조가 같다.

| 필드 | 타입 | 설명 |
|---|---|---|
| id | long | 글 번호 |
| category | string | 말머리 코드 |
| notice | boolean | 공지 여부 |
| title | string | 제목 |
| authorNickname | string | 작성자. 탈퇴했으면 "탈퇴한 사용자" |
| commentCount | int | 삭제되지 않은 댓글 수 |
| viewCount | int | 조회수 |
| createdAt | string | 작성 시각 |
| sidoName, sigunguName, dongName | string \| null | 지역 이름. 고르지 않은 단계는 null |

```json
{
  "notices": [],
  "posts": [
    {
      "id": 12,
      "category": "TRANSPORT",
      "notice": false,
      "title": "둔산동 출퇴근 버스 어떤가요?",
      "authorNickname": "둔산주민",
      "commentCount": 3,
      "viewCount": 41,
      "createdAt": "2026-12-22T10:30:00",
      "sidoName": "대전광역시",
      "sigunguName": "서구",
      "dongName": "둔산1동"
    }
  ],
  "total": 1,
  "page": 1,
  "size": 10,
  "totalPages": 1
}
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 알 수 없는 말머리 또는 검색 범위, 검색어가 100자를 넘음 |

### 13.2 게시글 상세

`GET /api/posts/{id}` · 로그인 선택

| 쿼리 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| countView | boolean | X | true | false면 조회수를 올리지 않는다 (수정 화면용) |

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| id | long | 글 번호 |
| category | string | 말머리 코드 |
| notice | boolean | 공지 여부 |
| title | string | 제목 |
| content | string | 본문 HTML (허용하지 않는 태그는 저장할 때 제거) |
| sidoCode, sigunguCode, admCode | string \| null | 지역 코드 |
| sidoName, sigunguName, dongName | string \| null | 지역 이름 |
| authorNickname | string | 작성자 |
| viewCount | int | 조회수 |
| commentCount | int | 댓글 수 |
| createdAt | string | 작성 시각 |
| updatedAt | string \| null | 수정 시각. 수정한 적이 없으면 null |
| canEdit | boolean | 수정 가능 여부. 작성자만 true |
| canDelete | boolean | 삭제 가능 여부. 작성자와 관리자만 true |

```json
{
  "id": 12,
  "category": "TRANSPORT",
  "notice": false,
  "title": "둔산동 출퇴근 버스 어떤가요?",
  "content": "<p>출근 시간에 많이 붐비나요?</p>",
  "sidoCode": "30",
  "sigunguCode": "30170",
  "admCode": "3017064000",
  "sidoName": "대전광역시",
  "sigunguName": "서구",
  "dongName": "둔산1동",
  "authorNickname": "둔산주민",
  "viewCount": 42,
  "commentCount": 3,
  "createdAt": "2026-12-22T10:30:00",
  "updatedAt": null,
  "canEdit": true,
  "canDelete": true
}
```

**에러**: 없거나 삭제된 글이면 404 `NOT_FOUND`

### 13.3 게시글 작성

`POST /api/posts` · 로그인 필요

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| category | string | O | [말머리 코드](#163-게시글-말머리) |
| title | string | O | 앞뒤 공백을 빼고 1~100자 |
| content | string | O | HTML. 글자 수 3,000자 이하, HTML 원문 30,000자 이하 |
| notice | boolean | O | 공지 여부. true는 관리자만 |
| sidoCode | string | X | 시도 코드 |
| sigunguCode | string | X | 시군구 코드 |
| admCode | string | X | 행정동 코드 |

지역은 선택이다. 가장 낮은 단계의 코드만 보내면 상위 지역은 서버가 채운다. 상위 코드를 함께 보낼 때는 실제 소속과 같아야 한다.

```json
{
  "category": "TRANSPORT",
  "title": "둔산동 출퇴근 버스 어떤가요?",
  "content": "<p>출근 시간에 많이 붐비나요?</p>",
  "notice": false,
  "admCode": "3017064000"
}
```

**응답** `201 Created`

```json
{ "id": 12 }
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 말머리, 제목, 본문이 비었거나 길이를 넘음 |
| 400 | `INVALID_INPUT` | 지역 코드의 형식이 틀리거나, 없는 지역이거나, 상위 지역과 맞지 않음 |
| 403 | `FORBIDDEN` | 관리자가 아닌데 공지로 작성 |

### 13.4 게시글 수정

`PUT /api/posts/{id}` · 로그인 필요

요청 본문은 [게시글 작성](#133-게시글-작성)과 같다. 바꾸지 않는 값도 모두 보낸다.

**응답** `204 No Content`

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 작성과 같음 |
| 403 | `FORBIDDEN` | 본인이 쓴 글이 아님 (관리자도 남의 글은 수정할 수 없음) |
| 403 | `FORBIDDEN` | 관리자가 아닌데 공지 여부를 바꿈 |
| 404 | `NOT_FOUND` | 없거나 삭제된 글 |

### 13.5 게시글 삭제

`DELETE /api/posts/{id}` · 로그인 필요

**응답** `204 No Content`

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 403 | `FORBIDDEN` | 작성자도 관리자도 아님 |
| 404 | `NOT_FOUND` | 없거나 이미 삭제된 글 |

---

## 14. 댓글

### 14.1 댓글 목록

`GET /api/posts/{postId}/comments` · 로그인 선택

| 쿼리 파라미터 | 타입 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| page | int | X | 1 | 페이지 번호. 1부터 |
| size | int | X | 10 | 한 페이지의 최상위 댓글 수. 1~50 |

`page`와 `size`가 범위를 벗어나면 에러 대신 범위 안의 값으로 맞춘다.

**응답** `200 OK`

| 필드 | 타입 | 설명 |
|---|---|---|
| totalCount | long | 삭제되지 않은 댓글과 대댓글의 합 |
| topLevelTotal | long | 목록에 보이는 최상위 댓글 수 (삭제 자리표시 포함) |
| page, size | int | 페이지 정보 |
| hasNext | boolean | 다음 페이지가 있는지 |
| comments[] | array | 최상위 댓글 목록 |

`comments`의 항목은 다음과 같다.

| 필드 | 타입 | 설명 |
|---|---|---|
| id | long | 댓글 번호 |
| nickname | string \| null | 작성자. 삭제된 댓글이면 null |
| isPostAuthor | boolean | 댓글 작성자가 글 작성자인지 |
| content | string \| null | 내용. 삭제된 댓글이면 null |
| deleted | boolean | 삭제 여부 |
| createdAt | string | 작성 시각 |
| canEdit | boolean | 수정 가능 여부. 작성자만 true |
| canDelete | boolean | 삭제 가능 여부. 작성자와 관리자만 true |
| replies[] | array | 대댓글 목록. 최상위 댓글에만 있다 |

```json
{
  "totalCount": 2,
  "topLevelTotal": 1,
  "page": 1,
  "size": 10,
  "hasNext": false,
  "comments": [
    {
      "id": 31,
      "nickname": "유성주민",
      "isPostAuthor": false,
      "content": "8시쯤이 가장 붐벼요.",
      "deleted": false,
      "createdAt": "2026-12-22T11:00:00",
      "canEdit": false,
      "canDelete": false,
      "replies": [
        {
          "id": 32,
          "nickname": "둔산주민",
          "isPostAuthor": true,
          "content": "감사합니다!",
          "deleted": false,
          "createdAt": "2026-12-22T11:05:00",
          "canEdit": true,
          "canDelete": true
        }
      ]
    }
  ]
}
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 404 | `NOT_FOUND` | 없거나 삭제된 글 |

### 14.2 댓글 작성

`POST /api/posts/{postId}/comments` · 로그인 필요

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| content | string | O | 앞뒤 공백을 빼고 1~500자 |
| parentId | long | X | 대댓글이면 부모 댓글 번호. 최상위 댓글이면 보내지 않거나 null |

```json
{ "content": "감사합니다!", "parentId": 31 }
```

**응답** `201 Created`

```json
{ "id": 32 }
```

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 내용이 비었거나 500자를 넘음 |
| 400 | `INVALID_INPUT` | 부모 댓글이 없거나, 다른 글의 댓글이거나, 삭제됨 |
| 400 | `INVALID_INPUT` | 대댓글에 답글을 달려고 함 (답글은 1단계까지) |
| 404 | `NOT_FOUND` | 없거나 삭제된 글 |

### 14.3 댓글 수정

`PUT /api/comments/{id}` · 로그인 필요

| 필드 | 타입 | 필수 | 제한 |
|---|---|---|---|
| content | string | O | 앞뒤 공백을 빼고 1~500자 |

**응답** `204 No Content`

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 400 | `INVALID_INPUT` | 내용이 비었거나 500자를 넘음 |
| 403 | `FORBIDDEN` | 본인 댓글이 아님 (관리자도 남의 댓글은 수정할 수 없음) |
| 404 | `NOT_FOUND` | 없거나 삭제된 댓글 |

### 14.4 댓글 삭제

`DELETE /api/comments/{id}` · 로그인 필요

**응답** `204 No Content`. 이미 삭제된 댓글이어도 204다.

**에러**

| HTTP | code | 상황 |
|---|---|---|
| 403 | `FORBIDDEN` | 작성자도 관리자도 아님 |
| 404 | `NOT_FOUND` | 없는 댓글 |

---

## 15. 서버 상태

### 15.1 상태 확인

`GET /api/health` · 로그인 불필요

**응답** `200 OK`

```json
{ "status": "ok" }
```

---

## 16. 코드값

### 16.1 시설 분류

| 코드 | 이름 | 지도 필터 | 쓰는 곳 |
|---|---|---|---|
| `CONVENIENCE` | 편의점 | O | 항목 점수 |
| `BUS_STOP` | 정류장 | O | 항목 점수 |
| `HOSPITAL` | 병원 | O | 항목 점수 |
| `PARK` | 공원 | O | 항목 점수 |
| `RESTAURANT` | 음식점 | O | 항목 점수 |
| `CCTV` | CCTV | X | 안전 점수 |
| `POLICE` | 경찰서 (현재 지구대·파출소만 있음) | O | 안전 점수 |

### 16.2 안전 등급

| 코드 | 뜻 | 지역 비교 (동 단위) | 위치 분석 (반경 500m) |
|---|---|---|---|
| `HIGH` | 상 | 안전 점수 60 이상 | 환산 CCTV 24대 이상 |
| `MID` | 중 | 안전 점수 30 이상 60 미만 | 환산 CCTV 5대 이상 24대 미만 |
| `LOW` | 하 | 안전 점수 30 미만 | 환산 CCTV 5대 미만 |

- 지역 비교의 안전 점수 = CCTV 점수 + 경찰 가산점(1곳 +5, 2곳 이상 +10). 최대 100점이다.
- 위치 분석의 환산 CCTV = CCTV 수 + 지구대·파출소 수 × 3

### 16.3 게시글 말머리

| 코드 | 뜻 |
|---|---|
| `COMPARE` | 동네 비교 |
| `TRANSPORT` | 교통·소요시간 |
| `PARKING` | 주차 |
| `SCHOOL` | 학교·학원 |
| `LIVING` | 생활·편의 |
| `ETC` | 기타 |

### 16.4 게시글 검색 범위

| 코드 | 뜻 |
|---|---|
| `ALL` | 제목과 내용 |
| `TITLE` | 제목 |
| `CONTENT` | 내용 |

### 16.5 경로 종류

| 코드 | 뜻 | 고르는 방법 |
|---|---|---|
| `SAFE` | 안전 우선 | 추천, 대로 우선, 계단 제외 경로 중 안전 점수가 가장 높은 경로. 같으면 짧은 쪽 |
| `SHORTEST` | 거리 우선 | 최단 경로 |
| `MAIN_ROAD` | 큰 길 우선 | 대로 우선 경로 |
