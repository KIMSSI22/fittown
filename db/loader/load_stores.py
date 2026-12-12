# pip install pandas "psycopg[binary]"

# 상권정보 CSV -> infra_facilities (편의점, 음식점)
# 사용: python db/loader/load_stores.py "db/data/소상공인시장진흥공단_상가(상권)정보_20260930/소상공인시장진흥공단_상가(상권)정보_대전_202609.csv" [다른파일.csv ...]
import os
import sys

import pandas as pd
import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

CONVENIENCE_CODE = "G20405"   # 상권업종소분류코드: 편의점
FOOD_MAJOR = "음식"            # 상권업종대분류명: 음식 전체를 RESTAURANT 으로

COLS = ["상가업소번호", "상호명", "지점명", "상권업종대분류명", "상권업종소분류코드",
        "도로명주소", "지번주소", "경도", "위도"]

SQL = """
INSERT INTO infra_facilities (category_code, name, address, location, source, source_id)
VALUES (%s, %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326), 'STORE', %s)
ON CONFLICT (source, source_id) DO UPDATE SET
  category_code = EXCLUDED.category_code,
  name          = EXCLUDED.name,
  address       = EXCLUDED.address,
  adm_code      = CASE WHEN ST_Equals(infra_facilities.location, EXCLUDED.location)
                       THEN infra_facilities.adm_code ELSE NULL END,
  location      = EXCLUDED.location
"""


def read_csv(path):
    for enc in ("utf-8", "cp949"):
        try:
            return pd.read_csv(path, usecols=COLS, dtype=str, encoding=enc)
        except UnicodeDecodeError:
            continue
    raise RuntimeError(f"인코딩을 읽지 못했습니다: {path}")


def build_rows(df):
    df = df.copy()
    df["category"] = None
    df.loc[df["상권업종소분류코드"] == CONVENIENCE_CODE, "category"] = "CONVENIENCE"
    df.loc[df["상권업종대분류명"] == FOOD_MAJOR, "category"] = "RESTAURANT"
    df = df[df["category"].notna()]
    n_target = len(df)

    df["경도"] = pd.to_numeric(df["경도"], errors="coerce")
    df["위도"] = pd.to_numeric(df["위도"], errors="coerce")
    df = df.dropna(subset=["상가업소번호", "경도", "위도"])
    # 한국 좌표 범위 밖이면 제외 (경도/위도 뒤바뀜, 0 등 오류 방어)
    df = df[df["경도"].between(124, 132) & df["위도"].between(33, 39)]
    df = df.drop_duplicates(subset=["상가업소번호"])

    print(f"  대상 {n_target}건 중 좌표 정상 {len(df)}건")

    rows = []
    for r in df.itertuples(index=False):
        name = r.상호명 if pd.isna(r.지점명) or not r.지점명 else f"{r.상호명} {r.지점명}"
        address = r.도로명주소 if isinstance(r.도로명주소, str) and r.도로명주소 else r.지번주소
        rows.append((
            r.category,
            (name or "")[:200],
            (address or None) and address[:300],
            float(r.경도), float(r.위도),
            r.상가업소번호,
        ))
    return rows


def main(paths):
    with psycopg.connect(DB_URL) as conn:       # with 블록이 끝나면 커밋, 에러면 롤백
        with conn.cursor() as cur:
            for path in paths:
                print(path)
                rows = build_rows(read_csv(path))
                cur.executemany(SQL, rows)
                print(f"  적재 {len(rows)}건")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("사용법: python db/loader/load_stores.py <csv경로> [<csv경로> ...]")
    main(sys.argv[1:])