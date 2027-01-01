import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import '@/styles/tokens.css'
import App from '@/App.vue'

/** 三个角色入口共用的 Vue 启动代码；差异只在传入的门户路由器。 */
export function bootstrap(router) {
  const app = createApp(App)

  for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, component)
  }

  app.use(ElementPlus, { locale: zhCn })
  app.use(router)
  app.mount('#app')
}
