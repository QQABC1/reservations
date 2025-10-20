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
            <Mountain class="h-6 w-6 text-amber-400" />
            <span class="text-lg font-bold tracking-wide">Aurora Hotels</span>
        </a>
        <!-- **修改点: 启用搜索框并添加回车事件** -->
        <div class="flex w-full max-w-lg items-center gap-2 rounded-full border bg-white/70 px-3 py-1.5 shadow-sm backdrop-blur dark:border-neutral-800 dark:bg-neutral-900/70">
          <svg class="h-4 w-4 text-neutral-400" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
          </svg>
          <input
            v-model="searchQuery"
            @keydown.enter="resetAndLoad"
            placeholder="搜索酒店名称、城市或地址..."
            class="h-8 w-full border-none bg-transparent text-sm focus:outline-none focus:ring-0"
          />
        </div>
        <div class="hidden sm:block">
          <a href="/account" class="text-sm text-neutral-500 hover:text-neutral-900 dark:hover:text-neutral-100">
            个人中心
          </a>
        </div>

                  <!-- 新增的秒杀活动入口按钮 -->
          <button 
            @click="router.push('/couponflash')"
            class="group inline-flex items-center justify-center gap-2 rounded-full bg-gradient-to-r from-amber-400 to-orange-500 px-4 py-1.5 text-sm font-semibold text-white shadow-sm transition-all duration-300 ease-in-out hover:shadow-lg hover:shadow-orange-500/30 focus:outline-none focus:ring-2 focus:ring-orange-500 focus:ring-offset-2 dark:focus:ring-offset-neutral-900"
          >
            <svg class="h-4 w-4 transition-transform group-hover:scale-110" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" stroke-width="2" stroke="currentColor">
              <path stroke-linecap="round" stroke-linejoin="round" d="M3.75 13.5l10.5-11.25L12 10.5h8.25L9.75 21.75 12 13.5H3.75z" />
            </svg>
            <span>限时秒杀</span>
          </button>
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

      <!-- 新增：按日期筛选 -->
      <div class="mt-4 flex flex-wrap items-end gap-3 border-t pt-3 dark:border-neutral-800">
        <div class="flex-grow">
          <label for="dateFrom" class="text-sm font-medium text-neutral-600 dark:text-neutral-400">入住日期</label>
          <input 
            v-model="dateFrom" 
            id="dateFrom" 
            type="date" 
            class="mt-1 w-full rounded-md border-gray-300 bg-white text-sm shadow-sm focus:border-blue-500 focus:ring-blue-500 dark:border-neutral-700 dark:bg-neutral-800 dark:text-neutral-300"
          >
        </div>
        <div class="flex-grow">
          <label for="dateTo" class="text-sm font-medium text-neutral-600 dark:text-neutral-400">离店日期</label>
          <input 
            v-model="dateTo" 
            id="dateTo" 
            type="date" 
            class="mt-1 w-full rounded-md border-gray-300 bg-white text-sm shadow-sm focus:border-blue-500 focus:ring-blue-500 dark:border-neutral-700 dark:bg-neutral-800 dark:text-neutral-300"
          >
        </div>
        <div class="flex shrink-0 gap-2">
            <button 
                @click="handleDateSearch" 
                class="rounded-md bg-gradient-to-r from-[#0E2EBF] to-[#5B2DAC] px-4 py-2 text-sm font-semibold text-white shadow transition-all hover:shadow-lg hover:brightness-110"
            >
                查找空房
            </button>
            <button 
                v-if="dateFrom || dateTo" 
                @click="clearDatesAndSearch" 
                class="rounded-md border border-gray-300 bg-white px-4 py-2 text-sm text-gray-700 shadow-sm hover:bg-gray-100 dark:border-neutral-700 dark:bg-neutral-800 dark:text-neutral-300 dark:hover:bg-neutral-700"
            >
                清除
            </button>
        </div>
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

    <!-- 酒店列表 (模板其余部分无需修改) -->
    <section class="mx-auto max-w-6xl px-4 py-6">
      <div class="grid gap-5">
        <a v-for="h in hotels" :key="h.id" :href="`/hotels/${h.id}`" class="flex animate-fade-up flex-col gap-4 rounded-xl border bg-white p-3 shadow-sm transition-shadow hover:shadow-lg md:flex-row dark:border-neutral-800 dark:bg-[#1E1E1E]">
          <div class="relative aspect-[16/10] w-full shrink-0 overflow-hidden rounded-lg md:h-[160px] md:w-[260px]">
            <img :src="h.imageUrl" :alt="`酒店 ${h.name} 图片`" class="h-full w-full bg-gray-200 object-cover transition-transform duration-300 hover:scale-105 dark:bg-neutral-700" />
          </div>
          <div class="flex min-w-0 flex-1 flex-col">
            <div class="flex items-center gap-3">
              <h3 class="truncate text-lg font-semibold">{{ h.name }}</h3>
              <div class="flex shrink-0 items-center gap-1">
                <template v-for="i in 5" :key="i">
                   <svg class="h-4 w-4" :class="i <= Math.round(h.rating) ? 'text-yellow-400' : 'text-neutral-300 dark:text-neutral-600'" fill="currentColor" viewBox="0 0 20 20">
                     <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                   </svg>
                </template>
                <span class="ml-1 text-sm text-neutral-500">{{ h.rating.toFixed(1) }}</span>
              </div>
            </div>
            <div class="mt-1 flex items-center gap-2 text-sm text-neutral-500">
              <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" /><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" /></svg>
              <span class="truncate">{{ h.address }}</span>
            </div>
            <div class="mt-2 flex flex-wrap gap-2">
              <span v-for="(t, idx) in h.tags" :key="idx" class="rounded-full bg-[#165DFF1A] px-2 py-0.5 text-xs text-[#165DFF] dark:bg-[#165DFF26]">{{ t }}</span>
            </div>
            <div class="mt-auto flex items-end justify-between pt-2">
              <div class="flex items-baseline gap-2">
                <span class="text-2xl font-bold text-yellow-500">¥{{ h.priceCurrent }}</span>
                <span v-if="h.originalPrice" class="text-sm text-neutral-400 line-through">¥{{ h.originalPrice }}</span>
              </div>
              <span v-if="h.roomsLeft > 0" class="rounded-md bg-orange-100 px-2 py-1 text-xs font-medium text-orange-600 dark:bg-orange-400/15 dark:text-orange-300">仅剩{{ h.roomsLeft }}间</span>
              <span v-if="h.roomsLeft === 0" class="rounded-md bg-gray-200 px-2 py-1 text-xs font-medium text-gray-500 dark:bg-gray-400/15 dark:text-gray-400">已订完</span>
            </div>
          </div>
        </a>
        <template v-if="loading">
          <div v-for="i in 3" :key="i" class="flex animate-pulse gap-4 rounded-xl border p-3 dark:border-neutral-800">
            <div class="h-[160px] w-[260px] shrink-0 rounded-lg bg-gray-200 dark:bg-neutral-800"></div>
            <div class="flex w-full flex-1 flex-col gap-3">
              <div class="h-5 w-1/3 rounded bg-gray-200 dark:bg-neutral-800"></div>
              <div class="h-4 w-2/3 rounded bg-gray-200 dark:bg-neutral-800"></div>
              <div class="flex gap-2"><div class="h-6 w-16 rounded-full bg-gray-200 dark:bg-neutral-800"></div><div class="h-6 w-20 rounded-full bg-gray-200 dark:bg-neutral-800"></div></div>
              <div class="mt-auto flex items-center justify-between"><div class="h-8 w-24 rounded bg-gray-200 dark:bg-neutral-800"></div><div class="h-7 w-20 rounded bg-gray-200 dark:bg-neutral-800"></div></div>
            </div>
          </div>
        </template>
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
import { Mountain } from 'lucide-vue-next';
import service from '@/utils/request'; // 假设您已封装好 axios 实例
import { useRouter } from 'vue-router';

const router = useRouter();
// --- 类型定义 ---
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

// **修改点: 函数现在可以处理常规搜索和可用性搜索**
async function fetchHotels(params: {
  keyword?: string;
  page: number;
  perPage: number;
  city?: string;
  sortBy?: string;
  sortOrder?: string;
  dateFrom?: string; // 新增
  dateTo?: string;   // 新增
}): Promise<{ items: Hotel[], pagination: Pagination }> {
  
  let endpoint = '/api/hotels';
  const requestParams: Record<string, any> = {
      page: params.page,
      perPage: params.perPage,
      sortOrder: params.sortOrder,
  };

  // 如果提供了日期，则切换到可用性搜索API
  if (params.dateFrom && params.dateTo) {
    endpoint = '/api/hotels/available';
    requestParams.dateFrom = params.dateFrom;
    requestParams.dateTo = params.dateTo;
  }

  if (params.keyword) requestParams.keyword = params.keyword;
  if (params.city) requestParams.city = params.city;
  if (params.sortBy) requestParams.sortBy = params.sortBy;

  console.log(`正在请求 ${endpoint}, 参数:`, requestParams);

  try {
    const response = await service.get(endpoint, { params: requestParams });
    if (response.data && response.data.code === 200) {
      return {
        items: response.data.data.items,
        pagination: response.data.data.pagination,
      };
    } else {
      // 捕获后端返回的业务错误信息
      const errorMessage = response.data?.message || '获取数据失败';
      throw new Error(errorMessage);
    }
  } catch (error) {
    console.error(`请求酒店API (${endpoint}) 时发生错误:`, error);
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
const searchQuery = ref("");
const selectedCity = ref("");
const sortBy = ref("");
const sortOrder = ref("desc");
const dateFrom = ref(""); // 新增
const dateTo = ref("");   // 新增
const popularCities = ['北京', '上海', '三亚', '成都'];
const sortOptions = [
  { label: '综合排序', value: '' },
  { label: '评分', value: 'rating' },
  { label: '价格', value: 'price' },
];

let observer: IntersectionObserver;
let debounceTimer: NodeJS.Timeout | null = null; // **新增: 用于防抖的计时器**

// --- 核心方法 ---
async function loadMore() {
  if (loading.value || !hasMore.value) return;

  loading.value = true;
  try {
    const data = await fetchHotels({
      // **修改点: 传入日期参数**
      keyword: searchQuery.value, 
      page: page.value,
      perPage,
      city: selectedCity.value,
      sortBy: sortBy.value,
      sortOrder: sortOrder.value,
      dateFrom: dateFrom.value,
      dateTo: dateTo.value,
    });
    
    hotels.value.push(...data.items);
    totalPages.value = data.pagination.totalPages;
    
    if (page.value >= totalPages.value) {
      hasMore.value = false;
    } else {
      page.value += 1;
    }

  } catch (error) {
    hasMore.value = false;
  } finally {
    loading.value = false;
  }
}

// --- 筛选与排序的响应方法 (无变化) ---
function selectCity(city: string) {
  selectedCity.value = city;
}

function setSortBy(field: string) {
  sortBy.value = field;
}

function toggleSortOrder() {
  sortOrder.value = sortOrder.value === 'desc' ? 'asc' : 'desc';
}

// **新增: 日期搜索处理函数**
function handleDateSearch() {
  // 前端校验
  if (dateFrom.value && dateTo.value && dateTo.value <= dateFrom.value) {
    alert('离店日期必须晚于入住日期');
    return;
  }
  if ((dateFrom.value && !dateTo.value) || (!dateFrom.value && dateTo.value)) {
    alert('请同时选择入住和离店日期');
    return;
  }
  resetAndLoad();
}

function clearDatesAndSearch() {
  dateFrom.value = '';
  dateTo.value = '';
  resetAndLoad();
}

// --- 重置并加载数据 ---
function resetAndLoad() {
  // **新增: 清除可能存在的防抖计时器，以便立即执行搜索 (例如用户按回车)**
  clearTimeout(debounceTimer); 
  hotels.value = [];
  page.value = 1;
  totalPages.value = 1;
  hasMore.value = true;
  loading.value = false;
  
  // 确保 DOM 更新后再调用 loadMore
  if (observer && loaderRef.value) {
      observer.unobserve(loaderRef.value);
      observer.observe(loaderRef.value);
  }
  loadMore();
}

// --- 生命周期钩子 (基本无变化) ---
onMounted(() => {
  const onScroll = () => {
    stickySolid.value = window.scrollY > 8;
  };
  window.addEventListener("scroll", onScroll, { passive: true });

  observer = new IntersectionObserver(
    (entries) => {
      if (entries[0].isIntersecting) {
        loadMore();
      }
    },
    { rootMargin: "600px 0px" }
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
// **修改点: 分离侦听器以实现防抖**

// 侦听城市和排序的变化，立即触发搜索
watch([selectedCity, sortBy, sortOrder], () => {
  resetAndLoad();
});
// 侦听搜索框的输入，使用防抖来避免频繁请求
watch(searchQuery, () => {
  clearTimeout(debounceTimer);
  debounceTimer = setTimeout(() => {
    resetAndLoad();
  }, 500); // 用户停止输入 500ms 后执行搜索
});

</script>

<style scoped>
@keyframes fade-up {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}
.animate-fade-up { animation: fade-up 0.5s ease-out forwards; }
</style>