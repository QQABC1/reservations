<script setup lang="ts">
import { ref, computed } from 'vue';
import { Mountain, LogIn, UserPlus, MessageCircle, WalletMinimal, Github } from 'lucide-vue-next';
import axios from 'axios'; // 引入 axios 用于 API 请求
import router from '@/router';

// --- 现有状态 ---
const mode = ref<'login' | 'register'>('login');

// --- 新增状态：用于表单数据绑定和加载状态 ---
const name = ref('');
const email = ref('');
const password = ref('');
const isLoading = ref(false); // 用于在请求期间禁用按钮

// --- 现有计算属性 ---
const formTitle = computed(() => mode.value === 'login' ? '欢迎回来' : '创建账户');
const formSubtitle = computed(() => mode.value === 'login' ? '以沉浸式体验, 开启下一段旅程' : '探索城市天际线与星空之下的住处');
const ctaText = computed(() => mode.value === 'login' ? '登录' : '注册');

// --- 新增方法：处理表单提交 ---
async function handleSubmit() {
  // 前端验证：密码长度
  if (password.value.length < 6) {
    alert('密码长度至少为6位！');
    return; // 不发起请求
  }

  isLoading.value = true; // 开始请求，设置加载状态

  try {
    if (mode.value === 'register') {
      // --- 注册逻辑 ---
      const response = await axios.post('/api/auth/register', {
        name: name.value,
        email: email.value,
        password: password.value,
      });

      if (response.data && response.data.code === 200) {
        alert('注册成功！欢迎你，' + response.data.data.name + '！现在就去登录吧。');
        // 注册成功后清空表单并切换到登录模式
        name.value = '';
        password.value = ''; // 邮箱不清空，方便用户直接登录
        mode.value = 'login';
      } else {
        // 处理后端返回的业务错误
        alert('注册失败: ' + response.data.message);
      }
      
    } else {
      // --- 登录逻辑 ---
      const response = await axios.post('/api/auth/login', {
        email: email.value,
        password: password.value,
      });

      if (response.data && response.data.code === 200) {
        // 登录成功后，实际应用中会保存 token 并跳转页面
        // 从 response.data.data 中解构出 token 和 user
        const { token, user } = response.data.data;
        localStorage.setItem('authToken', token);
        // 同时可以存储用户信息（可选）
        localStorage.setItem('userInfo', JSON.stringify(user));
        router.push('/hotels'); 
      } else {
        alert('登录失败: ' + response.data.message);
      }
    }
  } catch (error: any) {
    // 处理网络错误或服务器端返回的 HTTP 错误状态码
    if (error.response && error.response.data) {
      // 优先显示后端返回的明确错误信息
      const errorMessage = error.response.data.message || error.response.data.error || '未知错误';
      alert(`请求失败: ${errorMessage}`);
    } else {
      alert(`请求出错: ${error.message}`);
    }
  } finally {
    isLoading.value = false; // 请求结束，取消加载状态
  }
}

</script>

<template>
  <!-- 页面主容器，设置深色背景 -->
  <main class="min-h-screen w-full bg-slate-800 font-sans text-slate-300">
    
    <!-- 顶部导航栏 -->
    <header class="sticky top-0 z-50 bg-slate-900/60 backdrop-blur-lg border-b border-white/10">
      <div class="mx-auto flex h-16 max-w-7xl items-center justify-between px-6">
        <router-link 
        to="/hotels" 
        class="flex items-center gap-2.5 text-slate-100 hover:text-white transition-colors"
        >
            <Mountain class="h-6 w-6 text-amber-400" />
            <span class="text-lg font-bold tracking-wide">Aurora Hotels</span>
        </router-link>
        <!-- 导航链接和操作按钮 -->
        <nav class="flex items-center gap-4">
        <router-link to="/hotels" class="hidden md:inline-block text-sm font-medium text-slate-400 hover:text-slate-100 transition-colors">浏览酒店</router-link>
          <a href="/account" class="hidden md:inline-block text-sm font-medium text-slate-400 hover:text-slate-100 transition-colors">个人中心</a>
          <div class="flex items-center gap-2 pl-2">
            <button class="flex items-center justify-center h-9 px-4 rounded-md text-sm font-medium bg-white/10 text-slate-200 hover:bg-white/20 transition-colors" @click="mode = 'login'">
              <LogIn class="mr-2 h-4 w-4" />
              登录
            </button>
            <button class="flex items-center justify-center h-9 px-5 rounded-md text-sm font-bold bg-slate-50 text-slate-900 hover:bg-slate-200 transition-colors" @click="mode = 'register'">
              <UserPlus class="mr-2 h-4 w-4" />
              注册
            </button>
          </div>
        </nav>
      </div>
    </header>

    <!-- 中心表单区域 -->
    <section class="flex items-center justify-center py-12 px-4 sm:py-24">
      <!-- 表单卡片 -->
      <div class="relative w-full max-w-lg rounded-2xl bg-slate-700/40 border border-white/10 shadow-2xl shadow-black/40 p-8 sm:p-12">
        <!-- 卡片上的装饰性线条 -->
        <div class="absolute -top-px left-20 right-1/4 h-px bg-gradient-to-r from-sky-300/0 via-sky-300/70 to-sky-300/0"></div>
        <div class="absolute -bottom-px left-1/4 right-20 h-px bg-gradient-to-r from-blue-400/0 via-blue-400 to-blue-400/0"></div>

        <div class="w-full">
          <h1 class="text-3xl font-bold text-slate-50">{{ formTitle }}</h1>
          <p class="mt-2 text-slate-400">{{ formSubtitle }}</p>

          <!-- 改动点：绑定 submit 事件，并阻止默认行为 -->
          <form class="mt-8 space-y-6" @submit.prevent="handleSubmit">
            <div class="space-y-5">
              <!-- 注册模式下的昵称输入框 -->
              <div v-if="mode === 'register'" class="space-y-2">
                <label for="name" class="text-sm font-medium">昵称</label>
                <!-- 改动点：使用 v-model 绑定数据 -->
                <input v-model="name" id="name" type="text" placeholder="请输入你的昵称" required class="h-11 w-full rounded-lg border border-white/20 bg-white/5 px-4 text-slate-200 placeholder:text-slate-500 focus:border-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-600/50 transition-all" />
              </div>
              
              <div class="space-y-2">
                <label for="email" class="text-sm font-medium">邮箱</label>
                <input v-model="email" id="email" type="email" placeholder="you@example.com" required class="h-11 w-full rounded-lg border border-white/20 bg-white/5 px-4 text-slate-200 placeholder:text-slate-500 focus:border-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-600/50 transition-all" />
              </div>

              <div class="space-y-2">
                <label for="password" class="text-sm font-medium">密码</label>
                <input v-model="password" id="password" type="password" placeholder="••••••••" required class="h-11 w-full rounded-lg border border-white/20 bg-white/5 px-4 text-slate-200 placeholder:text-slate-500 focus:border-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-600/50 transition-all" />
              </div>
            </div>

            <!-- 改动点：禁用按钮当 isLoading 为 true 时 -->
            <button type="submit" :disabled="isLoading" class="w-full h-11 rounded-lg bg-slate-900 text-slate-50 hover:bg-slate-800 text-base font-bold transition-colors disabled:opacity-50 disabled:cursor-not-allowed">
              <span v-if="isLoading">处理中...</span>
              <span v-else>{{ ctaText }}</span>
            </button>

            <!-- “或使用快捷登录” 分隔线 -->
            <div class="relative mt-6">
              <div class="absolute inset-0 flex items-center">
                <div class="w-full border-t border-slate-600" />
              </div>
              <div class="relative flex justify-center text-sm">
                <span class="bg-slate-700/60 px-2 text-slate-400 backdrop-blur-sm">或使用快捷登录</span>
              </div>
            </div>

            <!-- 第三方登录图标 -->
            <div class="flex items-center justify-center gap-4 pt-2">
              <button type="button" class="flex h-12 w-12 items-center justify-center rounded-full border border-white/20 bg-white/10 transition-colors hover:bg-white/20 hover:border-white/30">
                <MessageCircle class="h-5 w-5 text-green-400" />
              </button>
              <button type="button" class="flex h-12 w-12 items-center justify-center rounded-full border border-white/20 bg-white/10 transition-colors hover:bg-white/20 hover:border-white/30">
                <WalletMinimal class="h-5 w-5 text-blue-400" />
              </button>
              <button type="button" class="flex h-12 w-12 items-center justify-center rounded-full border border-white/20 bg-white/10 transition-colors hover:bg-white/20 hover:border-white/30">
                <Github class="h-5 w-5 text-slate-400" />
              </button>
            </div>

            <!-- 切换登录/注册模式 -->
            <div class="mt-6 text-center text-sm">
              <template v-if="mode === 'login'">
                <span class="text-slate-400">没有账号？</span>
                <button type="button" class="font-semibold text-slate-200 hover:text-white" @click="mode = 'register'">
                  去注册
                </button>
              </template>
              <template v-else>
                <span class="text-slate-400">已有账号？</span>
                <button type="button" class="font-semibold text-slate-200 hover:text-white" @click="mode = 'login'">
                  去登录
                </button>
              </template>
            </div>
          </form>
        </div>
      </div>
    </section>
  </main>
</template>