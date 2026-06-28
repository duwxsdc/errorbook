import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { useConfigStore } from './stores/config'
import 'vant/lib/index.css'
import './style.css'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia).use(router)

// 应用启动时加载全局个性化配置（名言 + AI 思考开关）
const configStore = useConfigStore(pinia)
configStore.load()

app.mount('#app')
