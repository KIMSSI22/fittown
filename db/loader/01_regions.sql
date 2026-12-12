-- =====================================================================
-- 01_regions.sql : 행정동 경계 → sidos, sigungus, regions 적재
--
-- 원본: vuski/admdongkor (통계청 SGIS 행정동 경계 기반, CC BY 4.0, 출처 표기 필요)
--       https://github.com/vuski/admdongkor
--       파일: ver20261001/HangJeongDong_ver20261001.geojson (WGS84, 전국)
--
-- 실행 (final_project 폴더, Git Bash):
--   export MSYS_NO_PATHCONV=1
--   docker compose cp db/data/HangJeongDong_ver20261001.geojson db:/tmp/hjd.geojson
--   docker compose exec -T db psql -U fittown -d fittown -v sido=30 < db/loader/01_regions.sql
--
--   sido=30 : 대전광역시. 다른 시도를 넣을 때는 시도 코드만 바꾼다 (예: 11 서울).
--
-- 여러 번 실행해도 된다 (이미 있으면 갱신).
-- 이번 파일에 없는 동(통폐합으로 사라진 동)은 is_active = FALSE 로 바꾼다.
-- pg_read_file 은 슈퍼유저 권한이 필요하다 (로컬 docker 의 fittown 사용자는 슈퍼유저).
-- =====================================================================
\set ON_ERROR_STOP on

BEGIN;

-- 1. GeoJSON에서 해당 시도의 행정동만 임시 테이블로 읽기
CREATE TEMP TABLE stg_dong ON COMMIT DROP AS
SELECT
  f -> 'properties' ->> 'sido'    AS sido_code,      -- 2자리 (예: 30)
  f -> 'properties' ->> 'sidonm'  AS sido_name,      -- 대전광역시
  f -> 'properties' ->> 'sgg'     AS sigungu_code,   -- 5자리 (예: 30170)
  f -> 'properties' ->> 'sggnm'   AS sigungu_name,   -- 서구
  f -> 'properties' ->> 'adm_cd2' AS adm_code,       -- 행정동코드 10자리 (예: 3017063000)
  regexp_replace(f -> 'properties' ->> 'adm_nm', '^.* ', '') AS dong_name,  -- "대전광역시 서구 둔산1동" → 둔산1동
  -- 잘못된 폴리곤을 고치고(ST_MakeValid), 폴리곤만 남겨서(ST_CollectionExtract 3) MultiPolygon으로 통일
  ST_Multi(ST_CollectionExtract(ST_MakeValid(
    ST_SetSRID(ST_GeomFromGeoJSON(f ->> 'geometry'), 4326)), 3)) AS geom
FROM jsonb_array_elements(pg_read_file('/tmp/hjd.geojson')::jsonb -> 'features') AS f
WHERE f -> 'properties' ->> 'sido' = :'sido';

-- 2. 시도
INSERT INTO sidos (sido_code, name)
SELECT DISTINCT sido_code, sido_name FROM stg_dong
ON CONFLICT (sido_code) DO UPDATE SET name = EXCLUDED.name, is_active = TRUE;

-- 3. 시군구
INSERT INTO sigungus (sigungu_code, sido_code, name)
SELECT DISTINCT sigungu_code, sido_code, sigungu_name FROM stg_dong
ON CONFLICT (sigungu_code) DO UPDATE SET name = EXCLUDED.name, is_active = TRUE;

-- 4. 행정동 (적재 시점 계산: 화면용 단순화 경계, 대표 좌표, 면적)
INSERT INTO regions (adm_code, sigungu_code, dong_name, boundary, boundary_display, center_point, area_km2)
SELECT adm_code,
       sigungu_code,
       dong_name,
       geom,
       ST_Multi(ST_SimplifyPreserveTopology(geom, 0.0001)),     -- 약 10m 단위로 단순화 (지도 표시용)
       ST_PointOnSurface(geom),                                 -- 폴리곤 안쪽이 보장되는 대표 좌표
       round((ST_Area(geom::geography) / 1000000)::numeric, 3)  -- 실제 면적(km²)
FROM stg_dong
ON CONFLICT (adm_code) DO UPDATE SET
  sigungu_code     = EXCLUDED.sigungu_code,
  dong_name        = EXCLUDED.dong_name,
  boundary         = EXCLUDED.boundary,
  boundary_display = EXCLUDED.boundary_display,
  center_point     = EXCLUDED.center_point,
  area_km2         = EXCLUDED.area_km2,
  is_active        = TRUE;

-- 5. 이번 파일에 없는 동은 비활성화 (같은 시도 안에서만)
UPDATE regions r
SET is_active = FALSE
WHERE substr(r.adm_code, 1, 2) = :'sido'
  AND NOT EXISTS (SELECT 1 FROM stg_dong s WHERE s.adm_code = r.adm_code);

COMMIT;

-- 6. 결과 확인: 시군구별 행정동 수
SELECT s.name AS sigungu, count(*) AS dong_count, sum(r.area_km2) AS total_km2
FROM regions r
JOIN sigungus s USING (sigungu_code)
WHERE r.is_active
GROUP BY s.name
ORDER BY s.name;
