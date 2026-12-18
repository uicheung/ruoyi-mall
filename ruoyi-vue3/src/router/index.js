import { createWebHistory, createRouter } from 'vue-router'
/* Layout */
import Layout from '@/layout'

/**
 * Note: 路由配置项
 *
 * hidden: true                     // 当设置 true 的时候该路由不会再侧边栏出现 如401，login等页面，或者如一些编辑页面/edit/1
 * alwaysShow: true                 // 当你一个路由下面的 children 声明的路由大于1个时，自动会变成嵌套的模式--如组件页面
 *                                  // 只有一个时，会将那个子路由当做根路由显示在侧边栏--如引导页面
 *                                  // 若你想不管路由下面的 children 声明的个数都显示你的根路由
 *                                  // 你可以设置 alwaysShow: true，这样它就会忽略之前定义的规则，一直显示根路由
 * redirect: noRedirect             // 当设置 noRedirect 的时候该路由在面包屑导航中不可被点击
 * name:'router-name'               // 设定路由的名字，一定要填写不然使用<keep-alive>时会出现各种问题
 * query: '{"id": 1, "name": "ry"}' // 访问路由的默认传递参数
 * roles: ['admin', 'common']       // 访问路由的角色权限
 * permissions: ['a:a:a', 'b:b:b']  // 访问路由的菜单权限
 * meta : {
    noCache: true                   // 如果设置为true，则不会被 <keep-alive> 缓存(默认 false)
    title: 'title'                  // 设置该路由在侧边栏和面包屑中展示的名字
    icon: 'svg-name'                // 设置该路由的图标，对应路径src/assets/icons/svg
    breadcrumb: false               // 如果设置为false，则不会在breadcrumb面包屑中显示
    activeMenu: '/system/user'      // 当路由设置了该属性，则会高亮相对应的侧边栏。
  }
 */

// 公共路由
export const constantRoutes = [
  {
    path: '/redirect',
    component: Layout,
    hidden: true,
    children: [
      {
        path: '/redirect/:path(.*)',
        component: () => import('@/views/redirect/index.vue')
      }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/login'),
    hidden: true
  },
  {
    path: '/register',
    component: () => import('@/views/register'),
    hidden: true
  },
  // 用户端 H5 商城（独立 member 体系，静态路由，统一前缀 /m/）
  {
    path: '/m',
    component: () => import('@/views/mall/h5/MallLayout.vue'),
    hidden: true,
    meta: { public: true },
    children: [
      { path: 'home', component: () => import('@/views/mall/h5/Home.vue'), name: 'MallHome', meta: { title: '商城首页', public: true } },
      { path: 'category', component: () => import('@/views/mall/h5/Category.vue'), name: 'MallCategory', meta: { title: '分类', public: true } },
      { path: 'goods/:id', component: () => import('@/views/mall/h5/GoodsDetail.vue'), name: 'MallGoodsDetail', meta: { title: '商品详情', public: true } },
      { path: 'login', component: () => import('@/views/mall/h5/Login.vue'), name: 'MallLogin', meta: { title: '登录', public: true } },
      { path: 'register', component: () => import('@/views/mall/h5/Register.vue'), name: 'MallRegister', meta: { title: '注册', public: true } },
      { path: 'cart', component: () => import('@/views/mall/h5/Cart.vue'), name: 'MallCart', meta: { title: '购物车', requiresMember: true } },
      { path: 'checkout', component: () => import('@/views/mall/h5/Checkout.vue'), name: 'MallCheckout', meta: { title: '确认下单', requiresMember: true } },
      { path: 'pay/:orderId', component: () => import('@/views/mall/h5/Pay.vue'), name: 'MallPay', meta: { title: '模拟支付', requiresMember: true } },
      { path: 'pay-result/:orderId', component: () => import('@/views/mall/h5/PayResult.vue'), name: 'MallPayResult', meta: { title: '支付结果', requiresMember: true } },
      { path: 'orders', component: () => import('@/views/mall/h5/Orders.vue'), name: 'MallOrders', meta: { title: '我的订单', requiresMember: true } },
      { path: 'order/:id', component: () => import('@/views/mall/h5/OrderDetail.vue'), name: 'MallOrderDetail', meta: { title: '订单详情', requiresMember: true } },
      { path: 'aftersale/apply/:orderId', component: () => import('@/views/mall/h5/AftersaleApply.vue'), name: 'MallAftersaleApply', meta: { title: '申请售后', requiresMember: true } },
      { path: 'address', component: () => import('@/views/mall/h5/AddressList.vue'), name: 'MallAddress', meta: { title: '收货地址', requiresMember: true } },
      { path: 'address/edit/:id?', component: () => import('@/views/mall/h5/AddressEdit.vue'), name: 'MallAddressEdit', meta: { title: '编辑地址', requiresMember: true } },
      { path: 'profile', component: () => import('@/views/mall/h5/Profile.vue'), name: 'MallProfile', meta: { title: '我的', requiresMember: true } }
    ]
  },
  {
    path: "/:pathMatch(.*)*",
    component: () => import('@/views/error/404'),
    hidden: true
  },
  {
    path: '/401',
    component: () => import('@/views/error/401'),
    hidden: true
  },
  {
    path: '',
    component: Layout,
    redirect: '/index',
    children: [
      {
        path: '/index',
        component: () => import('@/views/index'),
        name: 'Index',
        meta: { title: '首页', icon: 'dashboard', affix: true }
      }
    ]
  },
  {
    path: '/lock',
    component: () => import('@/views/lock'),
    hidden: true,
    meta: { title: '锁定屏幕' }
  },
  {
    path: '/user',
    component: Layout,
    hidden: true,
    redirect: 'noredirect',
    children: [
      {
        path: 'profile/:activeTab?',
        component: () => import('@/views/system/user/profile/index'),
        name: 'Profile',
        meta: { title: '个人中心', icon: 'user' }
      }
    ]
  }
]

// 动态路由，基于用户权限动态去加载
export const dynamicRoutes = [
  {
    path: '/system/user-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:user:edit'],
    children: [
      {
        path: 'role/:userId(\\d+)',
        component: () => import('@/views/system/user/authRole'),
        name: 'AuthRole',
        meta: { title: '分配角色', activeMenu: '/system/user' }
      }
    ]
  },
  {
    path: '/system/role-auth',
    component: Layout,
    hidden: true,
    permissions: ['system:role:edit'],
    children: [
      {
        path: 'user/:roleId(\\d+)',
        component: () => import('@/views/system/role/authUser'),
        name: 'AuthUser',
        meta: { title: '分配用户', activeMenu: '/system/role' }
      }
    ]
  },
  {
    path: '/system/dict-data',
    component: Layout,
    hidden: true,
    permissions: ['system:dict:list'],
    children: [
      {
        path: 'index/:dictId(\\d+)',
        component: () => import('@/views/system/dict/data'),
        name: 'Data',
        meta: { title: '字典数据', activeMenu: '/system/dict' }
      }
    ]
  },
  {
    path: '/monitor/job-log',
    component: Layout,
    hidden: true,
    permissions: ['monitor:job:list'],
    children: [
      {
        path: 'index/:jobId(\\d+)',
        component: () => import('@/views/monitor/job/log'),
        name: 'JobLog',
        meta: { title: '调度日志', activeMenu: '/monitor/job' }
      }
    ]
  },
  {
    path: '/tool/gen-edit',
    component: Layout,
    hidden: true,
    permissions: ['tool:gen:edit'],
    children: [
      {
        path: 'index/:tableId(\\d+)',
        component: () => import('@/views/tool/gen/editTable'),
        name: 'GenEdit',
        meta: { title: '修改生成配置', activeMenu: '/tool/gen' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes: constantRoutes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  },
})

export default router
