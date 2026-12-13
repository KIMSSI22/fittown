# CCTV정보 CSV -> infra_facilities (CCTV), 대전만
# 사용: python db/loader/load_cctv.py "db/data/CCTV정보.csv"
import os
import sys

import pandas as pd
import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

CITY_PREFIX = "대전"      # 주소나 관리기관명이 이 글자로 시작하는 행만 적재. 전국으로 넓힐 때는 None
COLS = ["관리기관명", "소재지도로명주소", "소재지지번주소", "설치목적구분", "WGS84위도", "WGS84경도"]

# 원본 좌표가 엉뚱한 곳(다른 시도, 바다 등)에 찍힌 행이 있어서(대전 약 1,000건),
# 적재된 행정동 경계 안에 있는 점만 넣는다. 그래서 01_regions.sql 을 먼저 실행해야 한다.
SQL = """
INSERT INTO infra_facilities (category_code, name, address, location, source, source_id)
SELECT 'CCTV', %s, %s, p.pt, 'CCTV', %s
FROM (SELECT ST_SetSRID(ST_MakePoint(%s, %s), 4326) AS pt) AS p
WHERE EXISTS (SELECT 1 FROM regions r WHERE r.is_active AND ST_Contains(r.boundary, p.pt))
ON CONFLICT (source, source_id) DO UPDATE SET
  name    = EXCLUDED.name,
  address = EXCLUDED.address
"""
# source_id가 좌표라서, 같은 ID면 위치도 같음. 그래서 location, adm_code는 갱신하지 않음


def read_csv(path):
    for enc in ("utf-8", "cp949"):
        try:
            return pd.read_csv(path, usecols=COLS, dtype=str, encoding=enc)
        except UnicodeDecodeError:
            continue
    raise RuntimeError(f"인코딩을 읽지 못했습니다: {path}")


def build_rows(df):
    df = df.copy()
    road = df["소재지도로명주소"].fillna("")
    jibun = df["소재지지번주소"].fillna("")
    agency = df["관리기관명"].fillna("")
    df["주소"] = road.where(road != "", jibun)

    if CITY_PREFIX:
        is_city = (df["주소"].str.startswith(CITY_PREFIX)
                   | (df["주소"].eq("") & agency.str.startswith(CITY_PREFIX)))
        df = df[is_city]
    n_target = len(df)

    df["경도"] = pd.to_numeric(df["WGS84경도"], errors="coerce")
    df["위도"] = pd.to_numeric(df["WGS84위도"], errors="coerce")
    df = df.dropna(subset=["경도", "위도"])
    # 한국 좌표 범위 밖이면 제외 (경도/위도 뒤바뀜, 0 등 오류 방어)
    df = df[df["경도"].between(124, 132) & df["위도"].between(33, 39)]

    # 고유 ID가 없어서 좌표(소수 6자리, 약 10cm)로 만들고, 같은 좌표는 1곳으로 합침
    df["source_id"] = df["위도"].map("{:.6f}".format) + "," + df["경도"].map("{:.6f}".format)
    df = df.drop_duplicates(subset=["source_id"])

    print(f"  대상 {n_target}건 중 좌표 정상, 중복 제거 후 {len(df)}곳")

    rows = []
    for r in df.itertuples(index=False):
        purpose = r.설치목적구분 if isinstance(r.설치목적구분, str) and r.설치목적구분 else None
        name = f"CCTV ({purpose})" if purpose else "CCTV"
        rows.append((
            name[:200],
            (r.주소 or None) and r.주소[:300],
            r.source_id,
            float(r.경도), float(r.위도),
        ))
    return rows


def main(paths):
    with psycopg.connect(DB_URL) as conn:       # with 블록이 끝나면 커밋, 에러면 롤백
        with conn.cursor() as cur:
            for path in paths:
                print(path)
                rows = build_rows(read_csv(path))
                cur.executemany(SQL, rows)
                cur.execute("SELECT count(*) FROM infra_facilities WHERE category_code = 'CCTV'")
                print(f"  대전 경계 안 적재 결과: CCTV {cur.fetchone()[0]}곳")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("사용법: python db/loader/load_cctv.py <csv경로>")
    main(sys.argv[1:])