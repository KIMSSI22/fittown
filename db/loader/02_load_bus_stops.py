# 전국 버스정류장 CSV -> infra_facilities (BUS_STOP), 대전만
# 사용: python db/loader/load_bus_stops.py "db/data/국토교통부_전국 버스정류장 위치정보_20261109.csv"
import os
import sys

import pandas as pd
import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

CITY_PREFIX = "대전"      # 도시명이 이 글자로 시작하는 행만 적재. 전국으로 넓힐 때는 None
COLS = ["정류장번호", "정류장명", "위도", "경도", "도시명"]

SQL = """
INSERT INTO infra_facilities (category_code, name, address, location, source, source_id)
VALUES ('BUS_STOP', %s, NULL, ST_SetSRID(ST_MakePoint(%s, %s), 4326), 'BUS_STOP', %s)
ON CONFLICT (source, source_id) DO UPDATE SET
  name     = EXCLUDED.name,
  adm_code = CASE WHEN ST_Equals(infra_facilities.location, EXCLUDED.location)
                  THEN infra_facilities.adm_code ELSE NULL END,
  location = EXCLUDED.location
"""


def read_csv(path):
    for enc in ("utf-8", "cp949"):
        try:
            return pd.read_csv(path, usecols=COLS, dtype=str, encoding=enc)
        except UnicodeDecodeError:
            continue
    raise RuntimeError(f"인코딩을 읽지 못했습니다: {path}")


def build_rows(df):
    if CITY_PREFIX:
        df = df[df["도시명"].str.startswith(CITY_PREFIX, na=False)]
    n_target = len(df)

    df = df.copy()
    df["경도"] = pd.to_numeric(df["경도"], errors="coerce")
    df["위도"] = pd.to_numeric(df["위도"], errors="coerce")
    df = df.dropna(subset=["정류장번호", "경도", "위도"])
    df = df[df["경도"].between(124, 132) & df["위도"].between(33, 39)]
    df = df.drop_duplicates(subset=["정류장번호"])

    print(f"  대상 {n_target}건 중 좌표 정상 {len(df)}건")

    return [
        ((r.정류장명 or "")[:200], float(r.경도), float(r.위도), r.정류장번호)
        for r in df.itertuples(index=False)
    ]


def main(paths):
    with psycopg.connect(DB_URL) as conn:
        with conn.cursor() as cur:
            for path in paths:
                print(path)
                rows = build_rows(read_csv(path))
                cur.executemany(SQL, rows)
                print(f"  적재 {len(rows)}건")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("사용법: python db/loader/load_bus_stops.py <csv경로>")
    main(sys.argv[1:])