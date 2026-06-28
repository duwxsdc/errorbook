<script setup>
import { ref } from 'vue'

// 图片兜底：加载失败展示占位图（对应原型 figma/ImageWithFallback.tsx）
defineProps({
  src: { type: String, default: '' },
  alt: { type: String, default: '' },
})

// 内置错误占位 SVG（与原型一致）
const ERROR_IMG_SRC =
  'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iODgiIGhlaWdodD0iODgiIHhtbG5zPSJodHRwOi8vd3d3LnczLm9yZy8yMDAwL3N2ZyIgc3Ryb2tlPSIjMDAwIiBzdHJva2UtbGluZWpvaW49InJvdW5kIiBvcGFjaXR5PSIuMyIgZmlsbD0ibm9uZSIgc3Ryb2tlLXdpZHRoPSIzLjciPjxyZWN0IHg9IjE2IiB5PSIxNiIgd2lkdGg9IjU2IiBoZWlnaHQ9IjU2IiByeD0iNiIvPjxwYXRoIGQ9Im0xNiA1OCAxNi0xOCAzMiAzMiIvPjxjaXJjbGUgY3g9IjUzIiBjeT0iMzUiIHI9IjciLz48L3N2Zz4K'

const didError = ref(false)

function onError() {
  didError.value = true
}
</script>

<template>
  <img
    v-if="!didError"
    :src="src"
    :alt="alt"
    @error="onError"
  />
  <div
    v-else
    class="inline-block bg-gray-100 text-center align-middle flex items-center justify-center w-full h-full"
  >
    <img :src="ERROR_IMG_SRC" alt="Error loading image" class="opacity-30" />
  </div>
</template>
