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