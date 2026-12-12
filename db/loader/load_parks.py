# 전국도시공원정보표준데이터 CSV -> infra_facilities (PARK), 대전만
# 사용: python db/loader/load_parks.py "db/data/전국도시공원정보표준데이터.csv"
import os
import sys

import pandas as pd
import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

CITY_PREFIX = "대전"          # 주소가 이 글자로 시작하는 행만. 전국으로 넓힐 때는 None
INCLUDE_TYPES = None          # None 이면 공원구분 전부 포함. 거르려면 ["근린공원", "수변공원", ...]
COLS = ["관리번호", "공원명", "공원구분", "소재지도로명주소", "소재지지번주소", "위도", "경도"]

SQL = """
INSERT INTO infra_facilities (category_code, name, address, location, source, source_id)
VALUES ('PARK', %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326), 'PARK', %s)
ON CONFLICT (source, source_id) DO UPDATE SET
  name     = EXCLUDED.name,
  address  = EXCLUDED.address,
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
    print(f"  전체 {len(df)}건")
    if CITY_PREFIX:
        addr = df["소재지지번주소"].fillna("") + " " + df["소재지도로명주소"].fillna("")
        df = df[addr.str.strip().str.startswith(CITY_PREFIX)]
    if INCLUDE_TYPES:
        df = df[df["공원구분"].isin(INCLUDE_TYPES)]
    n_target = len(df)
    print("  공원구분 분포:", df["공원구분"].value_counts().to_dict())

    df = df.copy()
    df["lat"] = pd.to_numeric(df["위도"], errors="coerce")
    df["lon"] = pd.to_numeric(df["경도"], errors="coerce")
    df = df.dropna(subset=["관리번호", "lat", "lon"])
    df = df[df["lon"].between(124, 132) & df["lat"].between(33, 39)]

    n_before = len(df)
    df = df.drop_duplicates(subset=["관리번호"])
    if n_before != len(df):
        print(f"  주의: 관리번호 중복 {n_before - len(df)}건 제거 (전국 적재 시 공원이 사라질 수 있음)")
    print(f"  대상 {n_target}건 중 좌표 정상 {len(df)}건")

    rows = []
    for r in df.itertuples(index=False):
        address = r.소재지도로명주소 if isinstance(r.소재지도로명주소, str) and r.소재지도로명주소.strip() \
            else r.소재지지번주소
        rows.append((
            (r.공원명 or "")[:200],
            address[:300] if isinstance(address, str) else None,
            float(r.lon), float(r.lat),            # ST_MakePoint(경도, 위도). 이 파일은 위도가 먼저 나오니 순서 주의
            r.관리번호,
        ))
    return rows


def main(path):
    rows = build_rows(read_csv(path))
    with psycopg.connect(DB_URL) as conn:
        with conn.cursor() as cur:
            cur.executemany(SQL, rows)
    print(f"  적재(INSERT/UPDATE) {len(rows)}건")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("사용법: python db/loader/load_parks.py <csv경로>")
    main(sys.argv[1])