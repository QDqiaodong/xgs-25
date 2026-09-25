import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/device'
  },
  {
    path: '/device',
    name: 'Device',
    component: () => import('../views/DeviceList.vue')
  },
  {
    path: '/window-group',
    name: 'WindowGroup',
    component: () => import('../views/WindowGroupList.vue')
  },
  {
    path: '/business-tag',
    name: 'BusinessTag',
    component: () => import('../views/BusinessTagList.vue')
  },
  {
    path: '/change-log',
    name: 'ChangeLog',
    component: () => import('../views/ChangeLogList.vue')
  },
  {
    path: '/emergency-event',
    name: 'EmergencyEvent',
    component: () => import('../views/EmergencyEventList.vue')
  },
  {
    path: '/emergency-event/:id',
    name: 'EmergencyEventDetail',
    component: () => import('../views/EmergencyEventDetail.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router