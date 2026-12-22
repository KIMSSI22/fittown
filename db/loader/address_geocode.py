# 도로명주소 -> 좌표 변환 공통 코드 (CCTV, 경찰 로더가 함께 쓴다)
# 위치정보요약DB(db/data/entrc_daejeon.txt, 도로명주소 개발자센터)에서 건물 출입구 좌표를 찾는다.
#
# 사용 예:
#   entrance = load_entrances(ENTRC_PATH)          # 파일이 없으면 None
#   pos = entrance.get(parse_road_address(주소))   # (경도, 위도) 또는 None
import os
import re

import pandas as pd
from pyproj import Transformer

ENTRC_PATH = os.environ.get("ENTRC_PATH", "db/data/entrc_daejeon.txt")

# 위치정보요약DB의 좌표는 UTM-K(GRS80)라서 위경도(WGS84)로 바꿔야 한다
UTMK_TO_WGS84 = Transformer.from_crs("EPSG:5179", "EPSG:4326", always_xy=True)

# 위치정보요약DB 컬럼 순서 (도로명주소DB 레이아웃)
ENTRC_COLS = ["시군구코드", "출입구일련번호", "법정동코드", "시도명", "시군구명", "읍면동명",
              "도로명코드", "도로명", "지하여부", "건물본번", "건물부번", "건물명", "우편번호",
              "건물용도분류", "건물군여부", "관할행정동", "X좌표", "Y좌표"]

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
        print(f"  경고: 위치정보요약DB({path})가 없어 도로명주소 좌표 변환을 건너뜁니다")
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