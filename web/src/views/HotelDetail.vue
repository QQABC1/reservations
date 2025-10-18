<script setup lang="ts">
import { ref, computed, onMounted } from 'vue';
import service from '@/utils/request';
import router from '@/router';
import { useRoute } from 'vue-router';

const route = useRoute();
const hotelId = route.params.id as string;

// --- 类型定义 ---
interface HotelDetail {
  id: number;
  name: string;
  address: string;
  images: string[];
  highlights: string[];
  todayMinPrice: number;
}

interface RoomType {
  id: number;
  name: string;
  price: string;
  imageUrl: string;
  description: string[];
}



// 新增：定义用户信息的接口
interface User {
  name: string;
  avatar: string;
}

// 修改：更新 Review 接口以匹配API响应
interface Review {
  reviewId: number; // 从 id 修改为 reviewId
  rating: number;
  content: string;
  images: string[]; // 从 imageUrls 修改为 images
  createdAt: string;
  user: User; // 嵌套 User 对象
}

// 修改：更新 ReviewListVO 接口以匹配API响应
interface ReviewListVO {
  total: number;
  list: Review[]; // 从 reviews 修改为 list
}

// --- API 请求函数 ---

/**
 * 根据酒店ID获取酒店的详细信息。
 */
async function getHotelDetails(id: string): Promise<HotelDetail> {
  try {
    const response = await service.get(`/api/hotels/${id}`);
    if (response.data && response.data.code === 200) {
      return response.data.data;
    } else {
      throw new Error(response.data.message || '获取酒店详情失败');
    }
  } catch (error) {
    console.error(`请求酒店详情API时发生错误 (ID: ${id}):`, error);
    throw error;
  }
}

/**
 * 根据酒店ID获取房型列表。
 */
async function getRoomTypes(id: string): Promise<RoomType[]> {
  try {
    const response = await service.get(`/api/room-types/${id}`);
    if (response.data && response.data.code === 200) {
      return response.data.data;
    } else {
      throw new Error(response.data.message || '获取房型列表失败');
    }
  } catch (error) {
    console.error(`请求房型列表API时发生错误 (ID: ${id}):`, error);
    throw error;
  }
}

/**
 * 根据酒店ID获取评价列表。
 */
async function getReviews(id: string, page = 1, pageSize = 10): Promise<ReviewListVO> {
  try {
    const response = await service.get(`/api/reviews/${id}`, {
      params: { page, pageSize }
    });
    if (response.data && response.data.code === 200) {
      return response.data.data;
    } else {
      throw new Error(response.data.message || '获取评价列表失败');
    }
  } catch (error) {
    console.error(`请求评价列表API时发生错误 (ID: ${id}):`, error);
    throw error;
  }
}


// --- 状态管理 ---
const hotel = ref<HotelDetail | null>(null);
const roomTypes = ref<RoomType[]>([]);
const reviewsData = ref<ReviewListVO>({ total: 0, list: [] });
const loading = ref(true);
const error = ref<string | null>(null);

// UI 相关的状态
const currentImageIndex = ref(0);
type Tab = "overview" | "rooms" | "reviews";
const activeTab = ref<Tab>("overview");
const tabs: { key: Tab; label: string }[] = [
  { key: "overview", label: "酒店概况" },
  { key: "rooms", label: "房型列表" },
  { key: "reviews", label: "用户评价" },
];

const selectedRoomId = ref<number | null>(null);
const isQuickReserveBarOpen = computed(() => !!selectedRoomId.value);

// --- 方法 ---

function navigateCarousel(direction: 'next' | 'prev') {
  if (!hotel.value || hotel.value.images.length === 0) return;
  const imageCount = hotel.value.images.length;
  const newIndex = direction === 'next' ? currentImageIndex.value + 1 : currentImageIndex.value - 1;
  currentImageIndex.value = (newIndex + imageCount) % imageCount;
}

function selectRoom(roomId: number) {
  selectedRoomId.value = selectedRoomId.value === roomId ? null : roomId;
}

function confirmBooking() {
  alert(`预订成功，房型ID: ${selectedRoomId.value}`);
    router.push({
    path: "/order/create",
    query: {
      hotelId: hotelId,
      roomId: selectedRoomId.value,
    },
  });
}

// --- 生命周期钩子 ---

onMounted(async () => {
  loading.value = true;
  error.value = null;
  try {
    const [hotelData, roomTypesData, reviewListData] = await Promise.all([
      getHotelDetails(hotelId),
      getRoomTypes(hotelId),
      getReviews(hotelId) // 添加获取评论的调用
    ]);
    hotel.value = hotelData;
    roomTypes.value = roomTypesData;
    reviewsData.value = reviewListData;
  } catch (err) {
    error.value = "数据加载失败，请稍后重试。";
    console.error(err);
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <main class="min-h-screen bg-white text-neutral-900 dark:bg-[#121212] dark:text-neutral-100">

    <!-- 加载状态 -->
    <div v-if="loading" class="flex h-screen items-center justify-center">
      <p class="text-neutral-500">正在努力加载酒店信息...</p>
    </div>

    <!-- 错误状态 -->
    <div v-else-if="error" class="flex h-screen flex-col items-center justify-center p-4 text-center">
        <p class="text-lg font-semibold text-red-500">哎呀，出错了！</p>
        <p class="mt-2 text-neutral-600">{{ error }}</p>
    </div>

    <!-- 成功加载后显示的内容 -->
    <template v-else-if="hotel">
      <!-- 页面头部 -->
      <header class="mx-auto flex h-14 max-w-6xl items-center gap-2 px-4">
        <button @click="$router.back()" class="flex h-10 w-10 items-center justify-center rounded-full hover:bg-gray-100 dark:hover:bg-neutral-800">
          <svg class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18" /></svg>
        </button>
        <div class="ml-2">
          <h1 class="text-lg font-semibold">{{ hotel.name }}</h1>
          <div class="mt-0.5 flex items-center gap-2 text-sm text-neutral-500">
            <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" /><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" /></svg>
            {{ hotel.address }}
          </div>
        </div>
      </header>

      <!-- 图片轮播 -->
      <section v-if="hotel.images && hotel.images.length" class="relative mx-auto h-[55vh] max-w-6xl overflow-hidden rounded-xl md:h-[65vh]">
        <button @click="navigateCarousel('prev')" aria-label="上一张" class="absolute left-3 top-1/2 z-10 -translate-y-1/2 rounded-full bg-black/40 p-2 text-white backdrop-blur transition-colors hover:bg-black/60">
          <svg class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7" /></svg>
        </button>
        <button @click="navigateCarousel('next')" aria-label="下一张" class="absolute right-3 top-1/2 z-10 -translate-y-1/2 rounded-full bg-black/40 p-2 text-white backdrop-blur transition-colors hover:bg-black/60">
          <svg class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7" /></svg>
        </button>
        <div class="relative h-full w-full">
          <img v-for="(src, i) in hotel.images" :key="src" :src="src" :alt="`酒店图片 ${i + 1}`"
               class="absolute inset-0 h-full w-full bg-gray-200 object-cover transition-opacity duration-700 dark:bg-neutral-800"
               :class="i === currentImageIndex ? 'opacity-100 z-0' : 'opacity-0 -z-10'" />
        </div>
        <div class="pointer-events-none absolute inset-x-0 bottom-4 flex justify-center gap-2">
          <button v-for="(_, i) in hotel.images" :key="i"
                @click.stop="currentImageIndex = i"
                class="pointer-events-auto h-2 w-2 cursor-pointer rounded-full transition-all"
                :class="i === currentImageIndex ? 'w-4 bg-[#165DFF]' : 'bg-white/50 hover:bg-white/80'" />
        </div>
      </section>
      
      <!-- 标签页导航 -->
      <nav class="sticky top-0 z-20 mt-4 border-b bg-white/80 backdrop-blur dark:border-neutral-800 dark:bg-[#121212]/80">
        <div class="mx-auto max-w-6xl px-4">
          <div class="relative flex gap-6">
            <button v-for="t in tabs" :key="t.key" @click="activeTab = t.key"
                    class="relative py-3 text-sm font-medium transition-colors"
                    :class="activeTab === t.key ? 'text-neutral-900 dark:text-neutral-100' : 'text-neutral-500 hover:text-neutral-900 dark:hover:text-neutral-100'">
              {{ t.label }}
              <span v-if="activeTab === t.key" class="absolute -bottom-px left-0 h-0.5 w-full bg-gradient-to-r from-[#165DFF] to-[#7A3CFF]"></span>
            </button>
          </div>
        </div>
      </nav>
      
      <!-- 标签页内容 -->
      <section class="mx-auto max-w-6xl px-4 py-8">
        <!-- 酒店概况 -->
        <div v-if="activeTab === 'overview'" class="grid grid-cols-1 gap-8 md:grid-cols-3">
          <div class="md:col-span-2 space-y-4">
            <h3 class="text-xl font-semibold">酒店亮点</h3>
            <ul v-if="hotel.highlights && hotel.highlights.length" class="grid gap-3">
              <li v-for="(highlight, index) in hotel.highlights" :key="index" class="flex items-center gap-3 text-neutral-700 dark:text-neutral-300">
                <svg class="h-4 w-4 shrink-0 text-yellow-400" fill="currentColor" viewBox="0 0 20 20"><path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" /></svg>
                {{ highlight }}
              </li>
            </ul>
             <p v-else class="text-neutral-500">该酒店暂无亮点信息。</p>
          </div>
          <aside class="h-fit rounded-xl border p-4 shadow-sm dark:border-neutral-800">
            <div class="text-sm text-neutral-500">今日最低价</div>
            <div class="mt-1 text-3xl font-bold text-yellow-500">¥{{ hotel.todayMinPrice }}</div>
            <button @click="activeTab = 'rooms'" class="mt-4 w-full rounded-lg bg-gradient-to-r from-[#0E2EBF] to-[#5B2DAC] py-2.5 text-sm font-semibold text-white shadow transition-all hover:shadow-lg hover:brightness-110">
              查看房型
            </button>
          </aside>
        </div>
        
        <!-- 房型列表 -->
        <div v-if="activeTab === 'rooms'" id="rooms" class="grid gap-4">
          <div v-for="room in roomTypes" :key="room.id" class="flex flex-col gap-3 rounded-xl border p-3 shadow-sm transition-all md:flex-row dark:border-neutral-800" :class="{ 'ring-2 ring-blue-500': selectedRoomId === room.id }">
            <img :src="room.imageUrl" :alt="room.name" class="h-[180px] w-full shrink-0 rounded-lg bg-gray-200 object-cover md:h-[140px] md:w-[220px] dark:bg-neutral-800" />
            <div class="flex min-w-0 flex-1 flex-col">
              <div class="flex items-start justify-between gap-4">
                <div>
                    <h4 class="text-lg font-semibold">{{ room.name }}</h4>
                    <p v-if="room.description.length" class="mt-1 text-sm text-neutral-500">{{ room.description.join(' · ') }}</p>
                </div>
                <div class="shrink-0 text-2xl font-bold text-yellow-500">¥{{ room.price }}</div>
              </div>
              <div class="mt-auto flex justify-end pt-2">
                <button @click="selectRoom(room.id)" class="inline-flex min-w-[90px] items-center justify-center rounded-md px-4 py-2 text-sm font-medium text-white shadow transition-transform hover:scale-105" :class="selectedRoomId === room.id ? 'bg-[#0E2EBF] hover:bg-[#0E2EBF]/90' : 'bg-gradient-to-r from-[#0E2EBF] to-[#5B2DAC]'">
                  <svg v-if="selectedRoomId === room.id" class="mr-2 h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="3" d="M5 13l4 4L19 7" /></svg>
                  {{ selectedRoomId === room.id ? "已选中" : "预订" }}
                </button>
              </div>
            </div>
          </div>
        </div>

<!-- 用户评价 -->
        <div v-if="activeTab === 'reviews'">
            <!-- 修改点：检查 reviewsData.list 是否存在且有长度 -->
            <div v-if="reviewsData && reviewsData.list && reviewsData.list.length > 0" class="space-y-6">
                <!-- 修改点：遍历 reviewsData.list -->
                <div v-for="review in reviewsData.list" :key="review.reviewId" class="flex gap-4 border-b pb-4 dark:border-neutral-800">
                    <!-- 修改点：绑定 review.user.avatar -->
                    <img :src="review.user.avatar" alt="用户头像" class="h-10 w-10 rounded-full bg-gray-200 dark:bg-neutral-800" />
                    <div class="flex-1">
                        <div class="flex items-center justify-between">
                            <!-- 修改点：显示 review.user.name -->
                            <span class="font-semibold">{{ review.user.name }}</span>
                            <span class="text-xs text-neutral-500">{{ new Date(review.createdAt).toLocaleDateString() }}</span>
                        </div>
                        <div class="mt-1 flex items-center gap-1">
                            <!-- rating 逻辑是正确的，无需修改 -->
                            <svg v-for="i in 5" :key="i" class="h-4 w-4" :class="i <= review.rating ? 'text-yellow-400' : 'text-gray-300 dark:text-neutral-600'" fill="currentColor" viewBox="0 0 20 20">
                                <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                            </svg>
                        </div>
                        <p class="mt-3 text-neutral-800 dark:text-neutral-200">{{ review.content }}</p>
                        <!-- 修改点：检查并遍历 review.images -->
                        <div v-if="review.images && review.images.length" class="mt-3 grid grid-cols-3 gap-2">
                            <img v-for="(img, index) in review.images" :key="index" :src="img" alt="评价图片" class="aspect-square w-full rounded-md bg-gray-200 object-cover dark:bg-neutral-800" />
                        </div>
                    </div>
                </div>
            </div>
            <div v-else class="text-center text-neutral-500">
                暂无用户评价。
            </div>
        </div>

      </section>
   
      <!-- 快速预订栏 -->
      <div class="fixed inset-x-0 bottom-0 z-30 mx-auto w-full max-w-6xl px-4 transition-transform duration-300 ease-out"
           :class="isQuickReserveBarOpen ? 'translate-y-0' : 'translate-y-full'">
        <div class="flex items-center justify-between rounded-t-2xl border border-b-0 bg-white/85 p-4 backdrop-blur-sm shadow-2xl dark:border-neutral-800 dark:bg-[#1E1E1E]/85">
          <div class="flex items-baseline gap-2">
            <div class="text-sm text-neutral-500">已选房型</div>
            <div class="text-xl font-bold text-yellow-500">信息确认</div>
          </div>
          <div class="flex gap-3">
            <button @click="selectedRoomId = null" class="rounded-md border bg-white px-4 py-2 text-sm font-medium text-gray-700 shadow-sm hover:bg-gray-50 dark:border-neutral-700 dark:bg-neutral-800 dark:text-neutral-200 dark:hover:bg-neutral-700">取消</button>
            <button @click="confirmBooking" class="rounded-md bg-gradient-to-r from-[#0E2EBF] to-[#5B2DAC] px-5 py-2 text-sm font-semibold text-white shadow transition-all hover:shadow-lg hover:brightness-110">去下单</button>
          </div>
        </div>
      </div>
    </template>
  </main>
</template>