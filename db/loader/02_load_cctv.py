# CCTV정보 CSV -> infra_facilities (CCTV), 대전만
# 사용: python db/loader/02_load_cctv.py "db/data/CCTV정보.csv"
#
# 원본의 대덕구 행은 좌표를 모르는 곳에 가짜 좌표(36.1, 127.1)가 들어 있다.
# 위치정보요약DB(db/data/entrc_daejeon.txt)가 있으면 그 행의 도로명주소로 건물 출입구 좌표를 찾아 바꾸고,
# 파일이 없으면 경고만 남기고 가짜 좌표 행은 제외한다.
import os
import re
import sys

import pandas as pd
import psycopg
from pyproj import Transformer

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")
ENTRC_PATH = os.environ.get("ENTRC_PATH", "db/data/entrc_daejeon.txt")

CITY_PREFIX = "대전"      # 주소나 관리기관명이 이 글자로 시작하는 행만 적재. 전국으로 넓힐 때는 None
COLS = ["관리기관명", "소재지도로명주소", "소재지지번주소", "설치목적구분", "WGS84위도", "WGS84경도"]

# 좌표를 모르는 행에 원본이 넣어 둔 가짜 좌표 (위도, 경도)
PLACEHOLDER = (36.1, 127.1)

# 위치정보요약DB의 좌표는 UTM-K(GRS80)라서 위경도(WGS84)로 바꿔야 한다
UTMK_TO_WGS84 = Transformer.from_crs("EPSG:5179", "EPSG:4326", always_xy=True)

# 위치정보요약DB 컬럼 순서 (도로명주소DB 레이아웃)
ENTRC_COLS = ["시군구코드", "출입구일련번호", "법정동코드", "시도명", "시군구명", "읍면동명",
              "도로명코드", "도로명", "지하여부", "건물본번", "건물부번", "건물명", "우편번호",
              "건물용도분류", "건물군여부", "관할행정동", "X좌표", "Y좌표"]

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


# ---- 도로명주소 -> 좌표 (가짜 좌표 복구) ----

HEAD = re.compile(r"^대전광역시\s+(\S+구)\s+(.*)$")
PAREN = re.compile(r"\([^)]*\)")
# 예: '중리로43번길 6-9', '대덕대로 1417번길 40', '선비마을로 155', '송촌로 54 지하1'
ROAD_BODY = re.compile(r"^(.+?(?:로|길)(?:\s*\d+번?길)?)\s*(지하)?\s*(\d+)(?:-(\d+))?$")


def parse_road_address(addr):
    """도로명주소를 (시군구, 도로명, 지하여부, 본번, 부번) 키로 바꾼다. 도로명+건물번호 형태가 아니면 None"""
    if not isinstance(addr, str):
        return None
    m = HEAD.match(addr.strip())
    if not m:
        return None
    gu, rest = m.groups()
    rest = PAREN.sub("", rest).strip()  # 괄호 안 설명(법정동, 지번 등)은 버린다
    # '대덕구 대덕구 중리서로', '대전 대덕구 쌍청당로'처럼 앞에 붙은 중복 표기를 걷어 낸다
    rest = re.sub(rf"^(?:대전(?:광역시)?\s+)?(?:{re.escape(gu)}\s+)?", "", rest).strip()
    rm = ROAD_BODY.match(rest)
    if not rm:
        return None
    road, under, main, sub = rm.groups()
    return (gu, re.sub(r"\s+", "", road), "1" if under else "0", int(main), int(sub or 0))


def load_entrances(path):
    """위치정보요약DB를 읽어 도로명주소 키 -> (경도, 위도) 로 만든다. 파일이 없으면 None"""
    if not os.path.exists(path):
        print(f"  경고: 위치정보요약DB({path})가 없어 가짜 좌표 복구를 건너뜁니다")
        return None

    use = ["시도명", "시군구명", "도로명", "지하여부", "건물본번", "건물부번", "X좌표", "Y좌표"]
    ent = None
    for enc in ("utf-8", "cp949"):
        try:
            ent = pd.read_csv(path, sep="|", names=ENTRC_COLS, header=None, usecols=use,
                              dtype=str, encoding=enc)
            break
        except UnicodeDecodeError:
            continue
    if ent is None:
        raise RuntimeError(f"인코딩을 읽지 못했습니다: {path}")

    ent = ent.apply(lambda s: s.str.strip())
    ent = ent[ent["시도명"] == "대전광역시"]
    ent = ent.assign(x=pd.to_numeric(ent["X좌표"], errors="coerce"),
                     y=pd.to_numeric(ent["Y좌표"], errors="coerce"))
    ent = ent.dropna(subset=["x", "y"])  # 비공개 건물은 좌표가 없다

    lng, lat = UTMK_TO_WGS84.transform(ent["x"].to_numpy(), ent["y"].to_numpy())
    main = pd.to_numeric(ent["건물본번"], errors="coerce").fillna(0).astype(int)
    sub = pd.to_numeric(ent["건물부번"], errors="coerce").fillna(0).astype(int)
    keys = zip(ent["시군구명"], ent["도로명"].str.replace(" ", "", regex=False), ent["지하여부"], main, sub)

    entrance = {}
    for key, lo, la in zip(keys, lng, lat):
        entrance.setdefault(key, (float(lo), float(la)))  # 같은 주소가 여러 줄이면 첫 줄만 쓴다
    print(f"  위치정보요약DB: 좌표가 있는 건물 {len(entrance)}곳")
    return entrance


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