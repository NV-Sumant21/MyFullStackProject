import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { hasProfile } from '../session/session'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: '/opportunities',
  },
  {
    path: '/opportunities',
    name: 'opportunities',
    component: () => import('../views/OpportunitiesView.vue'),
    meta: { title: 'Opportunities' },
  },
  {
    path: '/opportunities/:code',
    name: 'opportunity-detail',
    component: () => import('../views/OpportunityDetailView.vue'),
    meta: { title: 'Opportunity details' },
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('../views/ProfileView.vue'),
    meta: { title: 'Investor profile' },
  },
  {
    path: '/chat',
    name: 'chat',
    component: () => import('../views/ChatView.vue'),
    meta: { title: 'AI assistant', requiresProfile: true },
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/opportunities',
  },
]

export const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

// The chat API requires a profileId, so send users to create a profile first.
router.beforeEach((to) => {
  if (to.meta.requiresProfile === true && !hasProfile()) {
    return { name: 'profile' }
  }
  return true
})
