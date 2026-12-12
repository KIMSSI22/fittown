# 건강보험심사평가원 병원정보서비스 CSV -> infra_facilities (HOSPITAL), 대전만
# 사용: python db/loader/load_hospitals.py "db/data/1.병원정보서비스(2026.9.).csv"
import os
import sys

import pandas as pd
import psycopg

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

SIDO_NAME = "대전"            # 시도코드명이 이 값인 행만. 전국으로 넓힐 때는 None
INCLUDE_TYPES = [             # 종별코드명 중 HOSPITAL 로 적재할 것
    "상급종합", "종합병원", "병원", "의원",
    "치과병원", "치과의원", "한방병원", "한의원",
    "정신병원", "보건소", "보건지소", "보건진료소",
    # 제외: 요양병원, 조산원
]
COLS = ["암호화요양기호", "요양기관명", "종별코드명", "시도코드명", "주소", "좌표(X)", "좌표(Y)"]

SQL = """
INSERT INTO infra_facilities (category_code, name, address, location, source, source_id)
VALUES ('HOSPITAL', %s, %s, ST_SetSRID(ST_MakePoint(%s, %s), 4326), 'HOSPITAL', %s)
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
    if SIDO_NAME:
        df = df[df["시도코드명"] == SIDO_NAME]
    df = df[df["종별코드명"].isin(INCLUDE_TYPES)]
    n_target = len(df)
    print("  종별 분포:", df["종별코드명"].value_counts().to_dict())

    df = df.copy()
    df["x"] = pd.to_numeric(df["좌표(X)"], errors="coerce")
    df["y"] = pd.to_numeric(df["좌표(Y)"], errors="coerce")
    df = df.dropna(subset=["암호화요양기호", "x", "y"])
    df = df[df["x"].between(124, 132) & df["y"].between(33, 39)]
    df = df.drop_duplicates(subset=["암호화요양기호"])
    print(f"  대상 {n_target}건 중 좌표 정상 {len(df)}건")

    return [
        ((r.요양기관명 or "")[:200],
         r.주소[:300] if isinstance(r.주소, str) else None,
         float(r.x), float(r.y), r.암호화요양기호)
        for r in df.itertuples(index=False)
    ]


def main(path):
    rows = build_rows(read_csv(path))
    with psycopg.connect(DB_URL) as conn:
        with conn.cursor() as cur:
            cur.executemany(SQL, rows)
    print(f"  적재(INSERT/UPDATE) {len(rows)}건")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("사용법: python db/loader/load_hospitals.py <csv경로>")
    main(sys.argv[1])