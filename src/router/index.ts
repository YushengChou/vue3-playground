import { createRouter, createWebHashHistory } from 'vue-router'

import Home from '@/pages/Home.vue'

const routes = [
  { path: '/', component: Home, meta: { title: '首頁 | 常用功能' } },
  { path: '/calculator', component: () => import('@/pages/common/Calculator.vue'), meta: { title: '計算機' } },
  { path: '/countdown', component: () => import('@/pages/common/Countdown.vue'), meta: { title: '倒數計時' } },
  { path: '/dice', component: () => import('@/pages/common/Dice.vue'), meta: { title: '擲骰子' } },
  { path: '/datecalculator', component: () => import('@/pages/common/DateCalculator.vue'), meta: { title: '日期計算' } },
  { path: '/wheel', component: () => import('@/pages/common/Wheel.vue'), meta: { title: '大轉盤' } },
  { path: '/skeleton', component: () => import('@/pages/common/SkeletonDemo.vue'), meta: { title: '骨架屏示範' } },
  { path: '/worldclock', component: () => import('@/pages/common/WorldClock.vue'), meta: { title: '世界時鐘' } },
  { path: '/currency', component: () => import('@/pages/common/CurrencyConverter.vue'), meta: { title: '匯率轉換' } },
  { path: '/qrcode', component: () => import('@/pages/common/QRCodeGenerator.vue'), meta: { title: 'QR Code 產生器' } },
  { path: '/banqi', component: () => import('@/pages/common/Banqi.vue'), meta: { title: '象棋暗棋' } },
  { path: '/location', component: () => import('@/pages/common/LocationDemo.vue'), meta: { title: '定位功能' } },
  { path: '/location-joystick', component: () => import('@/pages/common/LocationJoystick.vue'), meta: { title: '位置模擬器' } },
  { path: '/couple-calendar', component: () => import('@/pages/couple/CoupleCalendar.vue'), meta: { title: 'UsDay' } },
  { path: '/btn-naughty', component: () => import('@/pages/common/BtnNaughtyDemo.vue'), meta: { title: '調皮的按鈕' } },
  // Catch-all route to redirect back to home
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

export const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.afterEach((to) => {
  const title = to.meta.title as string
  if (title) {
    document.title = `${title} - Vue3 Playground`
  } else {
    document.title = 'Vue3 Playground'
  }
})
