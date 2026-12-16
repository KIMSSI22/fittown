import http from './http'

// 내 저장 위치 (로그인 필요).
// 좌표는 사용자가 지도에서 찍은 핀, 이름은 사용자가 직접 입력한 것만 보낸다. (카카오 검색 결과는 저장하지 않는다)

export async function fetchSavedLocations() {
  const { data } = await http.get('/users/me/locations')
  return data
}

export async function createSavedLocation({ alias, lat, lng }) {
  const { data } = await http.post('/users/me/locations', { alias, lat, lng })
  return data
}

export async function deleteSavedLocation(id) {
  await http.delete(`/users/me/locations/${id}`)
}