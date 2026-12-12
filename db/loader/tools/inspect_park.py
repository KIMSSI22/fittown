# 공원 데이터 구성 확인 
# python db/loader/tools/inspect_park.py "db/data/전국도시공원정보표준데이터.csv"

import sys
import pandas as pd

path = sys.argv[1]

for enc in ("utf-8", "cp949"):
    try:
        df = pd.read_csv(path, dtype=str, encoding=enc)
        print("인코딩:", enc); break
    except UnicodeDecodeError:
        continue

print("전체 행:", len(df))
print("관리번호 고유:", df["관리번호"].nunique(), "/", len(df))

addr = df["소재지지번주소"].fillna("") + " " + df["소재지도로명주소"].fillna("")
d = df[addr.str.strip().str.startswith("대전")].copy()
print("\n대전 행:", len(d), "| 대전 관리번호 고유:", d["관리번호"].nunique())
print("대전 관리번호 앞 5자리:", d["관리번호"].str[:5].value_counts().to_dict())

print("\n[공원구분, 대전]")
print(d["공원구분"].value_counts().to_string())

lat = pd.to_numeric(d["위도"], errors="coerce")
lon = pd.to_numeric(d["경도"], errors="coerce")
print("\n대전 좌표 결측:", (lat.isna() | lon.isna()).sum())
print("위도", lat.min(), lat.max(), "| 경도", lon.min(), lon.max())

dup = d[d["관리번호"].duplicated(keep=False)].sort_values("관리번호")
print("\n[대전 관리번호 중복]", len(dup), "건")
print(dup[["관리번호", "공원명", "위도", "경도"]].head(10).to_string(index=False))