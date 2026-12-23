import { login, logout, getProfile } from '@/api/mall/member'
import { getMemberToken, setMemberToken, removeMemberToken } from '@/utils/memberAuth'
import { mergeLocalCartOnLogin } from '@/views/mall/h5/cart-helper'

const useMemberStore = defineStore(
  'member',
  {
    state: () => ({
      memberToken: getMemberToken(),
      memberId: '',
      nickName: '',
      memberInfo: {}
    }),
    actions: {
      // 会员登录
      login(credentials) {
        return new Promise((resolve, reject) => {
          login(credentials).then(res => {
            // request 响应拦截器返回 {code,msg,data}，业务数据在 res.data
            const data = res.data || res
            const token = data.token
            setMemberToken(token)
            this.memberToken = token
            this.memberId = data.memberId
            this.nickName = data.nickName || ''
            // 登录后把未登录期间暂存的本地购物车合并到数据库
            mergeLocalCartOnLogin().finally(() => resolve(res))
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 获取当前会员信息
      getInfo() {
        return new Promise((resolve, reject) => {
          getProfile().then(res => {
            const data = res.data || res
            this.memberInfo = data || {}
            this.memberId = data.memberId || this.memberId
            this.nickName = data.nickName || this.nickName
            resolve(res)
          }).catch(error => {
            reject(error)
          })
        })
      },
      // 会员退出登录
      logout() {
        return new Promise(resolve => {
          // 服务端登出为最好 effort，本地会话一定清除
          const done = () => {
            removeMemberToken()
            this.memberToken = ''
            this.memberId = ''
            this.nickName = ''
            this.memberInfo = {}
            resolve()
          }
          if (this.memberToken) {
            logout().then(done).catch(done)
          } else {
            done()
          }
        })
      }
    }
  }
)

export default useMemberStore
