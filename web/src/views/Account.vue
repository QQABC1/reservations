<script setup lang="ts">
import { ref, onMounted, computed } from 'vue';
// import service from '@/utils/request'; // 假设您已封装好 axios 实例
import service from '@/utils/request';
import { useRouter } from 'vue-router';

// --- 接口与类型定义 ---
interface User {
  userId: number;
  name: string;
  avatar: string | null;
  email: string;
}

interface Order {
  id: number;
  hotelName: string;
  roomName: string;
  hotelImageUrl: string;
  dateFrom: string;
  dateTo: string;
  amount: number;
  status: 'PENDING_PAYMENT' | 'BOOKED' | 'CANCELLED' | 'COMPLETED'; // 新增 'COMPLETED'
}

type StatusTab = '' | 'PENDING_PAYMENT' | 'BOOKED' | 'CANCELLED' | 'COMPLETED'; // 新增 'COMPLETED'

// --- 状态管理 ---
const router = useRouter();

// 用户信息状态
const user = ref<User | null>(null);
const userForEdit = ref<{ name: string; avatar: string }>({ name: '', avatar: '' });
const isEditing = ref(false);
const userLoading = ref(true);
const userError = ref('');

// 订单列表状态
const orders = ref<Order[]>([]);
const activeStatusTab = ref<StatusTab>(''); // 空字符串代表 '全部'
const ordersLoading = ref(true);
const ordersError = ref('');

// 分页状态
const currentPage = ref(1);
const totalPages = ref(1);
const pageSize = 10;

// --- API 调用函数 ---

// 1.1 获取用户信息
async function fetchUser(userId: string | number) {
  userLoading.value = true;
  userError.value = '';
  try {
    const response = await service.get(`/api/auth/user/${userId}`);
    if (response.data.code === 200) {
      user.value = response.data.data;
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    userError.value = '用户信息加载失败。';
  } finally {
    userLoading.value = false;
  }
}

// 1.2 更新用户信息
async function handleSaveChanges() {
  if (!user.value || !userForEdit.value.name.trim()) {
    alert('昵称不能为空！');
    return;
  }
  try {
    const response = await service.put('/api/auth/user/profile', {
      name: userForEdit.value.name,
      avatar: userForEdit.value.avatar || null,
    });
    if (response.data.code === 200) {
      user.value.name = userForEdit.value.name;
      user.value.avatar = userForEdit.value.avatar;
      isEditing.value = false;
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    alert('个人信息更新失败: ' + err.message);
  }
}

// 2.1 获取订单列表
async function fetchOrders(page = 1, status: StatusTab = '') {
  if (page === 1) {
    orders.value = [];
  }
  ordersLoading.value = true;
  ordersError.value = '';
  try {
    const response = await service.get('/api/orders', {
      params: {
        status: status || undefined,
        page,
        pageSize,
      },
    });
    if (response.data.code === 200) {
      const { items, pagination } = response.data.data;
      orders.value.push(...items);
      currentPage.value = pagination.currentPage;
      totalPages.value = pagination.totalPages;
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    ordersError.value = '订单列表加载失败。';
  } finally {
    ordersLoading.value = false;
  }
}

// 2.2 取消订单
async function handleCancelOrder(orderId: number) {
  if (!confirm('您确定要取消这个订单吗？')) return;
  try {
    const response = await service.put(`/api/orders/${orderId}/cancel`);
    if (response.data.code === 200) {
      const order = orders.value.find(o => o.id === orderId);
      if (order) {
        order.status = 'CANCELLED';
      }
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    alert('订单取消失败: ' + err.message);
  }
}

// --- 评价功能状态与API ---

// 评价模态框状态
const isReviewModalOpen = ref(false);
const reviewingOrderId = ref<number | null>(null);

// 评价表单状态
const reviewForm = ref({
  rating: 0,
  content: '',
  imageUrls: [] as string[],
});

// 加载状态
const isUploadingImages = ref(false);
const isSubmittingReview = ref(false);

// 3.1 上传评价图片
async function handleImageSelection(event: Event) {
  const input = event.target as HTMLInputElement;
  if (!input.files || input.files.length === 0) return;

  const formData = new FormData();
  for (const file of input.files) {
    formData.append('files', file);
  }

  isUploadingImages.value = true;
  try {
    const response = await service.post('/api/reviews/images/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    // 注意：根据您提供的API文档，成功码是 0，但现有代码用的是 200。这里兼容两种情况。
    if (response.data.code === 200 || response.data.code === 0) {
      reviewForm.value.imageUrls.push(...response.data.data.imageUrls);
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    alert('图片上传失败: ' + (err.message || '请稍后再试'));
  } finally {
    isUploadingImages.value = false;
    // 清空 input 的值，以便用户可以重新选择相同的文件
    input.value = '';
  }
}

// 3.2 提交评价
async function handleReviewSubmit() {
  if (reviewForm.value.rating === 0) {
    alert('请选择评分');
    return;
  }
  if (!reviewForm.value.content.trim()) {
    alert('请输入评价内容');
    return;
  }
  if (!reviewingOrderId.value) return;

  isSubmittingReview.value = true;
  try {
    const response = await service.post(`/api/reviews/orders/${reviewingOrderId.value}`, {
      rating: reviewForm.value.rating,
      content: reviewForm.value.content,
      imageUrls: reviewForm.value.imageUrls,
    });
    if (response.data.code === 200 || response.data.code === 0) {
      alert('评价发布成功！');
      closeReviewModal();
      // 可以在这里更新订单状态为 "已评价" 或重新拉取列表，但根据要求保持不变
    } else {
      throw new Error(response.data.message);
    }
  } catch (err: any) {
    alert('评价提交失败: ' + (err.message || '请稍后再试'));
  } finally {
    isSubmittingReview.value = false;
  }
}

// --- UI 处理函数 (新增部分) ---
function openReviewModal(orderId: number) {
  reviewingOrderId.value = orderId;
  // 重置表单
  reviewForm.value = { rating: 0, content: '', imageUrls: [] };
  isReviewModalOpen.value = true;
}

function closeReviewModal() {
  isReviewModalOpen.value = false;
  reviewingOrderId.value = null;
}

function removeImage(indexToRemove: number) {
    reviewForm.value.imageUrls.splice(indexToRemove, 1);
}


function toggleEditMode(edit: boolean) {
  isEditing.value = edit;
  if (edit && user.value) {
    userForEdit.value = { name: user.value.name, avatar: user.value.avatar || '' };
  }
}

function handleTabClick(status: StatusTab) {
  activeStatusTab.value = status;
  fetchOrders(1, status);
}

function loadMoreOrders() {
    if (currentPage.value < totalPages.value) {
        fetchOrders(currentPage.value + 1, activeStatusTab.value);
    }
}

// **新增：退出登录函数**
function handleLogout() {
    if (confirm('您确定要退出登录吗？')) {
        // 1. 清除本地存储的用户信息和token
        localStorage.removeItem('userInfo');
        localStorage.removeItem('authToken'); // 假设您的token存储在这里
        
        // 2. 跳转到登录页
        router.push('/');
    }
}

const getStatusDisplay = computed(() => {
    return (status: Order['status']) => {
        const statuses = {
            PENDING_PAYMENT: { text: '待支付', class: 'border-yellow-400/50 bg-yellow-400/10 text-yellow-300' },
            BOOKED: { text: '已预订', class: 'border-green-400/50 bg-green-400/10 text-green-300' },
            CANCELLED: { text: '已取消', class: 'border-gray-500/50 bg-gray-500/10 text-gray-400' },
            COMPLETED: { text: '已完成', class: 'border-blue-400/50 bg-blue-400/10 text-blue-300' } // 新增 COMPLETED 状态
        };
        return statuses[status] || statuses.CANCELLED;
    }
});

// --- 生命周期 ---
onMounted(() => {
  try {
    const userInfoStr = localStorage.getItem('userInfo');
    if (!userInfoStr) {
      // 如果本地没有用户信息，直接跳转到登录页
      router.push('/login');
      return;
    }
    const userInfo = JSON.parse(userInfoStr);
    const userId = userInfo.userId;
    if (!userId) {
        throw new Error("用户信息无效");
    }
    fetchUser(userId);
    fetchOrders(1, activeStatusTab.value);
  } catch (error) {
      console.error("加载用户信息失败:", error);
      // 解析失败或信息不全，也跳转到登录
      router.push('/login');
  }
});
</script>

<template>
  <main class="min-h-screen bg-gray-900 text-gray-200 font-sans">
    <div class="mx-auto max-w-4xl px-4 py-8 md:py-12">
      
      <!-- 个人信息区域 -->
      <section class="relative overflow-hidden rounded-2xl border border-blue-500/20 bg-[#121829] p-6 shadow-2xl backdrop-blur-sm">
        <div class="absolute -top-1/2 -right-1/3 h-[300px] w-[300px] rounded-full bg-gradient-to-tr from-blue-600/30 to-purple-600/30 blur-3xl"></div>

        <div v-if="userLoading" class="text-center text-gray-400">个人信息加载中...</div>
        <div v-else-if="userError" class="text-center text-red-400">{{ userError }}</div>
        
        <div v-else-if="user" class="relative z-10 flex flex-col items-center gap-6 sm:flex-row">
            <!-- 头像 -->
            <div class="relative h-28 w-28 shrink-0">
                <img :src="isEditing ? userForEdit.avatar || '/default-avatar.png' : user.avatar || '/default-avatar.png'" 
                     alt="用户头像" 
                     class="h-full w-full rounded-full object-cover ring-4 ring-blue-500/30 transition-transform duration-300 hover:scale-105">
            </div>
            
            <!-- 查看模式 -->
            <div v-if="!isEditing" class="flex-grow text-center sm:text-left">
                <h1 class="text-3xl font-bold tracking-wider text-white">{{ user.name }}</h1>
                <p class="mt-1 text-gray-400">{{ user.email }}</p>
                <!-- **新增的操作按钮组** -->
                <div class="mt-4 flex flex-wrap justify-center gap-3 sm:justify-start">
                    <button @click="toggleEditMode(true)" class="inline-flex items-center gap-2 rounded-lg border border-gray-600 px-4 py-2 text-sm font-medium text-gray-300 transition-colors hover:border-blue-500 hover:bg-blue-500/10">
                      <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z" /></svg>
                      编辑资料
                    </button>
                     <button @click="router.push('/hotels')" class="inline-flex items-center gap-2 rounded-lg border border-gray-600 px-4 py-2 text-sm font-medium text-gray-300 transition-colors hover:border-green-500 hover:bg-green-500/10">
                      <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6" /></svg>
                      返回首页
                    </button>
                    <button @click="handleLogout" class="inline-flex items-center gap-2 rounded-lg border border-red-500/50 px-4 py-2 text-sm font-medium text-red-400 transition-colors hover:bg-red-500/10">
                       <svg class="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" /></svg>
                      退出登录
                    </button>
                </div>
            </div>
            
            <!-- 编辑模式 -->
            <div v-else class="w-full flex-grow space-y-4">
                <div>
                    <label for="name" class="text-sm font-medium text-gray-400">昵称</label>
                    <input v-model="userForEdit.name" id="name" type="text" placeholder="输入您的新昵称" class="mt-1 w-full rounded-lg border-gray-600 bg-[#0A0F1A] p-2 text-white focus:border-blue-500 focus:ring-0">
                </div>
                 <div>
                    <label for="avatar" class="text-sm font-medium text-gray-400">头像链接</label>
                    <input v-model="userForEdit.avatar" id="avatar" type="text" placeholder="输入新的头像URL" class="mt-1 w-full rounded-lg border-gray-600 bg-[#0A0F1A] p-2 text-white focus:border-blue-500 focus:ring-0">
                </div>
                <div class="flex gap-3 pt-2">
                    <button @click="handleSaveChanges" class="rounded-lg bg-gradient-to-r from-blue-600 to-purple-600 px-5 py-2 text-sm font-semibold text-white shadow-lg transition-transform hover:scale-105">保存更改</button>
                    <button @click="toggleEditMode(false)" class="rounded-lg border border-gray-600 px-5 py-2 text-sm transition-colors hover:bg-gray-700">取消</button>
                </div>
            </div>
        </div>
      </section>

      <!-- 订单列表区域 -->
      <section class="mt-10 md:mt-12">
        <h2 class="text-2xl font-bold tracking-wider text-white">我的订单</h2>

        <!-- 过滤标签 -->
        <div class="mt-4 border-b border-gray-700">
            <nav class="-mb-px flex space-x-6">
                <button @click="handleTabClick('')" :class="[activeStatusTab === '' ? 'border-blue-500 text-blue-400' : 'border-transparent text-gray-400 hover:border-gray-500 hover:text-gray-200']" class="whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors">全部</button>
                <button @click="handleTabClick('PENDING_PAYMENT')" :class="[activeStatusTab === 'PENDING_PAYMENT' ? 'border-blue-500 text-blue-400' : 'border-transparent text-gray-400 hover:border-gray-500 hover:text-gray-200']" class="whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors">待支付</button>
                <button @click="handleTabClick('BOOKED')" :class="[activeStatusTab === 'BOOKED' ? 'border-blue-500 text-blue-400' : 'border-transparent text-gray-400 hover:border-gray-500 hover:text-gray-200']" class="whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors">已预订</button>
                <button @click="handleTabClick('CANCELLED')" :class="[activeStatusTab === 'CANCELLED' ? 'border-blue-500 text-blue-400' : 'border-transparent text-gray-400 hover:border-gray-500 hover:text-gray-200']" class="whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors">已取消</button>
                <button @click="handleTabClick('COMPLETED')" :class="[activeStatusTab === 'COMPLETED' ? 'border-blue-500 text-blue-400' : 'border-transparent text-gray-400 hover:border-gray-500 hover:text-gray-200']" class="whitespace-nowrap border-b-2 px-1 py-3 text-sm font-medium transition-colors">已完成</button>
            </nav>
        </div>

        <!-- 订单列表 -->
        <div class="mt-6 space-y-5">
            <div v-if="ordersLoading && orders.length === 0" class="text-center text-gray-400 py-8">订单加载中...</div>
            <div v-else-if="ordersError" class="text-center text-red-400 py-8">{{ ordersError }}</div>
            <div v-else-if="orders.length === 0" class="text-center text-gray-400 py-8">这里空空如也，快去下单吧！</div>
            
            <!-- 订单卡片 -->
            <div v-for="order in orders" :key="order.id" class="animate-fade-in-up flex flex-col gap-4 rounded-2xl border border-gray-700/50 bg-[#161d31] p-4 shadow-lg transition-all duration-300 hover:border-blue-500/50 hover:shadow-blue-500/10 sm:flex-row">
                <img :src="order.hotelImageUrl" alt="酒店图片" class="h-40 w-full shrink-0 rounded-lg object-cover sm:h-auto sm:w-48">
                <div class="flex flex-1 flex-col">
                    <div class="flex items-start justify-between">
                        <h3 class="font-semibold text-white">{{ order.hotelName }}</h3>
                        <span :class="getStatusDisplay(order.status).class" class="shrink-0 rounded-full border px-2 py-0.5 text-xs font-medium">{{ getStatusDisplay(order.status).text }}</span>
                    </div>
                    <p class="text-sm text-gray-400">{{ order.roomName }}</p>
                    <p class="mt-1 text-sm text-gray-400">{{ order.dateFrom }} 至 {{ order.dateTo }}</p>
                    
                    <div class="mt-auto flex items-end justify-between pt-4">
                        <div>
                            <span class="text-sm text-gray-400">订单总额</span>
                            <p class="font-bold text-xl text-blue-400">¥{{ order.amount.toFixed(2) }}</p>
                        </div>
                          <div class="flex gap-2">
                           <div v-if="order.status === 'PENDING_PAYMENT'">
                                <button @click="handleCancelOrder(order.id)" class="rounded-md border border-gray-600 px-4 py-2 text-sm font-medium text-gray-300 transition-colors hover:bg-gray-700">取消订单</button>
                                <button @click="router.push(`/checkout?orderId=${order.id}`)" class="rounded-md bg-gradient-to-r from-blue-600 to-purple-600 px-4 py-2 text-sm font-medium text-white shadow-lg transition-transform hover:scale-105">立即支付</button>
                           </div>
                           <!-- 修改点：只有当订单状态为 'COMPLETED' 时才显示评价按钮 -->
                           <div v-if="order.status === 'COMPLETED'">
                               <button @click="openReviewModal(order.id)" class="rounded-md bg-gradient-to-r from-green-500 to-teal-500 px-4 py-2 text-sm font-medium text-white shadow-lg transition-transform hover:scale-105">发表评价</button>
                           </div>
                        </div>
                        
                    </div>
                </div>
            </div>
            
             <!-- 加载更多按钮 -->
             <div v-if="!ordersError && orders.length > 0 && currentPage < totalPages" class="pt-4 text-center">
                <button @click="loadMoreOrders" :disabled="ordersLoading" class="rounded-lg bg-gray-800 px-5 py-2.5 text-sm font-medium text-gray-300 transition-colors hover:bg-gray-700 disabled:cursor-not-allowed disabled:opacity-50">
                    {{ ordersLoading ? '加载中...' : '加载更多' }}
                </button>
            </div>
        </div>
      </section>
    </div>
    <!-- 新增：评价模态框 -->
      <div v-if="isReviewModalOpen" class="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm" @click.self="closeReviewModal">
        <div class="animate-fade-in-up w-full max-w-lg rounded-2xl border border-gray-700/50 bg-[#161d31] p-6 shadow-2xl">
          <div class="flex items-center justify-between">
            <h2 class="text-xl font-bold text-white">发表评价</h2>
            <button @click="closeReviewModal" class="text-gray-400 hover:text-white">&times;</button>
          </div>

          <!-- 评分 -->
          <div class="mt-6">
            <label class="text-sm font-medium text-gray-400">评分</label>
            <div class="mt-2 flex items-center gap-2">
              <button v-for="star in 5" :key="star" @click="reviewForm.rating = star" class="transition-transform hover:scale-110">
                <svg class="h-7 w-7" :class="star <= reviewForm.rating ? 'text-yellow-400' : 'text-gray-600'" fill="currentColor" viewBox="0 0 20 20">
                  <path d="M9.049 2.927c.3-.921 1.603-.921 1.902 0l1.07 3.292a1 1 0 00.95.69h3.462c.969 0 1.371 1.24.588 1.81l-2.8 2.034a1 1 0 00-.364 1.118l1.07 3.292c.3.921-.755 1.688-1.54 1.118l-2.8-2.034a1 1 0 00-1.175 0l-2.8 2.034c-.784.57-1.838-.197-1.539-1.118l1.07-3.292a1 1 0 00-.364-1.118L2.98 8.72c-.783-.57-.38-1.81.588-1.81h3.461a1 1 0 00.951-.69l1.07-3.292z" />
                </svg>
              </button>
            </div>
          </div>

          <!-- 评价内容 -->
          <div class="mt-4">
            <label for="reviewContent" class="text-sm font-medium text-gray-400">评价内容</label>
            <textarea v-model="reviewForm.content" id="reviewContent" rows="4" placeholder="分享您的入住体验吧..." class="mt-2 w-full rounded-lg border-gray-600 bg-[#0A0F1A] p-3 text-gray-200 focus:border-blue-500 focus:ring-0"></textarea>
          </div>

          <!-- 图片上传 -->
          <div class="mt-4">
             <label class="text-sm font-medium text-gray-400">上传图片</label>
             <div class="mt-2 flex items-center gap-3">
                <!-- 图片预览 -->
                <div v-for="(url, index) in reviewForm.imageUrls" :key="index" class="relative h-20 w-20 shrink-0">
                    <img :src="url" class="h-full w-full rounded-md object-cover">
                    <button @click="removeImage(index)" class="absolute -top-1 -right-1 flex h-5 w-5 items-center justify-center rounded-full bg-red-500 text-white text-xs">&times;</button>
                </div>
                <!-- 上传按钮 -->
                <label v-if="reviewForm.imageUrls.length < 5" class="flex h-20 w-20 cursor-pointer flex-col items-center justify-center rounded-md border-2 border-dashed border-gray-600 text-gray-500 transition-colors hover:border-blue-500 hover:text-blue-400">
                    <svg class="h-8 w-8" fill="none" viewBox="0 0 24 24" stroke="currentColor"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="1.5" d="M12 4v16m8-8H4" /></svg>
                    <span class="text-xs">{{ isUploadingImages ? '上传中' : '添加图片' }}</span>
                    <input type="file" multiple accept="image/*" @change="handleImageSelection" :disabled="isUploadingImages" class="hidden">
                </label>
             </div>
          </div>

          <!-- 提交按钮 -->
          <div class="mt-6 flex justify-end">
            <button @click="handleReviewSubmit" :disabled="isSubmittingReview || isUploadingImages" class="rounded-lg bg-gradient-to-r from-blue-600 to-purple-600 px-6 py-2.5 text-sm font-semibold text-white shadow-lg transition-transform hover:scale-105 disabled:cursor-not-allowed disabled:opacity-60">
                {{ isSubmittingReview ? '提交中...' : '提交评价' }}
            </button>
          </div>
        </div>
      </div>
  </main>
</template>

<style scoped>
@keyframes fade-in-up {
  from {
    opacity: 0;
    transform: translateY(15px);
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