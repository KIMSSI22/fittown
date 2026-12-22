-- 지도 필터 버튼: CCTV 는 점이 5천 개가 넘어 지도에서 보기 어려워 빼고, 경찰서를 보이게 한다.
-- is_filter_visible 은 지도 필터에 보일지만 정한다. 통계(04_build_stats.py)와 위치 분석은
-- 이 값과 관계없이 모든 분류(CCTV, 경찰 포함)를 쓴다.
-- V1__init.sql 의 주석("POLICE(길찾기 전용)만 FALSE")은 Flyway 검증 때문에 고치지 않는다.
UPDATE infra_categories SET is_filter_visible = FALSE WHERE code = 'CCTV';
UPDATE infra_categories SET is_filter_visible = TRUE  WHERE code = 'POLICE';