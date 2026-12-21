// 가입, 회원정보 수정에서 같이 쓰는 입력 규칙. 백엔드 AuthRules 와 맞춘다.

export const LOGIN_ID_RE = /^[a-zA-Z0-9_]{4,20}$/
export const LOGIN_ID_MESSAGE = '아이디는 영문, 숫자, _ 로 4~20자여야 합니다'

// 영문, 숫자, 특수문자를 각각 1자 이상 포함한 8~50자. 한글과 공백은 불가
export const PASSWORD_RE = /^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[^A-Za-z0-9])[\x21-\x7E]{8,50}$/
export const PASSWORD_MESSAGE =
  '비밀번호는 영문, 숫자, 특수문자를 모두 포함해 8~50자여야 합니다 (한글, 공백 불가)'
export const PASSWORD_PLACEHOLDER = '8~50자, 영문·숫자·특수문자 포함'

export const NICKNAME_MESSAGE = '닉네임은 2~20자로 입력해 주세요'

// 앞뒤 공백을 뺀 길이로 본다
export function isValidNickname(nickname) {
  const length = nickname.trim().length
  return length >= 2 && length <= 20
}