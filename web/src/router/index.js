// src/router/index.js
import Account from '@/views/Account.vue';
import AuthPage from '@/views/AuthPage.vue';
import CheckOut from '@/views/CheckOut.vue';
import Hotel from '@/views/Hotel.vue';
import HotelDetail from '@/views/HotelDetail.vue';
import Order from '@/views/Order.vue';
import { Check } from 'lucide-vue-next';
import { createRouter, createWebHistory } from 'vue-router';
// 导入你的页面组件（示例，根据实际文件调整）



// 定义路由规则
const routes = [
  {
    path: '/',
    component: () => import('@/views/AuthPage.vue')
  },
  {
    path: '/hotels',
    component: () => import('@/views/Hotel.vue')
  },
  {
    path: '/hotels/:id',
    component: () => import('@/views/HotelDetail.vue')
  },
  {
    path: '/order/create',
    component: () => import('@/views/Order.vue')
  },
  {
    path: '/checkout',
    component: () => import('@/views/CheckOut.vue')
  },
  {
    path: '/account',
    component: () => import('@/views/Account.vue')
  },

  // 可添加更多路由规则...
];


// 创建 router 实例
const router = createRouter({
  history: createWebHistory(), //
  routes // 传入路由规则
});

export default router;