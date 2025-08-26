<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import service from '@/utils/request';

// --- 接口与类型定义 ---

interface RoomType {
  id: number;
  name: string;
  price: string;
  imageUrl: string;
  description: string[];
}

// --- 路由与状态管理 ---
const route = useRoute();
const router = useRouter();

// 页面核心状态机: 'loading', 'form', 'error'
const viewState = ref<'loading' | 'form' | 'error'>('loading');
const isSubmitting = ref(false);
const errorMessage = ref('');

// 从路由获取ID
const hotelId = route.query.hotelId as string;
const roomId = route.query.roomId as string;

// 表单数据
const formData = ref({
  userName: '',
  userPhone: '',
  dateFrom: new Date().toISOString().split('T')[0],
  dateTo: new Date(Date.now() + 86400000).toISOString().split('T')[0],
});

// API返回的数据
const roomDetails = ref<RoomType | null>(null);

// --- 计算属性 ---

const stayDuration = computed(() => {
  if (!formData.value.dateFrom || !formData.value.dateTo) return 0;
  const start = new Date(formData.value.dateFrom);
  const end = new Date(formData.value.dateTo);
  if (start >= end) return 0;
  const diff = end.getTime() - start.getTime();
  return Math.ceil(diff / (1000 * 60 * 60 * 24));
});

const totalAmount = computed(() => {
  if (!roomDetails.value || stayDuration.value <= 0) return '0.00';
  const price = parseFloat(roomDetails.value.price);
  return (price * stayDuration.value).toFixed(2);
});

// --- API 调用函数 ---

/**
 * 仅通过房型列表接口获取所需数据
 * @param hId 酒店ID
 * @param rId 房型ID
 */
async function getOrderPageData(hId: string, rId:string) {
  try {
    const response = await service.get(`/api/room-types/${hId}`);

    if (response.data.code !== 200) {
      throw new Error('获取房型信息失败');
    }

    const roomList: RoomType[] = response.data.data;
    const currentRoom = roomList.find(room => room.id.toString() === rId);

    if (!currentRoom) {
      throw new Error('未在酒店下找到指定的房型信息');
    }

    roomDetails.value = currentRoom;
    viewState.value = 'form';
  } catch (error: any) {
    console.error(error);
    errorMessage.value = error.message || '数据加载失败，请检查网络或返回重试。';
    viewState.value = 'error';
  }
}

// 创建订单并跳转
async function handleCreateOrder() {
  // --- 前端输入校验 ---
  if (!formData.value.userName.trim() || !formData.value.userPhone.trim()) {
    alert('请填写完整的住客信息！');
    return;
  }

  const phoneRegex = /^1\d{10}$/; // 校验以1开头的11位数字
  if (!phoneRegex.test(formData.value.userPhone)) {
    alert('请输入有效的11位手机号码！');
    return;
  }

  if (stayDuration.value <= 0) {
    alert('离店日期必须晚于入住日期！');
    return;
  }
  // --- 校验结束 ---

  isSubmitting.value = true;
  errorMessage.value = '';
  
  try {
    const response = await service.post('/api/orders', {
    hotelId: parseInt(hotelId),       // 改为 hotelId（驼峰）
    roomTypeId: parseInt(roomId),     // 改为 roomTypeId（驼峰）
    userName: formData.value.userName.trim(),
    userPhone: formData.value.userPhone,
    dateFrom: formData.value.dateFrom,
    dateTo: formData.value.dateTo,
    });

    if (response.data.code === 200 && response.data.data.orderId) {
      const orderId = response.data.data.orderId;
      // **核心改动：订单创建成功后，跳转到支付页面**
      router.push({ 
        path: '/checkout', 
        query: { 
          orderId: orderId,
          roomTypeName: roomDetails.value?.name || '', // 房型名称（可根据需求调整）
          price: totalAmount.value, // 订单总价
          dateRange: `${formData.value.dateFrom} - ${formData.value.dateTo}`, // 日期范围
        } 
      });
    } else {
      throw new Error(response.data.message || '创建订单失败，未返回订单ID');
    }
  } catch (error: any) {
    console.error(error);
    if (error.response) {
      errorMessage.value = error.response.data.message || '创建订单时发生错误';
    } else {
      errorMessage.value = '创建订单时发生未知网络错误';
    }
  } finally {
    isSubmitting.value = false;
  }
}

// --- 生命周期 ---
onMounted(() => {
  if (!hotelId || !roomId) {
    errorMessage.value = '无效的页面链接，缺少酒店或房型ID。';
    viewState.value = 'error';
    return;
  }
  getOrderPageData(hotelId, roomId);
});
</script>


<template>
  <main class="relative flex min-h-screen items-center justify-center overflow-hidden bg-gradient-to-br from-[#0B1224] via-[#1E1E3A] to-[#2A1742] p-4 text-white">
    <!-- 背景动画 (可选) -->
    <canvas ref="canvasRef" class="pointer-events-none absolute inset-0 h-full w-full opacity-50" />

    <!-- 主内容容器 -->
    <div class="relative w-[min(800px,95vw)] rounded-2xl border border-white/20 p-6 shadow-2xl backdrop-blur-sm md:p-8"
         style="background: rgba(23, 25, 48, 0.5)">

      <!-- 加载状态 -->
      <div v-if="viewState === 'loading'" class="text-center">
        正在加载预订信息...
      </div>

      <!-- 错误状态 -->
      <div v-else-if="viewState === 'error'" class="text-center text-red-400">
        <h2 class="text-xl font-bold">加载失败</h2>
        <p class="mt-2">{{ errorMessage }}</p>
        <button @click="router.back()" class="mt-6 rounded-md border border-white/50 px-4 py-2 text-sm font-medium transition-colors hover:bg-white/10">
          返回上一页
        </button>
      </div>

      <!-- 订单填写表单视图 -->
      <div v-else-if="viewState === 'form' && roomDetails">
        <h1 class="text-2xl font-bold">确认您的预订</h1>
        
        <div class="mt-4 rounded-lg border border-white/20 bg-white/5 p-4">
            <p class="text-lg font-semibold">{{ roomDetails.name }}</p>
            <p class="mt-1 text-sm text-white/60">{{ roomDetails.description.join(' · ') }}</p>
        </div>

        <div class="mt-6 grid grid-cols-1 gap-4 md:grid-cols-2">
            <div>
                <label for="username" class="text-sm text-white/70">住客姓名</label>
                <input v-model="formData.userName" id="username" type="text" placeholder="请输入姓名" class="mt-1 w-full rounded-md border-white/20 bg-transparent p-2 focus:border-[#FFD700] focus:ring-0">
            </div>
            <div>
                <label for="phone" class="text-sm text-white/70">手机号码</label>
                <input v-model="formData.userPhone" id="phone" type="tel" maxlength="11" placeholder="用于接收预订信息" class="mt-1 w-full rounded-md border-white/20 bg-transparent p-2 focus:border-[#FFD700] focus:ring-0">
            </div>
            <div>
                <label for="date-from" class="text-sm text-white/70">入住日期</label>
                <input v-model="formData.dateFrom" id="date-from" type="date" :min="new Date().toISOString().split('T')[0]" class="mt-1 w-full rounded-md border-white/20 bg-transparent p-2 focus:border-[#FFD700] focus:ring-0">
            </div>
            <div>
                <label for="date-to" class="text-sm text-white/70">离店日期</label>
                <input v-model="formData.dateTo" id="date-to" type="date" :min="formData.dateFrom" class="mt-1 w-full rounded-md border-white/20 bg-transparent p-2 focus:border-[#FFD700] focus:ring-0">
            </div>
        </div>

        <div class="mt-6 border-t border-white/20 pt-4 text-right">
          <div class="text-sm text-white/70">共 {{ stayDuration }} 晚</div>
          <div class="text-3xl font-bold text-[#FFD700]">¥{{ totalAmount }}</div>
        </div>
        
        <p v-if="errorMessage" class="mt-4 text-center text-sm text-red-400">{{ errorMessage }}</p>

        <div class="mt-6">
          <button @click="handleCreateOrder" :disabled="isSubmitting" class="h-14 w-full rounded-xl bg-gradient-to-r from-[#FFC300] to-[#FF7D00] text-lg font-bold text-white shadow-lg transition-transform hover:scale-[1.03] disabled:cursor-not-allowed disabled:opacity-50">
            {{ isSubmitting ? '正在创建订单...' : '去支付' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 返回链接 -->
    <button @click="router.back()" class="absolute left-4 top-4 inline-flex items-center text-white/80 transition-colors hover:text-white">
      <svg class="mr-1 h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18" />
      </svg>
      返回
    </button>
  </main>
</template>

<style scoped>
/* 确保日期选择器的日历图标是白色的 */
input[type="date"]::-webkit-calendar-picker-indicator {
  filter: invert(1);
  opacity: 0.6;
  cursor: pointer;
}

/* 移除了不再使用的动画效果 */
</style>