<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import service from '@/utils/request';

// --- ROUTER & STATE ---
const route = useRoute();
const router = useRouter();

// Component state management
const viewState = ref<'paying' | 'success' | 'error'>('paying'); // Manages which view to show
const isSubmitting = ref(false); // Disables the button during API call
const errorMessage = ref(''); // To display any errors

// Reactive object to hold order details from the URL
const orderDetails = ref({
  orderId: '',
  roomTypeName: '房型信息',
  price: '0.00',
  dateRange: '入住日期 - 离店日期'
});

// --- API CALL ---
async function handleConfirmPayment() {
  if (isSubmitting.value || !orderDetails.value.orderId) return;

  isSubmitting.value = true;
  
  try {
    const response = await service.post(`/api/orders/${orderDetails.value.orderId}/pay`);
    if (response.data.code === 200) {
      // If payment is successful, switch to the success view
      viewState.value = 'success';
    } else {
      // If API returns an error message
      throw new Error(response.data.message || '支付失败，请稍后重试');
    }
  } catch (error: any) {
    console.error("Payment failed:", error);
    alert(error.message || '支付过程中发生网络错误');
  } finally {
    isSubmitting.value = false;
  }
}


// --- LIFECYCLE HOOKS ---
onMounted(() => {
  // Read order details from the route query when the component loads
  const { orderId, hotelName, roomTypeName, price, dateRange } = route.query;
  
  if (!orderId) {
    // If there's no orderId, show an error
    viewState.value = 'error';
    errorMessage.value = '无效的支付链接，缺少订单ID。';
    return;
  }
  
  // Populate the reactive state with data from the URL
  orderDetails.value = {
    orderId: orderId as string,
    roomTypeName: (roomTypeName as string) || '房型信息',
    price: (price as string) || '0.00',
    dateRange: (dateRange as string) || '日期信息'
  };

  // The canvas animation logic remains the same
  initializeCanvasAnimation();
});

onUnmounted(() => {
  cancelAnimationFrame(animationFrameId);
  // In a real SPA, you'd also remove the resize listener
  // window.removeEventListener("resize", onResize);
});


// --- CANVAS ANIMATION (from your template) ---
const canvasRef = ref<HTMLCanvasElement | null>(null);
let animationFrameId: number;

function initializeCanvasAnimation() {
  const c = canvasRef.value;
  if (!c) return;
  const ctx = c.getContext("2d");
  if (!ctx) return;

  const stars = Array.from({ length: 100 }).map(() => ({
    x: Math.random() * c.width,
    y: Math.random() * c.height,
    r: Math.random() * 1.5 + 0.5,
    s: Math.random() * 0.5 + 0.2,
  }));

  const draw = () => {
    if (!ctx || !c) return;
    ctx.clearRect(0, 0, c.width, c.height);
    for (const star of stars) {
      ctx.fillStyle = "rgba(255, 255, 255, 0.6)";
      ctx.beginPath();
      ctx.arc(star.x, star.y, star.r, 0, Math.PI * 2);
      ctx.fill();
      star.y -= star.s;
      if (star.y < 0) {
        star.y = c.height;
        star.x = Math.random() * c.width;
      }
    }
    animationFrameId = requestAnimationFrame(draw);
  };

  const onResize = () => {
    if (!c) return;
    c.width = c.clientWidth;
    c.height = c.clientHeight;
  };
  
  window.addEventListener("resize", onResize, { passive: true });
  onResize();
  draw();
}
</script>

<template>
  <main class="relative flex min-h-screen items-center justify-center overflow-hidden bg-gradient-to-br from-[#0B1224] via-[#1E1E3A] to-[#2A1742] text-white">
    <canvas ref="canvasRef" class="pointer-events-none absolute inset-0 h-full w-full opacity-50" />

    <div
      class="relative w-[min(800px,92vw)] rounded-2xl border border-[#FFD700]/40 p-8 shadow-2xl"
      style="background-image: radial-gradient(circle at 20% -10%, rgba(22,93,255,0.15), transparent 40%), radial-gradient(circle at 120% 20%, rgba(122,60,255,0.15), transparent 45%)"
    >
      <!-- Error View -->
      <div v-if="viewState === 'error'" class="text-center text-red-400">
         <h2 class="text-xl font-bold">出错了</h2>
         <p class="mt-2">{{ errorMessage }}</p>
      </div>

      <!-- Payment View -->
      <div v-if="viewState === 'paying'">
        <div class="space-y-1">
          <div class="text-sm text-white/70">订单信息</div>
          <div class="text-lg font-semibold">{{ orderDetails.roomTypeName }}</div>
          <div class="text-sm text-white/70">{{ orderDetails.dateRange }}</div>
        </div>
        <div class="relative mt-6 inline-flex text-4xl font-extrabold text-[#FFD700]">
          ¥{{ orderDetails.price }}
          <span class="pointer-events-none absolute inset-0 animate-shine bg-[linear-gradient(120deg,transparent,rgba(255,255,255,0.6),transparent)] bg-[length:200%_100%]" />
        </div>
        <div class="mt-8">
          <button
            @click="handleConfirmPayment"
            :disabled="isSubmitting"
            class="group relative mx-auto block h-14 w-full overflow-hidden rounded-xl bg-gradient-to-r from-[#FFC300] to-[#FF7D00] text-lg font-bold text-white shadow-lg transition-transform hover:scale-[1.03] disabled:opacity-50"
          >
            <span class="relative z-10">{{ isSubmitting ? '正在处理...' : '确认支付' }}</span>
            <span class="pointer-events-none absolute inset-0 animate-pulse-ring rounded-xl ring-2 ring-[#FFD700]/50" />
          </button>
        </div>
        <div v-if="isSubmitting" class="pointer-events-none absolute inset-0 grid place-items-center">
          <div class="h-16 w-16 animate-pop rounded-full bg-[#FFD700]/20" />
        </div>
      </div>

      <!-- Success View -->
      <div v-if="viewState === 'success'" class="flex flex-col items-center justify-center py-16">
        <div class="relative">
          <div class="absolute inset-0 animate-explode rounded-full bg-emerald-500/30" />
          <div class="relative grid h-24 w-24 place-items-center rounded-full bg-emerald-500 text-white shadow-xl">
            <!-- Check Icon -->
            <svg class="h-10 w-10" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="3">
              <path stroke-linecap="round" stroke-linejoin="round" d="M5 13l4 4L19 7" />
            </svg>
          </div>
        </div>
        <h2 class="mt-6 text-2xl font-bold">预订成功！</h2>
        <p class="mt-1 text-white/70">我们已为你保留房间，祝旅途愉快</p>
        <div class="mt-8 flex flex-col gap-3 sm:flex-row">
          <button @click="router.push('/account')" class="rounded-md border border-[#FFD700] px-4 py-2 text-sm font-medium text-[#FFD700] transition-colors hover:bg-[#FFD700]/10">
            查看我的订单
          </button>
          <button @click="router.push('/hotels')" class="rounded-md bg-gray-100 px-4 py-2 text-sm font-medium text-gray-900 transition-colors hover:bg-gray-300">
            继续浏览
          </button>
        </div>
      </div>
    </div>

    <!-- Back Link -->
    <button @click="router.back()" class="absolute left-4 top-4 inline-flex items-center text-white/80 transition-colors hover:text-white">
      <svg class="mr-1 h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M10 19l-7-7m0 0l7-7m-7 7h18" />
      </svg>
      返回
    </button>
  </main>
</template>

<style scoped>
@keyframes shine {
  0% { background-position: -200% 0; }
  100% { background-position: 200% 0; }
}
.animate-shine { animation: shine 2.8s ease-in-out infinite; }

@keyframes pulse-ring {
  0% { transform: scale(0.95); opacity: 0.6; }
  100% { transform: scale(1.3); opacity: 0; }
}
.animate-pulse-ring { animation: pulse-ring 1.5s ease-out infinite; }

@keyframes pop {
  0% { transform: scale(0); opacity: 0; }
  60% { transform: scale(1.1); opacity: 1; }
  100% { transform: scale(1); opacity: 1; }
}
.animate-pop { animation: pop 0.8s ease forwards; }

@keyframes explode {
  0% { transform: scale(0.2); opacity: 0.6; }
  100% { transform: scale(2.4); opacity: 0; }
}
.animate-explode { animation: explode 900ms ease-out forwards; }
</style>