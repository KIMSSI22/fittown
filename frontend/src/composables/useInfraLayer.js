import { onBeforeUnmount, ref, watch } from 'vue'
import { fetchFacilities } from '@/api/infra'
import { INFRA_BY_CODE, INFRA_CATEGORIES, INFRA_MAX_LEVEL } from '@/constants/infra'

// 카테고리 색 동그라미 마커 이미지 (SVG)
function markerImage(kakao, color) {
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" width="18" height="18">` +
    `<circle cx="9" cy="9" r="7" fill="${color}" stroke="white" stroke-width="2"/></svg>`
  return new kakao.maps.MarkerImage(
    'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg),
    new kakao.maps.Size(18, 18),
    { offset: new kakao.maps.Point(9, 9) },
  )
}

// 클러스터(여러 마커를 묶은 동그라미) 모양
function clusterStyle(color) {
  return {
    width: '36px',
    height: '36px',
    lineHeight: '36px',
    borderRadius: '50%',
    background: color,
    opacity: '0.85',
    color: '#fff',
    textAlign: 'center',
    fontWeight: 'bold',
    fontSize: '13px',
  }
}

// 마커를 눌렀을 때 보여 줄 내용. 이름은 textContent 로 넣어서 HTML 로 해석되지 않게 한다.
function infoContent(facility) {
  const box = document.createElement('div')
  box.style.cssText = 'padding:8px 10px;font-size:13px;line-height:1.5;min-width:140px'
  const title = document.createElement('strong')
  title.textContent = facility.name
  const category = document.createElement('div')
  category.style.color = '#6b7280'
  category.textContent = INFRA_BY_CODE[facility.categoryCode]?.label ?? facility.categoryCode
  box.append(title, category)
  if (facility.address) {
    const address = document.createElement('div')
    address.textContent = facility.address
    box.append(address)
  }
  return box
}

/**
 * 지도에 인프라 마커를 그린다.
 * 지도를 움직이거나 필터를 바꾸면 화면 영역의 시설을 다시 받아서 그린다.
 * @param {import('vue').ShallowRef} mapRef kakao.maps.Map 이 들어 있는 ref
 * @param {import('vue').Ref<string[]>} selected 선택된 카테고리 코드 목록
 */
export function useInfraLayer(mapRef, selected) {
  const loading = ref(false)
  const tooWide = ref(false) // 너무 넓게 보고 있어서 요청하지 않은 상태
  const error = ref(null)

  const clusterers = {} // 카테고리마다 클러스터러 하나 (클러스터 색을 카테고리별로)
  const images = {}
  let infoWindow = null
  let idleHandler = null
  let timer = null
  let requestSeq = 0 // 늦게 도착한 옛 응답을 버리기 위한 번호

  function setup(map) {
    const kakao = window.kakao
    for (const c of INFRA_CATEGORIES) {
      clusterers[c.code] = new kakao.maps.MarkerClusterer({
        map,
        averageCenter: true,
        minLevel: 4, // 레벨 4 이상(넓게 볼 때)부터 묶는다
        gridSize: 60,
        styles: [clusterStyle(c.color)],
      })
      images[c.code] = markerImage(kakao, c.color)
    }
    infoWindow = new kakao.maps.InfoWindow({ removable: true })
    idleHandler = () => scheduleLoad()
    kakao.maps.event.addListener(map, 'idle', idleHandler) // 이동, 확대가 끝났을 때
    scheduleLoad()
  }

  // 지도를 연달아 움직일 때 요청이 쏟아지지 않도록 300ms 기다렸다가 한 번만 요청
  function scheduleLoad() {
    clearTimeout(timer)
    timer = setTimeout(load, 300)
  }

  async function load() {
    const map = mapRef.value
    if (!map) return
    const seq = ++requestSeq

    if (selected.value.length === 0) {
      tooWide.value = false
      draw([])
      return
    }
    if (map.getLevel() > INFRA_MAX_LEVEL) {
      tooWide.value = true
      draw([])
      return
    }
    tooWide.value = false

    const bounds = map.getBounds()
    const sw = bounds.getSouthWest()
    const ne = bounds.getNorthEast()
    loading.value = true
    error.value = null
    try {
      const list = await fetchFacilities({
        categories: [...selected.value],
        sw: { lat: sw.getLat(), lng: sw.getLng() },
        ne: { lat: ne.getLat(), lng: ne.getLng() },
      })
      if (seq === requestSeq) draw(list)
    } catch (e) {
      if (seq === requestSeq) error.value = e.message ?? '시설을 불러오지 못했습니다'
    } finally {
      if (seq === requestSeq) loading.value = false
    }
  }

  function draw(list) {
    const kakao = window.kakao
    infoWindow?.close()

    const groups = {}
    for (const f of list) (groups[f.categoryCode] ??= []).push(f)

    for (const [code, clusterer] of Object.entries(clusterers)) {
      clusterer.clear()
      const markers = (groups[code] ?? []).map((f) => {
        const marker = new kakao.maps.Marker({
          position: new kakao.maps.LatLng(f.lat, f.lng),
          image: images[code],
          title: f.name,
        })
        kakao.maps.event.addListener(marker, 'click', () => {
          infoWindow.setContent(infoContent(f))
          infoWindow.open(mapRef.value, marker)
        })
        return marker
      })
      clusterer.addMarkers(markers)
    }
  }

  // 지도가 준비되면 한 번 설정
  const stopMapWatch = watch(
    mapRef,
    (map) => {
      if (map && !idleHandler) setup(map)
    },
    { immediate: true },
  )
  // 필터를 바꾸면 다시 요청
  watch(selected, scheduleLoad, { deep: true })

  onBeforeUnmount(() => {
    stopMapWatch()
    clearTimeout(timer)
    requestSeq++
    if (idleHandler && mapRef.value) {
      window.kakao.maps.event.removeListener(mapRef.value, 'idle', idleHandler)
    }
    Object.values(clusterers).forEach((c) => c.clear())
    infoWindow?.close()
  })

  return { loading, tooWide, error }
}