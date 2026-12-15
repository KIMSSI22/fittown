import http from './http'

import { clearAccessToken } from '@/auth/tokenStore'

// 회원정보 수정. 현재 비밀번호는 항상 필요하고, newPassword 는 비밀번호를 바꿀 때만 보낸다.
export async function updateMe({ currentPassword, nickname, email, newPassword }) {
  const { data } = await http.put('/users/me', { currentPassword, nickname, email, newPassword })
  return data
}

// 회원 탈퇴. DELETE 에서 요청 본문을 보내려면 data 로 넘겨야 한다.
export async function withdraw(currentPassword) {
  await http.delete('/users/me', { data: { currentPassword } })
  clearAccessToken() // 서버가 Refresh 쿠키도 지워 주므로 이 브라우저는 완전히 로그아웃 상태가 된다
}