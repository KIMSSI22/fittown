# data_versions 에 새 버전을 기록하고 region_infra_stats 를 다시 집계한다. (전체가 한 트랜잭션)
# 사용: python db/loader/04_build_stats.py --stats-date 2026-12-12 --boundary-date 2026-10-01
import argparse
import os

import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

VERSION_SQL = """
INSERT INTO data_versions (stats_base_date, boundary_base_date)
VALUES (%s, %s) RETURNING id
"""

CLEAR_SQL = "DELETE FROM region_infra_stats"

# 동 x 카테고리 전체 조합을 만들어 시설이 0개인 곳도 0 으로 기록한다.
# infra_categories 의 모든 분류(편의점, 정류장, 병원, 공원, 음식점, CCTV, 경찰서)를 집계한다.
# is_filter_visible 은 지도 필터 버튼에 보일지만 정하는 값이라 집계 대상과는 관계가 없다.
STATS_SQL = """
INSERT INTO region_infra_stats (adm_code, category_code, facility_count, density_per_km2)
SELECT r.adm_code,
       c.code,
       count(f.id),
       CASE WHEN r.area_km2 > 0 THEN round(count(f.id)::numeric / r.area_km2, 3) ELSE 0 END
FROM regions r
CROSS JOIN infra_categories c
LEFT JOIN infra_facilities f
       ON f.adm_code = r.adm_code AND f.category_code = c.code
WHERE r.is_active
GROUP BY r.adm_code, r.area_km2, c.code
"""


def main(stats_date, boundary_date):
    with psycopg.connect(DB_URL) as conn:        # 에러가 나면 전체 롤백
        with conn.cursor() as cur:
            cur.execute(VERSION_SQL, (stats_date, boundary_date))
            version_id = cur.fetchone()[0]
            cur.execute(CLEAR_SQL)
            cur.execute(STATS_SQL)
            cur.execute("SELECT count(*), count(DISTINCT adm_code) FROM region_infra_stats")
            n_rows, n_regions = cur.fetchone()
    print(f"데이터 버전 {version_id} 기록, 집계 {n_rows}행 (행정동 {n_regions}개)")


if __name__ == "__main__":
    p = argparse.ArgumentParser()
    p.add_argument("--stats-date", required=True, help="시설 데이터 기준일 (YYYY-MM-DD)")
    p.add_argument("--boundary-date", required=True, help="행정동 경계 기준일 (YYYY-MM-DD)")
    a = p.parse_args()
    main(a.stats_date, a.boundary_date)