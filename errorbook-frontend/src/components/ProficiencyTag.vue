<script setup>
import { computed } from 'vue'
import { AlertCircle, Clock, CheckCircle2, RefreshCw } from 'lucide-vue-next'

// 熟练度文字标识（1:1 复刻原型 CommonComponents.ProficiencyIndicator 的 tag 部分）
// 与 ProficiencyIndicator.vue 配套使用：前者画左侧彩色条，本组件展示文字+图标
const props = defineProps({
  level: { type: String, default: '未掌握' },
})

const configs = {
  未掌握: { icon: AlertCircle, text: 'text-rose-500', label: '未掌握' },
  已复习: { icon: Clock, text: 'text-amber-500', label: '已复习' },
  已完全掌握: { icon: CheckCircle2, text: 'text-emerald-600', label: '已完全掌握' },
  反复错题: { icon: RefreshCw, text: 'text-purple-600', label: '反复错题' },
}

const cfg = computed(() => configs[props.level] || configs.未掌握)
</script>

<template>
  <div class="flex items-center gap-1" :class="cfg.text">
    <component :is="cfg.icon" :size="10" />
    <span class="text-[9px] font-black tracking-tighter">{{ cfg.label }}</span>
  </div>
</template>
