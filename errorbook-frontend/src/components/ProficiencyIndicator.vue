<script setup>
import { computed } from 'vue'

// 熟练度侧边条（1:1 复刻原型 CommonComponents.ProficiencyIndicator 的 bar 部分）
// 用法：在卡片容器（relative）内放此组件，会绝对定位贴左侧
// 未掌握红 / 已复习黄 / 已完全掌握绿 / 反复错题紫
const props = defineProps({
  level: { type: String, default: '未掌握' },
})

const configs = {
  未掌握: 'bg-rose-500',
  已复习: 'bg-amber-400',
  已完全掌握: 'bg-emerald-500',
  反复错题: 'bg-purple-500',
}

const colorClass = computed(() => configs[props.level] || configs.未掌握)
</script>

<template>
  <div
    class="w-1 h-full absolute left-0 top-0 bottom-0 rounded-l-[32px]"
    :class="colorClass"
  ></div>
</template>
