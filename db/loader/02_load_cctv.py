# CCTV정보 CSV -> infra_facilities (CCTV), 대전만
# 사용: python db/loader/02_load_cctv.py "db/data/CCTV정보.csv"
#
# 원본의 대덕구 행은 좌표를 모르는 곳에 가짜 좌표(36.1, 127.1)가 들어 있다.
# 위치정보요약DB(db/data/entrc_daejeon.txt)가 있으면 그 행의 도로명주소로 건물 출입구 좌표를 찾아 바꾸고,
# 파일이 없으면 경고만 남기고 가짜 좌표 행은 제외한다. (주소 -> 좌표 변환은 address_geocode.py)
import os
import sys

import pandas as pd
import psycopg

from address_geocode import ENTRC_PATH, load_entrances, parse_road_address

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

CITY_PREFIX = "대전"      # 주소나 관리기관명이 이 글자로 시작하는 행만 적재. 전국으로 넓힐 때는 None
COLS = ["관리기관명", "소재지도로명주소", "소재지지번주소", "설치목적구분", "WGS84위도", "WGS84경도"]

# 좌표를 모르는 행에 원본이 넣어 둔 가짜 좌표 (위도, 경도)
PLACEHOLDER = (36.1, 127.1)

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


def restore_placeholder_coords(df, entrance):
    """가짜 좌표 행은 도로명주소로 좌표를 바꾸고, 못 찾으면 제외한다"""
    fake = (df["위도"].round(6) == PLACEHOLDER[0]) & (df["경도"].round(6) == PLACEHOLDER[1])
    n_fake = int(fake.sum())
    if n_fake == 0:
        return df, 0
    if entrance is None:
        print(f"  가짜 좌표 {n_fake}건은 복구하지 못해 제외합니다")
        return df[~fake], 0

    df = df.copy()
    restored = 0
    drop = []
    for idx in df.index[fake]:
        pos = entrance.get(parse_road_address(df.at[idx, "소재지도로명주소"]))
        if pos:
            df.at[idx, "경도"], df.at[idx, "위도"] = pos
            restored += 1
        else:
            drop.append(idx)
    print(f"  가짜 좌표 {n_fake}건 중 도로명주소로 복구 {restored}건, 못 찾아 제외 {len(drop)}건")
    return df.drop(index=drop), restored


def build_rows(df, entrance):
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

    df, restored = restore_placeholder_coords(df, entrance)

    # 고유 ID가 없어서 좌표(소수 6자리, 약 10cm)로 만들고, 같은 좌표는 1곳으로 합침
    df["source_id"] = df["위도"].map("{:.6f}".format) + "," + df["경도"].map("{:.6f}".format)
    df = df.drop_duplicates(subset=["source_id"])

    print(f"  대상 {n_target}건 중 좌표 정상(복구 {restored}건 포함), 중복 제거 후 {len(df)}곳")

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
    entrance = load_entrances(ENTRC_PATH)
    with psycopg.connect(DB_URL) as conn:       # with 블록이 끝나면 커밋, 에러면 롤백
        with conn.cursor() as cur:
            for path in paths:
                print(path)
                rows = build_rows(read_csv(path), entrance)
                cur.executemany(SQL, rows)
                cur.execute("SELECT count(*) FROM infra_facilities WHERE category_code = 'CCTV'")
                print(f"  대전 경계 안 적재 결과: CCTV {cur.fetchone()[0]}곳")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("사용법: python db/loader/02_load_cctv.py <csv경로>")
    main(sys.argv[1:])