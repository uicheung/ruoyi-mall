import Cookies from 'js-cookie'

// 会员端 Token Key，与管理端 Admin-Token 完全隔离
const MemberTokenKey = 'Member-Token'

export function getMemberToken() {
  return Cookies.get(MemberTokenKey)
}

export function setMemberToken(token) {
  return Cookies.set(MemberTokenKey, token)
}

export function removeMemberToken() {
  return Cookies.remove(MemberTokenKey)
}
