<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import service from '@/utils/request'; // Assuming this is your configured axios instance

// --- TypeScript Interfaces ---

interface Pagination {
  currentPage: number;
  pageSize: number;
  totalItems: number;
  totalPages: number;
}

type CouponStatus = 'UNUSED' | 'USED' | 'EXPIRED';

interface Coupon {
  userCouponId: number;
  title: string;
  discountAmount: number;
  usageThreshold: number;
  status: CouponStatus;
  grabTime: string;
  usedTime: string | null;
  expiryTime: string;
}

interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

// --- Component State ---
const router = useRouter();
const coupons = ref<Coupon[]>([]);
const loading = ref<boolean>(true);
const error = ref<string | null>(null);
const activeStatusTab = ref<CouponStatus>('UNUSED');

const statusTabs: { key: CouponStatus; label: string }[] = [
    { key: 'UNUSED', label: '未使用' },
    { key: 'USED', label: '已使用' },
    { key: 'EXPIRED', label: '已过期' },
];

// --- API Call ---
const fetchCoupons = async (status: CouponStatus) => {
  loading.value = true;
  error.value = null;
  coupons.value = [];
  try {
    const response = await service.get<ApiResponse<{ pagination: Pagination; coupons: Coupon[] }>>('/api/auth/coupons', {
        params: { status }
    });
    if (response.data.code === 200) {
      coupons.value = response.data.data.coupons;
    } else {
      throw new Error(response.data.message || '加载优惠券失败');
    }
  } catch (err: any) {
    error.value = err.response?.data?.message || '无法加载您的优惠券，请稍后重试。';
    console.error(err);
  } finally {
    loading.value = false;
  }
};

// --- Event Handlers ---
const handleTabClick = (status: CouponStatus) => {
    activeStatusTab.value = status;
    fetchCoupons(status);
};

// --- Lifecycle ---
onMounted(() => {
  fetchCoupons(activeStatusTab.value);
});

// --- Helper Functions for Template ---

const formatDate = (dateString: string | null): string => {
    if (!dateString) return '';
    const date = new Date(dateString);
    return date.toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric' });
};

const getStatusInfo = computed(() => (status: CouponStatus) => {
  switch (status) {
    case 'UNUSED':
      return { text: '未使用', class: 'bg-green-100 text-green-700 dark:bg-green-900/50 dark:text-green-300' };
    case 'USED':
      return { text: '已使用', class: 'bg-gray-200 text-gray-600 dark:bg-gray-700 dark:text-gray-400' };
    case 'EXPIRED':
      return { text: '已过期', class: 'bg-orange-100 text-orange-700 dark:bg-orange-900/50 dark:text-orange-400' };
  }
});
</script>

<template>
  <div class="min-h-screen bg-gray-50 text-gray-800 dark:bg-[#121212] dark:text-gray-200">
    <main class="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
      
      <!-- Header -->
      <div class="text-center">
        <h1 class="text-4xl font-extrabold tracking-tight text-gray-900 dark:text-white sm:text-5xl">
          我的优惠券
        </h1>
        <p class="mt-4 max-w-2xl mx-auto text-lg text-gray-500 dark:text-gray-400">
          管理您已获得的优惠券，规划您的下一次精彩旅程。
        </p>
      </div>

      <!-- Status Filter Tabs -->
      <div class="mt-10 border-b border-gray-200 dark:border-gray-700">
        <nav class="-mb-px flex space-x-6" aria-label="Tabs">
          <button
            v-for="tab in statusTabs"
            :key="tab.key"
            @click="handleTabClick(tab.key)"
            :class="[
              activeStatusTab === tab.key
                ? 'border-indigo-500 text-indigo-600 dark:border-indigo-400 dark:text-indigo-400'
                : 'border-transparent text-gray-500 hover:text-gray-700 hover:border-gray-300 dark:text-gray-400 dark:hover:text-gray-300 dark:hover:border-gray-600',
              'whitespace-nowrap py-3 px-1 border-b-2 font-medium text-sm transition-colors'
            ]"
          >
            {{ tab.label }}
          </button>
        </nav>
      </div>

      <!-- Content Area -->
      <div class="mt-8">
        <!-- Loading State Skeleton -->
        <div v-if="loading" class="space-y-6">
          <div v-for="i in 2" :key="i" class="animate-pulse flex h-40 w-full rounded-xl bg-white dark:bg-gray-800 shadow-md">
            <div class="w-1/3 bg-gray-200 dark:bg-gray-700 rounded-l-xl"></div>
            <div class="w-2/3 p-5 space-y-3">
              <div class="h-5 w-3/4 rounded bg-gray-200 dark:bg-gray-700"></div>
              <div class="h-4 w-1/2 rounded bg-gray-200 dark:bg-gray-700"></div>
              <div class="h-8 w-full rounded bg-gray-200 dark:bg-gray-700"></div>
            </div>
          </div>
        </div>

        <!-- Error State -->
        <div v-else-if="error" class="text-center py-10 px-4 rounded-lg bg-red-50 dark:bg-red-900/20">
          <p class="font-semibold text-red-600 dark:text-red-400">哦豁, 出错了!</p>
          <p class="mt-2 text-red-500 dark:text-red-300">{{ error }}</p>
        </div>
        
        <!-- Empty State -->
        <div v-else-if="coupons.length === 0" class="text-center py-10 px-4 rounded-lg bg-gray-100 dark:bg-gray-800">
            <p class="font-semibold text-gray-700 dark:text-gray-300">空空如也</p>
            <p class="mt-2 text-gray-500 dark:text-gray-400">您还没有该类型的优惠券。</p>
        </div>

        <!-- Coupon Card List -->
        <div v-else class="space-y-6">
          <div 
            v-for="coupon in coupons" 
            :key="coupon.userCouponId" 
            class="animate-fade-in-up flex overflow-hidden rounded-xl border border-gray-200 bg-white shadow-md transition-shadow hover:shadow-lg dark:border-gray-700 dark:bg-gray-800"
          >
            <!-- Left Side: Amount -->
            <div class="relative flex w-1/3 flex-col items-center justify-center bg-gradient-to-br from-blue-500 to-indigo-600 p-4 text-white">
              <div class="absolute top-0 -right-4 h-8 w-8 rounded-full bg-gray-50 dark:bg-[#121212]"></div>
              <div class="absolute bottom-0 -right-4 h-8 w-8 rounded-full bg-gray-50 dark:bg-[#121212]"></div>
              <div class="text-center">
                <span class="text-4xl font-bold tracking-tighter sm:text-5xl">
                  ¥{{ coupon.discountAmount.toFixed(0) }}
                </span>
                <p class="mt-1 text-sm font-medium opacity-80">
                  满{{ coupon.usageThreshold.toFixed(0) }}元可用
                </p>
              </div>
            </div>

            <!-- Right Side: Details -->
            <div class="flex w-2/3 flex-col p-5">
              <div class="flex items-start justify-between">
                <h3 class="text-lg font-bold text-gray-800 dark:text-white sm:text-xl">
                  {{ coupon.title }}
                </h3>
                <span :class="getStatusInfo(coupon.status).class" class="shrink-0 rounded-full px-2 py-0.5 text-xs font-semibold">
                  {{ getStatusInfo(coupon.status).text }}
                </span>
              </div>
              
              <!-- Validity or Used Date -->
              <div class="mt-2 text-sm text-gray-500 dark:text-gray-400">
                <p v-if="coupon.status === 'USED'">
                  使用于: <span class="font-medium text-gray-700 dark:text-gray-300">{{ formatDate(coupon.usedTime) }}</span>
                </p>
                <p v-else-if="coupon.status === 'EXPIRED'">
                  已于 <span class="font-medium text-gray-700 dark:text-gray-300">{{ formatDate(coupon.expiryTime) }}</span> 过期
                </p>
                <p v-else>
                  有效期至: <span class="font-medium text-gray-700 dark:text-gray-300">{{ formatDate(coupon.expiryTime) }}</span>
                </p>
              </div>

            <div class="mt-auto pt-4">
                <!-- Action Button -->
                <button 
                  :disabled="coupon.status !== 'UNUSED'"
                  @click="router.push('/hotels')"  
                  class="w-full rounded-lg py-2.5 text-sm font-semibold text-white shadow-lg transition-all duration-300 ease-in-out focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 dark:ring-offset-gray-800 disabled:cursor-not-allowed"
                  :class="[
                    coupon.status === 'UNUSED' 
                      ? 'bg-gradient-to-r from-blue-600 to-indigo-700 hover:shadow-indigo-500/50 hover:scale-[1.02]' 
                      : 'bg-gray-400 dark:bg-gray-600 opacity-70'
                  ]"
                >
                  {{ coupon.status === 'UNUSED' ? '去使用' : (coupon.status === 'USED' ? '已使用' : '已过期') }}
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<style scoped>
@keyframes fade-in-up {
  from {
    opacity: 0;
    transform: translateY(1rem);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.animate-fade-in-up {
  animation: fade-in-up 0.6s ease-out forwards;
}
</style>