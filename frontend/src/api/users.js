import http from './http'

// 회원정보 수정. 현재 비밀번호는 항상 필요하고, newPassword 는 비밀번호를 바꿀 때만 보낸다.
export async function updateMe({ currentPassword, nickname, email, newPassword }) {
  const { data } = await http.put('/users/me', { currentPassword, nickname, email, newPassword })
  return data
}