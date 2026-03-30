import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('../views/HomeView.vue') },
    { path: '/templates', name: 'templates', component: () => import('../views/TemplateList.vue') },
    { path: '/templates/create', name: 'template-create', component: () => import('../views/TemplateEditor.vue') },
    { path: '/editor/:id', name: 'editor', component: () => import('../views/TemplateEditor.vue') },
    { path: '/execution', name: 'execution-launcher', component: () => import('../views/ExecutionLauncher.vue') },
    { path: '/execution/:id', name: 'execution-result', component: () => import('../views/ExecutionResult.vue') },
    { path: '/history', name: 'execution-history', component: () => import('../views/ExecutionHistory.vue') }
  ]
})

export default router
