import { createRouter, createWebHistory } from 'vue-router'

// 路由配置：1:1 对应原型 routes.tsx
// Layout 包裹的底部导航页：首页 / 错题库 / 复习 / 学情
// 独立全屏页：上传 / 详情
const routes = [
  {
    path: '/',
    component: () => import('../layouts/Layout.vue'),
    children: [
      { path: '', component: () => import('../views/Home.vue') },
      { path: 'library', component: () => import('../views/Library.vue') },
      { path: 'review', component: () => import('../views/Review.vue') },
      { path: 'stats', component: () => import('../views/Stats.vue') },
    ],
  },
  {
    path: '/upload',
    component: () => import('../views/Upload.vue'),
  },
  {
    path: '/detail/:id',
    component: () => import('../views/Detail.vue'),
  },
  // 迭代新增：我的空间页面（独立全屏页，带返回栏）
  {
    path: '/myspace',
    component: () => import('../views/MySpace.vue'),
  },
]

const router = createRouter({
  history: createWebHistory('/errorbook/'),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

export default router
