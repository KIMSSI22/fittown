# 정류장 행정동 매칭 안되는 원인 찾기 
# python db/loader/tools/check_bus_unmatched.py "db/data/국토교통부_전국 버스정류장 위치정보_20261109.csv"

import os
import sys

import pandas as pd
import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

df = pd.read_csv(sys.argv[1], dtype=str, encoding="cp949")
d = df[df["도시명"].str.startswith("대전", na=False)].set_index("정류장번호")

with psycopg.connect(DB_URL) as conn:
    rows = conn.execute("""
        SELECT source_id, name, ST_Y(location), ST_X(location)
        FROM infra_facilities
        WHERE category_code = 'BUS_STOP' AND adm_code IS NULL
    """).fetchall()

print("동없음 정류장:", len(rows))
ids = [r[0] for r in rows]
sub = d.loc[d.index.intersection(ids)]

print("\n[관리도시명별, 동없음]", sub["관리도시명"].value_counts().to_dict())
print("[관리도시명별, 대전 전체]", d["관리도시명"].value_counts().to_dict())

lat = [r[2] for r in rows]
lon = [r[3] for r in rows]
print(f"\n동없음 좌표 범위: 위도 {min(lat):.4f}~{max(lat):.4f}, 경도 {min(lon):.4f}~{max(lon):.4f}")

print("\n[샘플 15개]")
for sid, name, la, lo in rows[:15]:
    print(f"  {name} ({la:.5f}, {lo:.5f})")