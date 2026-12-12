# csv 컬럼 확인하는 코드 
# python db/loader/tools/inspect_csv.py "db/data/소상공인시장진흥공단_상가(상권)정보_20260930/소상공인시장진흥공단_상가(상권)정보_대전_202609.csv"
# python db/loader/tools/inspect_csv.py "db/data/국토교통부_전국 버스정류장 위치정보_20261109.csv"
# python db/loader/tools/inspect_csv.py "db/data/1.병원정보서비스(2026.9.).csv"
# python db/loader/tools/inspect_csv.py "db/data/전국도시공원정보표준데이터.csv"

import sys
import pandas as pd

path = sys.argv[1]

for enc in ("utf-8", "cp949"):
    try:
        df = pd.read_csv(path, nrows=5, encoding=enc)
        print(f"인코딩: {enc}")
        print("컬럼:", df.columns.tolist())
        print(df.head())
        break
    except UnicodeDecodeError:
        continue