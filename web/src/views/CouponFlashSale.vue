<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue';
import { useRouter } from 'vue-router';
import service from '@/utils/request'; // Assuming this is your configured axios instance

// --- TypeScript Interfaces based on your API Documentation ---

interface Pagination {
  currentPage: number;
  pageSize: number;
  totalItems: number;
  totalPages: number;
}

interface Activity {
  activityId: number;
  title: string;
  discountAmount: number;
  usageThreshold: number;
  totalQuantity: number;
  stockLeft: number;
  startTime: string; // ISO 8601 string format
  endTime: string;   // ISO 8601 string format
  status: 'UPCOMING' | 'IN_PROGRESS' | 'ENDED';
}

interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
}

// --- Component State ---
const router = useRouter();
const activities = ref<Activity[]>([]);
const loading = ref<boolean>(true);
const error = ref<string | null>(null);
const currentTime = ref(new Date());
const isGrabbing = ref<number | null>(null); // To track which button is in a loading state
let timerInterval: ReturnType<typeof setInterval> | null = null;

// --- API Calls ---

// 1. Fetch the list of activities
const fetchActivities = async () => {
  loading.value = true;
  error.value = null;
  try {
    const response = await service.get<ApiResponse<{ pagination: Pagination; activities: Activity[] }>>('/api/seckill/activities');
    // Assuming backend returns success with code 200, as per your doc. Adjust if it's 0.
    if (response.data.code === 200) {
      activities.value = response.data.data.activities;
    } else {
      throw new Error(response.data.message || 'Failed to load activities');
    }
  } catch (err: any) {
    error.value = err.response?.data?.message || '无法加载优惠券活动，请稍后重试。';
    console.error(err);
  } finally {
    loading.value = false;
  }
};

// 2. Handle the grab coupon action
const handleGrabCoupon = async (activityId: number) => {
  isGrabbing.value = activityId;
  try {
    const response = await service.post<ApiResponse<null>>(`/api/seckill/grab/${activityId}`);
    // Assuming backend returns success with code 0, as per your doc.
    if (response.data.code === 0) {
      alert(response.data.message); // In a real app, you'd use a toaster component
      // Optionally, refresh the list to show updated stock
      fetchActivities();
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    // Display specific error messages from the backend
    alert(err.response?.data?.message || '抢购失败，请稍后再试。');
    console.error(err);
  } finally {
    isGrabbing.value = null;
  }
};

// --- Lifecycle Hooks ---
onMounted(() => {
  fetchActivities();
  timerInterval = setInterval(() => {
    currentTime.value = new Date();
  }, 1000);
});

onUnmounted(() => {
  if (timerInterval) clearInterval(timerInterval);
});

// --- Helper Functions for Template ---

const formatCountdown = (activity: Activity): string => {
  const targetTime = new Date(activity.status === 'UPCOMING' ? activity.startTime : activity.endTime);
  const diff = targetTime.getTime() - currentTime.value.getTime();

  if (diff <= 0) {
    return activity.status === 'UPCOMING' ? "抢购开始..." : "活动已结束";
  }
  const hours = Math.floor(diff / (1000 * 60 * 60));
  const minutes = Math.floor((diff / 1000 / 60) % 60);
  const seconds = Math.floor((diff / 1000) % 60);

  return `${hours.toString().padStart(2, '0')}h ${minutes.toString().padStart(2, '0')}m ${seconds.toString().padStart(2, '0')}s`;
};

const getStatusInfo = computed(() => (activity: Activity) => {
  if (activity.stockLeft === 0) {
    return { text: '已抢光', class: 'bg-gray-200 text-gray-600 dark:bg-gray-700 dark:text-gray-400' };
  }
  switch (activity.status) {
    case 'IN_PROGRESS':
      return { text: '进行中', class: 'bg-green-100 text-green-700 dark:bg-green-900/50 dark:text-green-300' };
    case 'UPCOMING':
      return { text: '即将开始', class: 'bg-blue-100 text-blue-700 dark:bg-blue-900/50 dark:text-blue-300' };
    default:
      return { text: '已结束', class: 'bg-gray-200 text-gray-600 dark:bg-gray-700 dark:text-gray-400' };
  }
});

const getButtonState = computed(() => (activity: Activity) => {
  if (isGrabbing.value === activity.activityId) {
    return { text: '抢购中...', disabled: true };
  }
  if (activity.stockLeft === 0) {
    return { text: '已抢光', disabled: true };
  }
  if (activity.status === 'UPCOMING') {
    return { text: '即将开始', disabled: true };
  }
  if (activity.status === 'IN_PROGRESS') {
    return { text: '立即抢购', disabled: false };
  }
  return { text: '已结束', disabled: true };
});
</script>

<template>
  <!-- The template remains the same, but the button action is now wired up -->
  <div class="min-h-screen bg-gray-50 text-gray-800 dark:bg-[#121212] dark:text-gray-200">
    <main class="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
      
      <!-- Header -->
      <div class="text-center">
        <h1 class="text-4xl font-extrabold tracking-tight text-gray-900 dark:text-white sm:text-5xl">
          优惠券闪购
        </h1>
        <p class="mt-4 max-w-2xl mx-auto text-lg text-gray-500 dark:text-gray-400">
          限时限量，超值酒店优惠券等你来抢！
        </p>
         <div class="mt-8">
          <button 
            @click="router.push('/mycoupon')"
            class="inline-flex items-center gap-2 rounded-full border border-gray-300 bg-white px-6 py-2 text-sm font-medium text-gray-700 shadow-sm transition-colors hover:bg-gray-100 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 dark:border-gray-600 dark:bg-gray-800 dark:text-gray-200 dark:hover:bg-gray-700 dark:focus:ring-offset-gray-900"
          >
            <svg xmlns="http://www.w3.org/2000/svg" class="h-5 w-5 text-indigo-500" viewBox="0 0 20 20" fill="currentColor">
              <path fill-rule="evenodd" d="M5 5a3 3 0 015.25-2.121.5.5 0 01.5 0A3 3 0 0115 5v1.5a.5.5 0 01-.5.5h-10a.5.5 0 01-.5-.5V5zm1-2a1 1 0 011-1h6a1 1 0 011 1v1H6V3zm9.5 4.5a.5.5 0 01.5.5v10a.5.5 0 01-1 0V8a.5.5 0 01.5-.5z" clip-rule="evenodd" />
              <path d="M3 8a1 1 0 00-1 1v10a1 1 0 001 1h12a1 1 0 001-1V9a1 1 0 00-1-1H3zm12 1a1 1 0 00-1-1H4a1 1 0 00-1 1v8a1 1 0 001 1h10a1 1 0 001-1V9z" />
            </svg>
            <span>查看我的优惠券</span>
          </button>
        </div>
      </div>

      <!-- Content Area -->
      <div class="mt-12">
        <!-- Loading State -->
        <div v-if="loading" class="space-y-6">
          <div v-for="i in 2" :key="i" class="animate-pulse flex h-48 w-full rounded-xl bg-white dark:bg-gray-800 shadow-md">
            <div class="w-1/3 bg-gray-200 dark:bg-gray-700 rounded-l-xl"></div>
            <div class="w-2/3 p-5 space-y-4">
              <div class="h-6 w-3/4 rounded bg-gray-200 dark:bg-gray-700"></div>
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
        <div v-else-if="activities.length === 0" class="text-center py-10 px-4 rounded-lg bg-gray-100 dark:bg-gray-800">
            <p class="font-semibold text-gray-700 dark:text-gray-300">当前没有活动</p>
            <p class="mt-2 text-gray-500 dark:text-gray-400">请稍后再来看看吧！</p>
        </div>

        <!-- Coupon List -->
        <div v-else class="space-y-6">
          <div 
            v-for="activity in activities" 
            :key="activity.activityId" 
            class="animate-fade-in-up flex overflow-hidden rounded-xl border border-gray-200 bg-white shadow-md transition-shadow hover:shadow-lg dark:border-gray-700 dark:bg-gray-800"
          >
            <!-- Left Side: Coupon Value -->
            <div class="relative flex w-1/3 flex-col items-center justify-center bg-gradient-to-br from-blue-500 to-indigo-600 p-4 text-white">
              <div class="absolute top-0 -right-4 h-8 w-8 rounded-full bg-gray-50 dark:bg-[#121212]"></div>
              <div class="absolute bottom-0 -right-4 h-8 w-8 rounded-full bg-gray-50 dark:bg-[#121212]"></div>
              
              <div class="text-center">
                <span class="text-4xl font-bold tracking-tighter sm:text-5xl">
                  ¥{{ activity.discountAmount.toFixed(0) }}
                </span>
                <p class="mt-1 text-sm font-medium opacity-80">
                  满{{ activity.usageThreshold.toFixed(0) }}元可用
                </p>
              </div>
            </div>

            <!-- Right Side: Details -->
            <div class="flex w-2/3 flex-col p-5">
              <div class="flex items-start justify-between">
                <h3 class="text-lg font-bold text-gray-800 dark:text-white sm:text-xl">
                  {{ activity.title }}
                </h3>
                <span :class="getStatusInfo(activity).class" class="shrink-0 rounded-full px-2 py-0.5 text-xs font-semibold">
                  {{ getStatusInfo(activity).text }}
                </span>
              </div>
              
              <!-- Countdown Timer -->
              <div class="mt-2 text-sm text-gray-500 dark:text-gray-400">
                <span v-if="activity.status === 'UPCOMING'">开抢倒计时: </span>
                <span v-else>结束倒计时: </span>
                <span class="font-mono font-semibold text-indigo-500 dark:text-indigo-400">
                  {{ formatCountdown(activity) }}
                </span>
              </div>

              <div class="mt-auto pt-4">
                <!-- Progress Bar -->
                <div class="mb-2">
                  <div class="flex justify-between text-xs text-gray-500 dark:text-gray-400">
                    <span>进度</span>
                    <span>剩余 {{ activity.stockLeft }} / {{ activity.totalQuantity }}</span>
                  </div>
                  <div class="mt-1 h-2 w-full rounded-full bg-gray-200 dark:bg-gray-700">
                    <div 
                      class="h-2 rounded-full bg-gradient-to-r from-blue-500 to-indigo-500" 
                      :style="{ width: `${(1 - activity.stockLeft / activity.totalQuantity) * 100}%` }"
                    ></div>
                  </div>
                </div>

                <!-- Action Button -->
                <button 
                  :disabled="getButtonState(activity).disabled" 
                  @click="handleGrabCoupon(activity.activityId)"
                  class="w-full rounded-lg py-2.5 text-sm font-semibold text-white shadow-lg transition-all duration-300 ease-in-out focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-indigo-500 dark:ring-offset-gray-800 disabled:cursor-not-allowed"
                  :class="[getButtonState(activity).disabled ? 'bg-gray-400 dark:bg-gray-600' : 'bg-gradient-to-r from-blue-600 to-indigo-700 hover:shadow-indigo-500/50 hover:scale-[1.02]']"
                >
                  {{ getButtonState(activity).text }}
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