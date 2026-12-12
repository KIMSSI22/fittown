# 편의점 분류 있는지 확인 
# python db/loader/tools/inspect_category.py "db/data/소상공인시장진흥공단_상가(상권)정보_20260930/소상공인시장진흥공단_상가(상권)정보_대전_202609.csv" 편의점

import sys
import pandas as pd

path = sys.argv[1]
keyword = sys.argv[2]          # 예: 편의점

cols = ["상권업종대분류명", "상권업종중분류명", "상권업종소분류코드", "상권업종소분류명", "시도명"]

for enc in ("utf-8", "cp949"):
    try:
        df = pd.read_csv(path, usecols=cols, dtype=str, encoding=enc)
        break
    except UnicodeDecodeError:
        continue

print("전체 행 수:", len(df))
print("\n시도명:", df["시도명"].unique().tolist())

hit = df[df["상권업종소분류명"].str.contains(keyword, na=False)]
print(f"\n소분류명에 '{keyword}' 포함된 행 수:", len(hit))
print(hit.groupby(
    ["상권업종대분류명", "상권업종중분류명", "상권업종소분류코드", "상권업종소분류명"]
).size())