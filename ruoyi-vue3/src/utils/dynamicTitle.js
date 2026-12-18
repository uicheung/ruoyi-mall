import defaultSettings from '@/settings'
import router from '@/router'
import useSettingsStore from '@/store/modules/settings'

// H5 商城默认标题（meta.title 缺失时回退，不显示 undefined）
const MALL_FALLBACK_TITLE = '商城'

/**
 * 动态修改标题
 */
export function useDynamicTitle() {
  const settingsStore = useSettingsStore()
  const route = router.currentRoute.value

  // 精确判定 H5：父路由匹配 /m，或路径为 /m 自身 / 以 /m/ 开头。
  // 禁用裸 startsWith('/m')，否则会误伤管理端 /monitor/job-log。
  const isH5 = route.matched.some(r => r.path === '/m')
    || route.path === '/m' || route.path.startsWith('/m/')

  if (isH5) {
    document.title = settingsStore.title || MALL_FALLBACK_TITLE
    return
  }

  // 管理端标题逻辑保持不变
  if (settingsStore.dynamicTitle) {
    document.title = settingsStore.title + ' - ' + defaultSettings.title
  } else {
    document.title = defaultSettings.title
  }
}