import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      component: () => import('@/layouts/FrontLayout.vue'),
      children: [
        { path: '', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
        { path: 'works', name: 'works', component: () => import('@/views/WorkList.vue'), meta: { title: '作品' } },
        {
          path: 'works/:id',
          name: 'work-detail',
          component: () => import('@/views/WorkDetail.vue'),
          meta: { title: '作品详情' }
        },
        {
          path: 'locations',
          name: 'locations',
          component: () => import('@/views/LocationList.vue'),
          meta: { title: '点位' }
        },
        {
          path: 'locations/:id',
          name: 'location-detail',
          component: () => import('@/views/LocationDetail.vue'),
          meta: { title: '点位详情' }
        },
        { path: 'routes', name: 'routes', component: () => import('@/views/RouteList.vue'), meta: { title: '打卡路线' } },
        {
          path: 'routes/new',
          name: 'route-new',
          component: () => import('@/views/RouteEditor.vue'),
          meta: { title: '创建路线', requiresAuth: true }
        },
        {
          path: 'routes/:id',
          name: 'route-detail',
          component: () => import('@/views/RouteDetail.vue'),
          meta: { title: '路线详情' }
        },
        {
          path: 'submit',
          name: 'submit',
          component: () => import('@/views/SubmitLocation.vue'),
          meta: { title: '投稿点位', requiresAuth: true }
        },
        {
          path: 'profile',
          name: 'profile',
          component: () => import('@/views/Profile.vue'),
          meta: { title: '个人中心', requiresAuth: true }
        }
      ]
    },
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { title: '登录' } },
    { path: '/register', name: 'register', component: () => import('@/views/Register.vue'), meta: { title: '注册' } },
    {
      path: '/admin',
      component: () => import('@/layouts/AdminLayout.vue'),
      meta: { requiresAdmin: true },
      children: [
        { path: '', name: 'admin-overview', component: () => import('@/views/admin/AdminOverview.vue') },
        { path: 'works', name: 'admin-works', component: () => import('@/views/admin/AdminWorks.vue') },
        { path: 'review', name: 'admin-review', component: () => import('@/views/admin/AdminReview.vue') },
        { path: 'locations', name: 'admin-locations', component: () => import('@/views/admin/AdminLocations.vue') },
        { path: 'routes', name: 'admin-routes', component: () => import('@/views/admin/AdminRoutes.vue') },
        { path: 'users', name: 'admin-users', component: () => import('@/views/admin/AdminUsers.vue') }
      ]
    },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach((to) => {
  const token = localStorage.getItem('sw_token')
  const profile = JSON.parse(localStorage.getItem('sw_user') || 'null')
  if (to.meta.requiresAuth && !token) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin) {
    if (!token) {
      return { name: 'login', query: { redirect: to.fullPath } }
    }
    if (profile?.role !== 'ADMIN') {
      return { name: 'home' }
    }
  }
  return true
})

router.afterEach((to) => {
  const title = (to.meta.title as string) || ''
  document.title = title ? `${title} · ScriptWander 纸间行迹` : 'ScriptWander｜纸间行迹'
})

export default router
