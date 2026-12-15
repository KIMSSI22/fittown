// Access 토큰은 메모리에만 둔다. (localStorage 에 두면 XSS 로 탈취될 수 있다)
// 새로고침하면 사라지므로, 앱이 시작될 때 /api/auth/refresh 로 복원한다.
let accessToken = null

export const getAccessToken = () => accessToken
export const setAccessToken = (token) => {
  accessToken = token
}
export const clearAccessToken = () => {
  accessToken = null
}