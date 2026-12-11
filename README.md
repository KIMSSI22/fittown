# FitTown

## 폴더 구조

```
final_project/
    backend/            # Spring Boot 서버
    db/
        schema.sql      # 테이블 구조(DDL) + 기초 데이터
        loader/         # 지역/인프라 데이터 적재 스크립트
        data/           # 원본 공공데이터 (git 제외)
    docs/               # 기획, 설계 문서
    frontend/           # 웹 화면
    .gitignore
    docker-compose.yml  # 로컬 개발용 DB (PostgreSQL + PostGIS)
    README.md
```
