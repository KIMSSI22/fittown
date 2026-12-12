# 버스정류장 데이터 정보 확인
# python db/loader/tools/inspect_bus.py "db/data/국토교통부_전국 버스정류장 위치정보_20261109.csv"


import sys
import pandas as pd

df = pd.read_csv(sys.argv[1], dtype=str, encoding="cp949")

print("전체 행:", len(df))
daejeon = df[df["도시명"].str.contains("대전", na=False)]
print("\n도시명에 '대전' 포함:", daejeon["도시명"].unique().tolist())
print("대전 행 수:", len(daejeon))
print("대전 도시코드:", daejeon["도시코드"].unique().tolist())
print("대전 관리도시명:", daejeon["관리도시명"].unique().tolist())

print("\n[정류장번호 중복 확인]")
print("전국 고유 개수:", df["정류장번호"].nunique(), "/ 전국 행:", len(df))
print("대전 고유 개수:", daejeon["정류장번호"].nunique(), "/ 대전 행:", len(daejeon))

print("\n대전 좌표 결측:", daejeon[["위도", "경도"]].isna().any(axis=1).sum())
print(daejeon[["위도", "경도"]].astype(float).describe().loc[["min", "max"]])