# backend

FitTown API 서버 (Spring Boot 4.2.0, Java 17, Maven)

## 실행

```bash
./mvnw spring-boot:run
```

- 사전 조건
  1. DB 실행: `docker compose up -d`
  2. `src/main/resources/application-secret.yml.example`을 복사해 `application-secret.yml`을 만들고 값을 채운다. (git에 올라가지 않음)
     - `jwt.secret`: 32자 이상 무작위 문자열. **필수이며, 없으면 앱이 기동하지 않는다.**
       생성: `python -c "import secrets; print(secrets.token_urlsafe(48))"`
- 상태 확인: http://localhost:8080/api/health
- API 문서: http://localhost:8080/swagger-ui.html

## 패키지 구조

기본 패키지: `com.fittown.backend`. 기능(도메인)별로 나눈다.

```
com.fittown.backend
├─ common     공통 설정, 예외 처리       -> 공동
├─ auth       회원, 로그인, 마이페이지   -> 유채은
├─ region     지역 추천, 저장, 비교      -> 유채은
├─ infra      시설 조회, 적재 배치       -> 유채은
├─ board      게시판                   -> 유채은
├─ location   위치 분석, 저장, 비교      -> 김민서
├─ route      길찾기                   -> 김민서
└─ ai         LLM 호출                 -> 김민서 
```

각 기능 패키지 안은 필요할 때 아래 형태로 나눈다.

```
controller/   요청 처리
service/      비즈니스 로직
repository/   DB 접근
entity/       DB 테이블 매핑
dto/          요청/응답 객체
```

## DB 마이그레이션 (Flyway)

- 위치: `src/main/resources/db/migration/`
- 파일명: `V{번호}__{설명}.sql` (언더스코어 2개)
- 이미 실행된 파일(`V1__init.sql` 등)은 수정하지 않고, 변경은 새 번호 파일(`V2__...sql`)로 추가한다.
- JPA는 `ddl-auto: validate`라 테이블을 만들지 않고 검증만 한다.

## 예외 처리

응답 형식은 루트 README의 "API 규칙" 참고. 모든 예외는 `common/exception/GlobalExceptionHandler`가 `{ code, message }`로 바꿔서 내보낸다. 컨트롤러에서 try-catch를 쓰지 않는다.

```java
throw new BusinessException(ErrorCode.NOT_FOUND);
throw new BusinessException(ErrorCode.DUPLICATE, "이미 사용 중인 닉네임입니다");
```

- 새 오류 종류는 `ErrorCode`에 추가한다.
- 예상하지 못한 예외는 500으로 나가고, 상세 원인은 사용자에게 보내지 않고 서버 로그에만 남긴다.
- Spring Security에서 막히는 요청(로그인 필요 등)은 이 핸들러를 거치지 않는다. 로그인 기능을 만들 때 `SecurityConfig`에서 같은 형식으로 응답하도록 설정한다.

## AI 모듈

다른 기능은 `AiService` 인터페이스만 주입받아 쓴다.

```java
private final AiService aiService;

String report = aiService.generateRegionCompareReport(input);
```

| 메서드 | 입력 | 출력 | 쓰는 곳 |
|---|---|---|---|
| `generateRegionCompareReport` | `RegionCompareInput` (두 동의 카테고리별 시설 수, 밀도) | 리포트 문장 | 지역 비교 |
| `generateLocationCompareReport` | `LocationCompareInput` (두 위치의 500m 내 개수, 도보 거리) | 리포트 문장 | 위치 비교 |
| `parseConditions` | 자연어 문장 | `Weights` (6개 항목, 1~3) | 자연어 조건 입력 |

- `llm.enabled`가 `false`이거나 없으면 `FakeAiService`(고정 문장 반환)가 쓰인다. 개발 중에는 이 상태로 둔다.
- `true`로 바꾸면 실제 LLM 구현이 쓰인다. (요금 발생)

## 설정 파일

- `application.yml`: 공통 설정 (git 포함)
- `application-secret.yml`: API 키 (git 제외)
- `application-secret.yml.example`: 키 값을 비운 예시 (git 포함)