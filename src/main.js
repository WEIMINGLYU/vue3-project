import './assets/main.css'

import { createPinia } from 'pinia'
import { createApp } from 'vue'

import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import { useTenantStore } from './stores/tenant'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)

const authStore = useAuthStore(pinia)
const tenantStore = useTenantStore(pinia)

authStore.bootstrap()
tenantStore.bootstrap(authStore.user)

app.use(router)
app.mount('#app')
