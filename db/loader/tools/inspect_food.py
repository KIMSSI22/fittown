# 음식점 분류 있는지 확인 
# python db/loader/tools/inspect_food.py "db/data/소상공인시장진흥공단_상가(상권)정보_20260930/소상공인시장진흥공단_상가(상권)정보_대전_202609.csv"

import sys
import pandas as pd

path = sys.argv[1]
cols = ["상권업종대분류명", "상권업종중분류명", "상권업종소분류명"]

for enc in ("utf-8", "cp949"):
    try:
        df = pd.read_csv(path, usecols=cols, dtype=str, encoding=enc)
        break
    except UnicodeDecodeError:
        continue

print("대분류 목록:", df["상권업종대분류명"].unique().tolist())

food = df[df["상권업종대분류명"] == "음식"]
print("\n대분류 '음식' 행 수:", len(food))
print(food["상권업종중분류명"].value_counts())