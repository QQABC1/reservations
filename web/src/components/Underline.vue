<script setup lang="ts">
// 使用 defineProps 定义组件接收的属性
defineProps<{
  error?: boolean
  ok?: boolean
}>()
</script>

<template>
  <!-- Vue 3 允许多个根元素，所以可以直接写 span -->
  <span
    aria-hidden="true"
    class="pointer-events-none absolute -bottom-2 left-0 h-[2px] w-full origin-left scale-x-0 bg-gradient-to-r from-[#FFD700] via-[#FFD700] to-transparent opacity-80 transition-transform duration-300 group-focus-within:scale-x-100"
  />
  <span
    aria-hidden="true"
    :class="[
      'pointer-events-none absolute -bottom-2 left-0 h-[2px] w-full origin-left bg-red-400 opacity-0 transition-all duration-300',
      { 'opacity-100 animate-[shake_0.35s_ease]': error }
    ]"
  />
  <span
    aria-hidden="true"
    :class="[
      'pointer-events-none absolute -bottom-2 right-auto left-0 h-[2px] w-6 rounded-full bg-emerald-400 opacity-0 transition-opacity duration-300',
      { 'group-focus-within:opacity-100': ok }
    ]"
  />
</template>