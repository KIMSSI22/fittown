import { createRouter, createWebHistory } from 'vue-router'
import RegionRecommendView from '@/views/RegionRecommendView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', name: 'region', component: RegionRecommendView },
    {
      path: '/location',
      name: 'location',
      component: () => import('@/views/LocationAnalysisView.vue'),
    },
    { path: '/route', name: 'route', component: () => import('@/views/RouteView.vue') },
    { path: '/board', name: 'board', component: () => import('@/views/BoardView.vue') },
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    { path: '/signup', name: 'signup', component: () => import('@/views/SignupView.vue') },
  ],
})

export default router
