let loading = null

export function loadKakaoMap() {
  if (window.kakao?.maps?.Map) return Promise.resolve(window.kakao)
  if (loading) return loading

  loading = new Promise((resolve, reject) => {
    const script = document.createElement('script')
    // autoload=false: 스크립트를 받은 뒤 kakao.maps.load()로 직접 초기화
    // clusterer: 인프라 마커 클러스터, services: 주소·장소 검색
    script.src =
      `https://dapi.kakao.com/v2/maps/sdk.js?appkey=${import.meta.env.VITE_KAKAO_JS_KEY}` +
      `&autoload=false&libraries=services,clusterer`
    script.onload = () => window.kakao.maps.load(() => resolve(window.kakao))
    script.onerror = () => {
      loading = null
      reject(new Error('카카오맵 SDK를 불러오지 못했습니다'))
    }
    document.head.appendChild(script)
  })
  return loading
}
