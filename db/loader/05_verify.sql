-- 실행 : docker compose exec -T db psql -U fittown -d fittown < db/loader/verify.sql

-- 1) 동 개수
SELECT count(*) AS 동_개수, count(*) FILTER (WHERE is_active) AS 활성 FROM regions;

-- 2) 카테고리별 시설 수와 소속 동이 비어 있는 시설 수
SELECT category_code, count(*) AS 전체,
       count(*) FILTER (WHERE adm_code IS NULL) AS 동없음
FROM infra_facilities
GROUP BY category_code
ORDER BY 1;

-- 3) 집계와 원본 대조: 두 숫자가 같아야 한다
SELECT s.category_code, s.집계합, f.원본합
FROM (SELECT category_code, sum(facility_count) AS 집계합 FROM region_infra_stats GROUP BY 1) s
JOIN (SELECT category_code, count(*) AS 원본합 FROM infra_facilities WHERE adm_code IS NOT NULL GROUP BY 1) f
  USING (category_code)
ORDER BY 1;

-- 4) 시설이 하나도 없는 동 (경계 오류나 외곽 지역 확인용)
SELECT r.adm_code, r.dong_name
FROM regions r
WHERE r.is_active AND NOT EXISTS (SELECT 1 FROM infra_facilities f WHERE f.adm_code = r.adm_code);