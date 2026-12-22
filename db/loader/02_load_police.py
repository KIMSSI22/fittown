# 경찰청 지구대·파출소 주소 현황 CSV -> infra_facilities (POLICE), 대전만
# 사용: python db/loader/02_load_police.py "db/data/경찰청_전국 지구대 파출소 주소 현황_20251231.csv"
#
# 원본에는 좌표가 없어서 도로명주소를 위치정보요약DB(address_geocode.py)로 좌표로 바꾼다.
# 위치정보요약DB 파일이 없으면 좌표를 구할 수 없으므로 중단한다.
import os
import sys

import pandas as pd
import psycopg

from address_geocode import ENTRC_PATH, load_entrances, parse_road_address

DB_URL = os.environ.get("DATABASE_URL", "postgresql://fittown:fittown@localhost:5432/fittown")

CITY_KEYWORD = "대전"     # 시도청 이름에 이 글자가 들어간 행만 적재
COLS = ["시도청", "경찰서", "관서명", "구분", "주소"]

# 적재된 행정동 경계 안에 있는 점만 넣는다. 그래서 01_regions.sql 을 먼저 실행해야 한다.
# source_id 는 좌표가 아니라 관서 이름이라서, 다시 적재할 때 좌표가 바뀌면 위치를 갱신하고
# adm_code 는 비워 둔다. (03_assign_adm_code.sql 이 다시 채운다)
SQL = """
INSERT INTO infra_facilities (category_code, name, address, location, source, source_id)
SELECT 'POLICE', %s, %s, p.pt, 'POLICE', %s
FROM (SELECT ST_SetSRID(ST_MakePoint(%s, %s), 4326) AS pt) AS p
WHERE EXISTS (SELECT 1 FROM regions r WHERE r.is_active AND ST_Contains(r.boundary, p.pt))
ON CONFLICT (source, source_id) DO UPDATE SET
  name     = EXCLUDED.name,
  address  = EXCLUDED.address,
  location = EXCLUDED.location,
  adm_code = CASE WHEN ST_Equals(infra_facilities.location, EXCLUDED.location)
                  THEN infra_facilities.adm_code ELSE NULL END
"""


def read_csv(path):
    for enc in ("utf-8", "cp949"):
        try:
            return pd.read_csv(path, usecols=COLS, dtype=str, encoding=enc)
        except UnicodeDecodeError:
            continue
    raise RuntimeError(f"인코딩을 읽지 못했습니다: {path}")


def facility_name(office, kind):
    """'을지' + '지구대' -> '을지지구대'. 관서명에 이미 구분이 붙어 있으면 그대로 쓴다"""
    if not office:
        return kind
    return office if office.endswith(kind) else f"{office}{kind}"


def build_rows(df, entrance):
    """대전 행만 골라 (이름, 주소, source_id, 경도, 위도) 로 바꾼다. 좌표를 못 찾은 행은 따로 돌려준다"""
    df = df[df["시도청"].str.contains(CITY_KEYWORD, na=False)].copy()
    for col in COLS:
        df[col] = df[col].fillna("").str.replace(r"\s+", " ", regex=True).str.strip()
    kinds = ", ".join(f"{k} {n}" for k, n in df["구분"].value_counts().items())
    print(f"  대전 {len(df)}곳 ({kinds})")

    rows, failed = [], []
    for r in df.itertuples(index=False):
        name = facility_name(r.관서명, r.구분)
        pos = entrance.get(parse_road_address(r.주소))
        if pos is None:
            failed.append((name, r.주소))
            continue
        source_id = f"{r.경찰서}|{r.관서명}|{r.구분}"
        rows.append((name[:200], r.주소[:300], source_id, pos[0], pos[1]))
    print(f"  주소로 좌표를 구한 곳 {len(rows)}곳, 못 구한 곳 {len(failed)}곳")
    return rows, failed


def main(path):
    entrance = load_entrances(ENTRC_PATH)
    if entrance is None:
        sys.exit("경찰 시설은 원본에 좌표가 없어서 위치정보요약DB가 꼭 필요합니다. "
                 "db/data/entrc_daejeon.txt 를 두고 다시 실행하세요")

    print(path)
    rows, failed = build_rows(read_csv(path), entrance)

    outside = []
    with psycopg.connect(DB_URL) as conn:       # with 블록이 끝나면 커밋, 에러면 롤백
        with conn.cursor() as cur:
            for name, address, source_id, lng, lat in rows:
                cur.execute(SQL, (name, address, source_id, lng, lat))
                if cur.rowcount == 0:           # 행정동 경계 밖이라 들어가지 않음
                    outside.append(name)
            cur.execute("SELECT count(*) FROM infra_facilities WHERE category_code = 'POLICE'")
            total = cur.fetchone()[0]

    for name, addr in failed:
        print(f"  [좌표 못 구함] {name} / {addr}")
    for name in outside:
        print(f"  [경계 밖이라 제외] {name}")
    print(f"  적재 결과: POLICE {total}곳")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit('사용법: python db/loader/02_load_police.py "<csv경로>"')
    main(sys.argv[1])