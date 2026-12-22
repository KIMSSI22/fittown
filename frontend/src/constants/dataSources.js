// "데이터 출처" 화면에 보여 줄 목록.
// 데이터를 새로 적재하거나 원본을 바꾸면 여기도 같이 고친다. (db/loader/README.md 의 적재 기준과 맞춘다)
// date: 원본 자료의 기준 시점(파일 이름이나 제공처 표기 기준). 모르면 ''

// 지역 점수와 지도 시설에 쓰는 공공데이터
export const DATA_SOURCES = [
  {
    item: '행정동 경계',
    name: '행정동 경계 (통계청 SGIS 기반)',
    provider: 'vuski/admdongkor',
    date: '2026-10-01',
    license: 'CC BY 4.0',
    url: 'https://github.com/vuski/admdongkor',
  },
  {
    item: '편의점, 음식점',
    name: '상가(상권)정보',
    provider: '소상공인시장진흥공단',
    date: '2026-09-30',
    url: 'https://www.data.go.kr',
  },
  {
    item: '버스 정류장',
    name: '전국 버스정류장 위치정보',
    provider: '국토교통부',
    date: '2026-11-09',
    url: 'https://www.data.go.kr',
  },
  {
    item: '병원',
    name: '병원정보서비스',
    provider: '건강보험심사평가원',
    date: '2026-09',
    url: 'https://www.data.go.kr',
  },
  {
    item: '공원',
    name: '전국도시공원정보표준데이터',
    provider: '공공데이터포털 (각 지방자치단체)',
    date: '',
    url: 'https://www.data.go.kr',
  },
  {
    item: 'CCTV',
    name: 'CCTV정보 (전국CCTV표준데이터)',
    provider: '공공데이터포털 (각 지방자치단체)',
    date: '',
    url: 'https://www.data.go.kr',
  },
  {
    item: '지구대, 파출소',
    name: '전국 지구대 파출소 주소 현황',
    provider: '경찰청',
    date: '2025-12-31',
    url: 'https://www.data.go.kr',
  },
  {
    item: '위치 보정',
    name: '도로명주소 위치정보요약DB',
    provider: '행정안전부 (도로명주소 개발자센터)',
    date: '2026-12-14',
    note: '원본에 위치가 없는 대덕구 CCTV 일부와 지구대, 파출소의 위치를 도로명주소로 찾아 보정',
    url: 'https://business.juso.go.kr',
  },
]

// 화면에서 실시간으로 부르는 외부 서비스 (결과는 저장하지 않는다)
export const SERVICE_SOURCES = [
  {
    item: '지도, 장소 검색',
    name: '카카오맵 API',
    provider: '카카오',
    url: 'https://apis.map.kakao.com',
  },
  {
    item: '도보 길찾기',
    name: 'TMAP API',
    provider: 'TMAP (SK open API)',
    url: 'https://openapi.sk.com',
  },
  { item: 'AI 조건 분석, 비교 리포트', name: 'Claude', provider: 'Anthropic' },
]