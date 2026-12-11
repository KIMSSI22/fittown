# backend

FitTown API 서버 (Spring Boot 4.2.0, Java 17, Maven)

## 실행

```bash
./mvnw spring-boot:run
```

- 사전 조건: DB 실행(`docker compose up -d`), `application-secret.yml` 준비 (`application-secret.yml.example` 참고)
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

## 설정 파일

- `application.yml`: 공통 설정 (git 포함)
- `application-secret.yml`: API 키 (git 제외)
- `application-secret.yml.example`: 키 값을 비운 예시 (git 포함)