<script setup lang="ts">
import { ref } from 'vue'
import { Github, MessageCircle, WalletMinimal } from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
// 引入刚刚创建的 Underline 组件
import Underline from './Underline.vue'

// 定义组件的 props
defineProps<{
  title?: string
  subtitle?: string
  cta?: string
  altText?: string
  registerExtras?: boolean
}>()

// 定义组件可以触发的事件
const emit = defineEmits(['changeMode'])

// 表单的内部状态
const loading = ref(false)
const error = ref<string | null>(null)
const shake = ref(false)

// 提交表单的逻辑
const onSubmit = () => {
  error.value = null
  loading.value = true
  // 模拟网络请求和验证
  setTimeout(() => {
    loading.value = false
    error.value = "账号或密码错误"
    shake.value = true
    setTimeout(() => {
      shake.value = false
    }, 350)
  }, 900)
}
</script>

<template>
  <div class="relative z-0 flex h-full w-full flex-col items-center justify-center p-8 text-white">
    <!-- 背景光效 -->
    <div class="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_30%_20%,rgba(22,93,255,0.12)_0,rgba(0,0,0,0)_50%),radial-gradient(circle_at_80%_0%,rgba(123,60,255,0.12)_0,rgba(0,0,0,0)_50%)]" />
    
    <div class="w-full max-w-md">
      <h1 class="text-2xl font-semibold tracking-wide">{{ title }}</h1>
      <p class="mt-1 text-white/70">{{ subtitle }}</p>

      <form 
        :class="['mt-8 space-y-6', { 'animate-[shake_0.35s_ease]': shake }]" 
        @submit.prevent="onSubmit"
      >
        <div class="space-y-4">
          <!-- 注册时的额外输入框 -->
          <div v-if="registerExtras" class="group relative">
            <Label for="name" class="text-white/80">昵称</Label>
            <Input
              id="name"
              placeholder="请输入你的昵称"
              class="auth-input"
            />
            <Underline :ok="true" />
          </div>
          
          <!-- 邮箱输入框 -->
          <div class="group relative">
            <Label for="email" class="text-white/80">邮箱</Label>
            <Input
              id="email"
              type="email"
              placeholder="you@example.com"
              class="auth-input"
            />
            <Underline :ok="true" />
          </div>

          <!-- 密码输入框 -->
          <div class="group relative">
            <Label for="password" class="text-white/80">密码</Label>
            <Input
              id="password"
              type="password"
              placeholder="••••••••"
              class="auth-input"
            />
            <Underline :error="!!error" />
          </div>
        </div>

        <!-- 提交按钮 -->
        <Button type="submit" class="w-full aurora-btn h-11 text-base">
          <span v-if="loading" class="inline-flex items-center gap-2">
            <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/20 border-t-white" />
            正在{{ cta }}...
          </span>
          <span v-else>{{ cta }}</span>
        </Button>
        <p v-if="error" class="text-sm text-red-300">{{ error }}</p>

        <!-- 第三方登录 -->
        <div class="mt-1 text-center text-white/70 text-sm">或使用快捷登录</div>
        <div class="flex items-center justify-center gap-4">
          <button type="button" class="social-btn hover:rotate-12" title="微信登录">
            <MessageCircle class="h-5 w-5 text-[#07C160]" />
          </button>
          <button type="button" class="social-btn hover:-rotate-12" title="支付宝登录">
            <WalletMinimal class="h-5 w-5 text-[#1677FF]" />
          </button>
          <button type="button" class="social-btn hover:rotate-6" title="GitHub 登录">
            <Github class="h-5 w-5" />
          </button>
        </div>

        <!-- 切换模式按钮 -->
        <div class="mt-4 text-center">
          <button
            type="button"
            class="text-sm text-white/80 underline-offset-4 hover:underline"
            @click="emit('changeMode')"
          >
            {{ altText }}
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
/* 表单输入框的样式 */
.auth-input {
  background: transparent;
  border: none;
  border-radius: 0.5rem;
  color: #fff;
  outline: none;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.12);
  transition: box-shadow 200ms ease;
}
.auth-input::placeholder {
  color: rgba(255, 255, 255, 0.5);
}
.auth-input:focus {
  box-shadow: inset 0 0 0 1px rgba(255, 215, 0, 0.5), 0 0 0 3px rgba(255, 215, 0, 0.15);
}

/* 第三方登录按钮的通用样式 */
.social-btn {
  @apply flex h-10 w-10 items-center justify-center rounded-full bg-white/10 text-white transition-all hover:bg-white/15;
}
</style>