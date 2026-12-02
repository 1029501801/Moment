import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from './stores/auth'
import HomeView from './views/HomeView.vue'
import LoginView from './views/LoginView.vue'
import RoamingView from './views/RoamingView.vue'
import TaskEditorView from './views/TaskEditorView.vue'
import TaskListView from './views/TaskListView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: LoginView, meta: { public: true } },
    { path: '/', name: 'home', component: HomeView },
    { path: '/tasks', name: 'tasks', component: TaskListView },
    { path: '/tasks/new', name: 'task-new', component: TaskEditorView },
    { path: '/tasks/:id/edit', name: 'task-edit', component: TaskEditorView },
    { path: '/roam', name: 'roam', component: RoamingView },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach(async to => {
  const auth = useAuthStore()
  if (!auth.initialized) {
    await auth.load()
  }
  if (to.meta.public) {
    return auth.isAuthenticated ? { name: 'home' } : true
  }
  if (!auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  return true
})
