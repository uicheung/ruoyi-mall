import request from '@/utils/request'

// ============ 用户端 /mall/app/member ============

// 会员注册（匿名）
export function register(data) {
  return request({ url: '/mall/app/member/register', method: 'post', data })
}

// 会员登录（匿名）
export function login(data) {
  return request({ url: '/mall/app/member/login', method: 'post', data })
}

// 退出登录（会员）
export function logout() {
  return request({ url: '/mall/app/member/logout', method: 'post' })
}

// 当前会员信息（会员）
export function getProfile() {
  return request({ url: '/mall/app/member/profile', method: 'get' })
}

// ============ 管理端 /mall/admin/member ============

// 会员列表（分页，仅 mall_member）
export function listMember(query) {
  return request({ url: '/mall/admin/member/list', method: 'get', params: query })
}

// 会员详情
export function getMember(memberId) {
  return request({ url: '/mall/admin/member/' + memberId, method: 'get' })
}
