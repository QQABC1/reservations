<template>
  <main class="min-h-screen bg-gray-50 text-neutral-900 dark:bg-[#121212] dark:text-neutral-100">
    <!-- 粘性头部 -->
    <header 
      class="sticky top-0 z-30 transition-colors duration-300"
      :class="stickySolid ? 'border-b border-gray-200 bg-white/90 backdrop-blur dark:border-neutral-800 dark:bg-neutral-900/90' : 'bg-transparent'"
    >
      <div class="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <a href="#" class="flex items-center gap-2">
          <!-- Logo SVG -->
          <svg class="h-5 w-5 text-[#165DFF]" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg">
            <path d="M12 2L2 7L12 12L22 7L12 2Z" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            <path d="M2 17L12 22L22 17" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
            <path d="M2 12L12 17L22 12" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
          </svg>
          <span class="font-semibold">Aurora Hotels</span>
        </a>
        <div class="flex w-full max-w-lg items-center gap-2 rounded-full border bg-white/70 px-3 py-1.5 shadow-sm backdrop-blur dark:border-neutral-800 dark:bg-neutral-900/70">
          <!-- Search Icon -->
          <svg class="h-4 w-4 text-neutral-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
          </svg>
          <input
            v-model="searchQuery"
            placeholder="搜索功能暂未对接API"
            class="h-8 w-full border-none bg-transparent text-sm focus:outline-none focus:ring-0"
            disabled
          />
        </div>
        <div class="hidden sm:block">
          <a href="/account" class="text-sm text-neutral-500 hover:text-neutral-900 dark:hover:text-neutral-100">
            个人中心
          </a>
        </div>
      </div>
    </header>

    <!-- 筛选与排序 -->
    <section class="mx-auto max-w-6xl px-4 pt-4">
      <!-- 城市筛选 -->
      <div class="flex flex-wrap items-center gap-2">
        <span class="text-sm font-medium text-neutral-600 dark:text-neutral-400">热门城市:</span>
        <button
          v-for="city in popularCities"
          :key="city"
          @click="selectCity(city)"
          class="rounded-full px-3 py-1 text-sm transition-colors"
          :class="selectedCity === city
            ? 'bg-[#165DFF] font-semibold text-white'
            : 'bg-gray-200 text-neutral-700 hover:bg-gray-300 dark:bg-neutral-800 dark:text-neutral-300 dark:hover:bg-neutral-700'"
        >
          {{ city }}
        </button>
        <button
          v-if="selectedCity"
          @click="selectCity('')"
          class="rounded-full px-3 py-1 text-sm text-red-500 hover:bg-red-100 dark:hover:bg-red-900/30"
        >
          清除
        </button>
      </div>
      
      <!-- 排序控件 -->
      <div class="mt-4 flex items-center justify-end gap-3 border-t pt-3 dark:border-neutral-800">
        <span class="text-sm text-neutral-500">排序:</span>
        <div class="flex items-center gap-1 rounded-md bg-gray-100 p-0.5 dark:bg-neutral-800">
           <button
             v-for="option in sortOptions"
             :key="option.value"
             @click="setSortBy(option.value)"
             class="rounded px-2 py-1 text-sm font-medium transition-colors"
             :class="sortBy === option.value ? 'bg-white text-[#165DFF] shadow-sm dark:bg-neutral-700' : 'text-neutral-600 hover:text-neutral-900 dark:text-neutral-400 dark:hover:text-neutral-100'"
           >
             {{ option.label }}
           </button>
        </div>
        <button @click="toggleSortOrder" class="flex items-center gap-1 rounded-md bg-gray-100 p-1.5 hover:bg-gray-200 dark:bg-neutral-800 dark:hover:bg-neutral-700">
          <svg v-if="sortOrder === 'desc'" class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 4h13M3 8h9m-9 4h6m4 0l4 4m0 0l4-4m-4 4v-8" /></svg>
          <svg v-else class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 4h13M3 8h9m-9 4h9m-9 4h13m0 0l-4-4m4 4l-4 4" /></svg>
        </button>
      </div>
    </section>

    <!-- 酒店列表 -->
    <section class="mx-auto max-w-6xl px-4 py-6">
      <div class="grid gap-5">
        <!-- Hotel Card -->
        <a v-for="h in hotels" :key="h.id" :href="`/hotels/${h.id}`"
          class="flex animate-fade-up flex-col gap-4 rounded-xl border bg-white p-3 shadow-sm transition-shadow hover:shadow-lg md:flex-row dark:border-neutral-800 dark:bg-[#1E1E1E]">
          <div class="relative aspect-[16/10] w-full shrink-0 overflow-hidden rounded-lg md:h-[160px] md:w-[260px]">
            <img :src="h.imageUrl" :alt="`酒店 ${h.name} 图片`" class="h-full w-full bg-gray-200 object-cover transition-transform duration-300 hover:scale-105 dark:bg-neutral-700" />
          </div>
          <div class="flex min-w-0 flex-1 flex-col">
            <div class="flex items-center gap-3">
              <h3 class="truncate text-lg font-semibold">{{ h.name }}</h3>
              <div class="flex shrink-0 items-center gap-1">
                <!-- Star Rating -->
                <template v-for="i in 5" :key="i">
                   <svg class="h-4 w-4" :class="i <= Math.round(h.rating) ? 'text-yellow-400' : 'text-neutral-300 dark:text-neutral-600'" fill="currentColor" viewBox="0 0 20 20">
                     <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                   </svg>
                </template>
                <span class="ml-1 text-sm text-neutral-500">{{ h.rating.toFixed(1) }}</span>
              </div>
            </div>
            <div class="mt-1 flex items-center gap-2 text-sm text-neutral-500">
              <!-- MapPin Icon -->
              <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" /><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
              </svg>
              <span class="truncate">{{ h.address }}</span>
            </div>
            <div class="mt-2 flex flex-wrap gap-2">
              <span v-for="(t, idx) in h.tags" :key="idx" class="rounded-full bg-[#165DFF1A] px-2 py-0.5 text-xs text-[#165DFF] dark:bg-[#165DFF26]">
                {{ t }}
              </span>
            </div>
            <div class="mt-auto flex items-end justify-between pt-2">
              <div class="flex items-baseline gap-2">
                <span class="text-2xl font-bold text-yellow-500">¥{{ h.priceCurrent }}</span>
                <span v-if="h.originalPrice" class="text-sm text-neutral-400 line-through">¥{{ h.originalPrice }}</span>
              </div>
              <span v-if="h.roomsLeft > 0" class="rounded-md bg-orange-100 px-2 py-1 text-xs font-medium text-orange-600 dark:bg-orange-400/15 dark:text-orange-300">
                仅剩{{ h.roomsLeft }}间
              </span>
              <span v-if="h.roomsLeft === 0" class="rounded-md bg-gray-200 px-2 py-1 text-xs font-medium text-gray-500 dark:bg-gray-400/15 dark:text-gray-400">
                已订完
              </span>
            </div>
          </div>
        </a>

        <!-- Skeleton Loaders -->
        <template v-if="loading">
          <div v-for="i in 3" :key="i" class="flex animate-pulse gap-4 rounded-xl border p-3 dark:border-neutral-800">
            <div class="h-[160px] w-[260px] shrink-0 rounded-lg bg-gray-200 dark:bg-neutral-800"></div>
            <div class="flex w-full flex-1 flex-col gap-3">
              <div class="h-5 w-1/3 rounded bg-gray-200 dark:bg-neutral-800"></div>
              <div class="h-4 w-2/3 rounded bg-gray-200 dark:bg-neutral-800"></div>
              <div class="flex gap-2">
                <div class="h-6 w-16 rounded-full bg-gray-200 dark:bg-neutral-800"></div>
                <div class="h-6 w-20 rounded-full bg-gray-200 dark:bg-neutral-800"></div>
              </div>
              <div class="mt-auto flex items-center justify-between">
                <div class="h-8 w-24 rounded bg-gray-200 dark:bg-neutral-800"></div>
                <div class="h-7 w-20 rounded bg-gray-200 dark:bg-neutral-800"></div>
              </div>
            </div>
          </div>
        </template>
        
        <!-- Loader Trigger -->
        <div ref="loaderRef" class="py-10 text-center text-neutral-400">
          <span v-if="!hasMore && !loading && hotels.length > 0">没有更多了</span>
          <span v-if="!hasMore && !loading && hotels.length === 0">暂无匹配酒店</span>
        </div>
      </div>
    </section>
  </main>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue';
import axios from 'axios';
import service from '@/utils/request';

// --- 类型定义 (与API响应一致) ---
type Hotel = {
  id: number;
  name: string;
  city: string;
  address: string;
  rating: number;
  priceCurrent: number;
  originalPrice: number | null;
  roomsLeft: number;
  imageUrl: string;
  tags: string[];
};

type Pagination = {
  currentPage: number;
  totalPages: number;
  totalItems: number;
  perPage: number;
};

/**
 * 从后端API获取酒店数据
 */
async function fetchHotels(params: {
  page: number;
  perPage: number;
  city?: string;
  sortBy?: string;
  sortOrder?: string;
}): Promise<{ items: Hotel[], pagination: Pagination }> {
  
  // 清理空值参数，避免发送空的查询字符串
  const requestParams: Record<string, any> = {
      page: params.page,
      perPage: params.perPage,
      sortOrder: params.sortOrder,
  };
  if (params.city) requestParams.city = params.city;
  if (params.sortBy) requestParams.sortBy = params.sortBy;

  console.log('正在请求 /api/hotels, 参数:', requestParams);

  try {
    const response = await service.get('/api/hotels', {
      params: requestParams,
    });
    
    // 根据接口返回的数据结构，正确地解析数据
    if (response.data && response.data.code === 200) {
      return {
        items: response.data.data.items,
        pagination: response.data.data.pagination,
      };
    } else {
      // 如果API返回的code不是200，则抛出错误
      throw new Error(response.data.message || '获取数据失败');
    }
  } catch (error) {
    console.error("请求酒店API时发生错误:", error);
    // 抛出错误，让调用者可以捕获
    throw error;
  }
}


// --- 组件状态 ---
const stickySolid = ref(false);
const hotels = ref<Hotel[]>([]);
const loaderRef = ref<HTMLElement | null>(null);

// -- 数据获取与分页状态 --
const page = ref(1);
const perPage = 10;
const totalPages = ref(1);
const loading = ref(false);
const hasMore = ref(true);

// -- 筛选与排序状态 --
const searchQuery = ref(""); // 搜索框当前仅作UI展示
const selectedCity = ref("");
const sortBy = ref(""); // 后端默认排序
const sortOrder = ref("desc");
const popularCities = ['北京', '上海', '三亚', '成都'];
const sortOptions = [
  { label: '综合排序', value: '' }, // value为空字符串，不传sortBy参数
  { label: '评分', value: 'rating' },
  { label: '价格', value: 'price' }, // API参数为 price, 需要确认
];

let observer: IntersectionObserver;

// --- 核心方法 ---
async function loadMore() {
  if (loading.value || !hasMore.value) return;

  loading.value = true;
  try {
    const data = await fetchHotels({
      page: page.value,
      perPage,
      city: selectedCity.value,
      sortBy: sortBy.value,
      sortOrder: sortOrder.value,
    });
    
    hotels.value.push(...data.items);
    totalPages.value = data.pagination.totalPages;
    
    // 判断是否还有更多数据
    if (page.value >= totalPages.value) {
      hasMore.value = false;
    } else {
      page.value += 1; // 准备加载下一页
    }

  } catch (error) {
    // 如果API请求失败, 停止加载更多
    hasMore.value = false;
  } finally {
    loading.value = false;
  }
}

// --- 筛选与排序的响应方法 ---
function selectCity(city: string) {
  selectedCity.value = city;
}

function setSortBy(field: string) {
  sortBy.value = field;
}

function toggleSortOrder() {
  sortOrder.value = sortOrder.value === 'desc' ? 'asc' : 'desc';
}

// --- 重置并加载数据 ---
function resetAndLoad() {
  hotels.value = [];
  page.value = 1;
  totalPages.value = 1;
  hasMore.value = true;
  loading.value = false; // 确保可以立即开始新的加载
  
  // 确保 DOM 更新后再调用 loadMore, 避免快速切换时 observer 误触发
  if (observer && loaderRef.value) {
      observer.unobserve(loaderRef.value);
      observer.observe(loaderRef.value);
  }
  loadMore();
}

// --- 生命周期钩子 ---
onMounted(() => {
  // 处理头部样式滚动监听
  const onScroll = () => {
    stickySolid.value = window.scrollY > 8;
  };
  window.addEventListener("scroll", onScroll, { passive: true });

  // 设置 IntersectionObserver 用于无限滚动
  observer = new IntersectionObserver(
    (entries) => {
      // 确保是可见状态才加载
      if (entries[0].isIntersecting) {
        loadMore();
      }
    },
    { rootMargin: "600px 0px" } // 提前600px开始加载
  );

  if (loaderRef.value) {
    observer.observe(loaderRef.value);
  }

  onUnmounted(() => {
    window.removeEventListener("scroll", onScroll);
    if (observer) {
      observer.disconnect();
    }
  });
});

// --- 侦听器 ---
// 当任何筛选或排序条件改变时，重置状态并重新加载
watch([selectedCity, sortBy, sortOrder], () => {
  resetAndLoad();
});

</script>

<style scoped>
@keyframes fade-up {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.animate-fade-up {
  animation: fade-up 0.5s ease-out forwards;
}
</style>