# 지역/인프라 적재 스크립트 

## 환경 설정
```
pip install -r db/loader/requirements.txt
```

## 적재 순서 (임시)
1. sidos, sigungus, regions 적재 (area_km2, center_point, boundary_display 계산 포함)
2. data_versions 새 행 생성
3. infra_facilities 적재 (adm_code 매핑 포함)
4. region_infra_stats 재집계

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
- 공원 전국 데이터는 관리번호가 고유하지 않아(18,558건 중 17,027개) 확장 시 source_id 재설계 필요 
- CCTV는 `01_regions.sql`(행정동 경계)을 먼저 적재해야 한다. 경계 안에 있는 점만 넣기 때문
- CCTV 원본 좌표 오류로 대전 1,143행이 빠진다 (대덕구 990행이 모두 `36.1, 127.1` 가짜 좌표, 중구 150행은 대전 밖 좌표). 그래서 대덕구는 112곳만 적재됨
- 지구대·파출소(POLICE)는 원본에 좌표가 없어 보류 중