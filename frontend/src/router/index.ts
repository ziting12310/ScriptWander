/**
 * 路由表：覆盖 ui-ux-design.md 4.1 全部页面（P-01 ~ P-12、A-01 ~ A-07）
 * 阶段 0 先接通路由与守卫，未实现页面使用占位组件
 */
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import Home from '@/views/Home.vue'
import Login from '@/views/Login.vue'
import Register from '@/views/Register.vue'
import NotFound from '@/views/NotFound.vue'
import Forbidden from '@/views/Forbidden.vue'
import { useAuthStore } from '@/stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    /** 浏览器标题 */
    title?: string
    /** 计划交付阶段，占位页展示 */
    phase?: string
    /** 需登录（书友） */
    requiresAuth?: boolean
    /** 需管理员 */
    requiresAdmin?: boolean
  }
}

const AdminOverview = () => import('@/views/admin/AdminOverview.vue')
const AdminWorks = () => import('@/views/admin/AdminWorks.vue')
const AdminReviews = () => import('@/views/admin/AdminReviews.vue')
const AdminReviewDetail = () => import('@/views/admin/AdminReviewDetail.vue')
const AdminLocations = () => import('@/views/admin/AdminLocations.vue')
const AdminUsers = () => import('@/views/admin/AdminUsers.vue')
const AdminCheckins = () => import('@/views/admin/AdminCheckins.vue')
const AdminRoutes = () => import('@/views/admin/AdminRoutes.vue')
const AdminRoutePending = () => import('@/views/admin/AdminRoutePending.vue')
const AdminLayout = () => import('@/layouts/AdminLayout.vue')
const AdminLogin = () => import('@/views/admin/AdminLogin.vue')
const LocationDetail = () => import('@/views/LocationDetail.vue')
const Checkin = () => import('@/views/Checkin.vue')
const Submit = () => import('@/views/Submit.vue')
const ProfileRedirect = () => import('@/views/ProfileRedirect.vue')
const Settings = () => import('@/views/Settings.vue')
const WorkLibrary = () => import('@/views/WorkLibrary.vue')
const WorkDetail = () => import('@/views/WorkDetail.vue')
const RouteLibrary = () => import('@/views/RouteLibrary.vue')
const RouteDetail = () => import('@/views/RouteDetail.vue')
const RouteEditor = () => import('@/views/RouteEditor.vue')
const UserProfile = () => import('@/views/UserProfile.vue')

const routes: RouteRecordRaw[] = [
  // ── 用户端 ──────────────────────────────────────────────
  { path: '/', name: 'home', component: Home, meta: { title: '文学地图' } },
  {
    path: '/locations/:id',
    name: 'location-detail',
    component: LocationDetail,
    meta: { title: '点位详情' },
  },
  {
    path: '/locations/:id/checkin',
    name: 'checkin',
    component: Checkin,
    meta: { title: '打卡', requiresAuth: true },
  },
  { path: '/works', name: 'works', component: WorkLibrary, meta: { title: '作品库' } },
  {
    path: '/works/:id',
    name: 'work-detail',
    component: WorkDetail,
    meta: { title: '作品详情' },
  },
  {
    path: '/submit',
    name: 'submit',
    component: Submit,
    meta: { title: '投稿点位', requiresAuth: true },
  },
  { path: '/routes', name: 'routes', component: RouteLibrary, meta: { title: '路线' } },
  {
    path: '/users/:id',
    name: 'user-profile',
    component: UserProfile,
    meta: { title: '书友主页' },
  },
  {
    path: '/routes/new',
    name: 'route-new',
    component: RouteEditor,
    meta: { title: '新建路线', requiresAuth: true },
  },
  {
    path: '/routes/:id',
    name: 'route-detail',
    component: RouteDetail,
    meta: { title: '路线详情' },
  },
  {
    path: '/routes/:id/edit',
    name: 'route-edit',
    component: RouteEditor,
    meta: { title: '编辑路线', requiresAuth: true },
  },
  {
    path: '/profile',
    name: 'profile',
    component: ProfileRedirect,
    meta: { title: '我的主页', requiresAuth: true },
  },
  {
    path: '/settings',
    name: 'settings',
    component: Settings,
    meta: { title: '账号设置', requiresAuth: true },
  },

  // ── 认证 ────────────────────────────────────────────────
  { path: '/login', name: 'login', component: Login, meta: { title: '登录' } },
  { path: '/register', name: 'register', component: Register, meta: { title: '注册' } },
  { path: '/403', name: 'forbidden', component: Forbidden, meta: { title: '权限不足' } },
  // 后台独立登录页：与书友前台登录页完全分离
  {
    path: '/admin/login',
    name: 'admin-login',
    component: AdminLogin,
    meta: { title: '管理员登录' },
  },

  // ── 管理后台 ────────────────────────────────────────────
  {
    path: '/admin',
    component: AdminLayout,
    meta: { requiresAdmin: true },
    children: [
      {
        path: '',
        name: 'admin-overview',
        component: AdminOverview,
        meta: { title: '数据概览' },
      },
      {
        path: 'works',
        name: 'admin-works',
        component: AdminWorks,
        meta: { title: '作品管理' },
      },
      {
        path: 'reviews',
        name: 'admin-reviews',
        component: AdminReviews,
        meta: { title: '投稿审核' },
      },
      {
        path: 'reviews/:id',
        name: 'admin-review-detail',
        component: AdminReviewDetail,
        meta: { title: '审核详情' },
      },
      {
        path: 'locations',
        name: 'admin-locations',
        component: AdminLocations,
        meta: { title: '点位管理' },
      },
      {
        path: 'users',
        name: 'admin-users',
        component: AdminUsers,
        meta: { title: '用户管理' },
      },
      {
        path: 'checkins',
        name: 'admin-checkins',
        component: AdminCheckins,
        meta: { title: '打卡管理' },
      },
      {
        path: 'routes',
        name: 'admin-routes',
        component: AdminRoutes,
        meta: { title: '路线管理' },
      },
      {
        path: 'routes/pending',
        name: 'admin-routes-pending',
        component: AdminRoutePending,
        meta: { title: '自建路线审核' },
      },
    ],
  },

  // ── 兜底 ────────────────────────────────────────────────
  { path: '/:pathMatch(.*)*', name: 'not-found', component: NotFound, meta: { title: '页面不存在' } },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  // 已登录管理员访问后台登录页时直接进后台
  if (to.name === 'admin-login' && auth.isLoggedIn && auth.isAdmin) {
    return { path: '/admin' }
  }

  // 后台：未登录去后台专属登录页并记住回跳；已登录但非管理员去 403
  if (to.meta.requiresAdmin) {
    if (!auth.isLoggedIn) {
      return { path: '/admin/login', query: { redirect: to.fullPath } }
    }
    if (!auth.isAdmin) {
      return { path: '/403', query: { from: to.fullPath } }
    }
  }

  // 书友操作：未登录去登录页并记住回跳地址
  if (to.meta.requiresAuth && !auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  document.title = to.meta.title ? `${to.meta.title} · 纸间行迹` : '纸间行迹 ScriptWander'
  return true
})

export default router
