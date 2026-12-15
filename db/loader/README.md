# loader

지역/인프라 데이터 적재 스크립트. 프로젝트 루트에서 실행한다.

## 사전 조건

- DB 실행: `docker compose up -d`
- 테이블 생성: 처음 한 번 백엔드를 실행하면 Flyway가 만든다. 이후에는 새 마이그레이션 파일이 있을 때만 추가로 실행되며, 기존 데이터는 지워지지 않는다. (`backend/src/main/resources/db/migration/`)
- 패키지 설치: `pip install -r db/loader/requirements.txt`
- 원본 파일은 `db/data/`에 둔다. (git 제외)

## 적재 순서

| 순서 | 실행 | 내용 |
|---|---|---|
| 1 | 01_load_regions.sql | sidos, sigungus, regions |
| 2 | 02_load_stores.py | 편의점, 음식점 |
| 2 | 02_load_bus_stops.py | 정류장 |
| 2 | 02_load_hospitals.py | 병원 |
| 2 | 02_load_parks.py | 공원 |
| 2 | 02_load_cctv.py | CCTV |
| 3 | 03_assign_adm_code.sql | 시설에 소속 행정동 채움, 동에 안 잡힌 정류장 삭제 |
| 4 | 04_build_stats.py | data_versions 기록, region_infra_stats 집계 |
| 5 | 05_verify.sql | 확인 쿼리 |

- 2번(시설 적재)은 서로 순서 상관없이 1번 전후 언제든 가능하다. 3번 전에만 끝나 있으면 된다.
- 3번은 `regions`가 적재된 뒤에 실행한다. 순서를 바꾸면 소속 동이 비거나 정류장이 잘못 지워질 수 있다.

## 반년 주기 갱신

시설 원본을 새로 받아 2 → 3 → 4 → 5 순서로 다시 실행한다. 스크립트는 `ON CONFLICT`로 갱신하므로 다시 돌려도 중복되지 않는다. 행정동 경계가 바뀌었을 때만 1번을 다시 실행한다.

## 인프라 적재 기준 (대전)

| 카테고리 | 스크립트 | 원본 | 필터 |
|---|---|---|---|
| CONVENIENCE | load_stores.py | 소상공인시장진흥공단 상가(상권)정보 | 상권업종소분류코드 G20405 |
| RESTAURANT | load_stores.py | 위와 같음 | 상권업종대분류명 = 음식 (카페, 주점 포함) |
| BUS_STOP | load_bus_stops.py | 전국 버스정류장 CSV | 도시명이 "대전"으로 시작 |
| HOSPITAL | load_hospitals.py | 건강보험심사평가원 병원정보서비스 (2026.9.) | 시도코드명 = 대전, 요양병원·조산원 제외 |
| PARK | load_parks.py | 전국도시공원정보표준데이터 | 주소가 "대전"으로 시작, 공원구분 전체 포함 |
| CCTV | load_cctv.py | CCTV정보 (전국CCTV표준데이터) | 주소가 "대전"으로 시작, 같은 좌표는 1곳으로 합침, 대전 행정동 경계 안의 점만 |

## 참고 사항
### 공원 
- 공원 전국 데이터는 관리번호가 고유하지 않아(18,558건 중 17,027개) 확장 시 source_id 재설계 필요 

### CCTV 
- CCTV는 `01_regions.sql`(행정동 경계)을 먼저 적재해야 한다. 경계 안에 있는 점만 넣기 때문
- CCTV 원본 좌표 오류로 대전 1,143행이 빠진다 (대덕구 990행이 모두 `36.1, 127.1` 가짜 좌표, 중구 150행은 대전 밖 좌표). 그래서 대덕구는 112곳만 적재됨

### 경찰서 
- 지구대·파출소(POLICE)는 원본에 좌표가 없어 보류 중

### 정류장 
- 정류장 CSV는 도시명이 대전이어도 접경 지역(세종, 계룡, 충북 등)의 정류장이 포함되어 있음 (3,259건 중 약 640건)
- 적재 후 소속 동이 비는 정류장은 삭제함 (assign_adm_code.sql)

### 데이터 기준일
- 시설 데이터 기준일은 파일마다 다르기 때문에 다운로드받은 날짜로 지정
- 행정동 경계 기준일은 데이터 파일명의 날짜에 따름

### Refresh Token
- 만료된 행은 자동으로 지워지지 않음, compare_report_cache 정리와 같은 방식으로, 주기적으로 만료된 행을 삭제하는 코드 추가 필요 