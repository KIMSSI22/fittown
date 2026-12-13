-- 시설에 소속 행정동 채우기. adm_code 가 NULL 인 행만 처리하므로 여러 번 실행해도 안전하다.
-- docker compose exec -T db psql -U fittown -d fittown < db/loader/assign_adm_code.sql

UPDATE infra_facilities f
SET adm_code = r.adm_code
FROM regions r
WHERE f.adm_code IS NULL
  AND ST_Contains(r.boundary, f.location);

-- 대전 경계 밖에 있어 소속 동이 없는 정류장은 서비스 범위 밖이므로 삭제한다.
-- regions 에 행이 있을 때만 실행한다. (경계 적재 전에 실행하면 모든 정류장이 지워지는 사고 방지)
DELETE FROM infra_facilities
WHERE category_code = 'BUS_STOP'
  AND adm_code IS NULL
  AND EXISTS (SELECT 1 FROM regions);