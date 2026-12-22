import { createRouter, createWebHistory } from 'vue-router'
import RegionRecommendView from '@/views/RegionRecommendView.vue'
import { useAuthStore } from '@/stores/auth'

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
    {
      path: '/board',
      children: [
        { path: '', name: 'board', component: () => import('@/views/board/BoardListView.vue') },
        {
          path: 'write',
          name: 'board-write',
          component: () => import('@/views/board/BoardWriteView.vue'),
          meta: { requiresAuth: true },
        },
        {
          path: ':id(\\d+)',
          name: 'board-detail',
          component: () => import('@/views/board/BoardDetailView.vue'),
        },
        {
          path: ':id(\\d+)/edit',
          name: 'board-edit',
          component: () => import('@/views/board/BoardWriteView.vue'),
          meta: { requiresAuth: true },
        },
      ],
    },
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    { path: '/signup', name: 'signup', component: () => import('@/views/SignupView.vue') },
    {
      path: '/sources',
      name: 'sources',
      component: () => import('@/views/DataSourcesView.vue'),
    },
    {
      path: '/mypage',
      component: () => import('@/views/mypage/MyPageLayout.vue'),
      meta: { requiresAuth: true, hideAppSidebar: true },
      redirect: '/mypage/profile',
      children: [
        {
          path: 'profile',
          name: 'mypage-profile',
          component: () => import('@/views/mypage/MyPageProfileView.vue'),
        },
        {
          path: 'infra',
          name: 'mypage-infra',
          component: () => import('@/views/mypage/MyPageInfraView.vue'),
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()

  // 로그인이 필요한 화면: 로그인 복원이 끝난 뒤에 판단한다
  if (to.meta.requiresAuth) {
    await auth.init()
    if (!auth.isLoggedIn) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
  }

  // 이미 로그인했으면 로그인, 가입 화면은 열지 않는다
  if (to.name === 'login' || to.name === 'signup') {
    await auth.init()
    if (auth.isLoggedIn) return '/'
  }
})

export default router