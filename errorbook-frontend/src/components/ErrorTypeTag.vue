<script setup>
import { computed } from 'vue'
import { Calculator, HelpCircle, Search, FileText } from 'lucide-vue-next'

// 错误类型标签（1:1 复刻原型 CommonComponents.ErrorTypeTag）
// 每种错误搭配专属小图标
const props = defineProps({
  type: { type: String, default: '粗心计算' },
})

const configs = {
  粗心计算: { icon: Calculator, bg: 'bg-slate-100', text: 'text-slate-500' },
  概念不清: { icon: HelpCircle, bg: 'bg-slate-100', text: 'text-slate-500' },
  审题失误: { icon: Search, bg: 'bg-slate-100', text: 'text-slate-500' },
  思路缺失: { icon: FileText, bg: 'bg-slate-100', text: 'text-slate-500' },
}

const cfg = computed(() => configs[props.type] || configs.粗心计算)
</script>

<template>
  <div
    class="flex items-center gap-1 px-2 py-0.5 rounded-lg"
    :class="[cfg.bg, cfg.text]"
  >
    <component :is="cfg.icon" :size="10" />
    <span class="text-[9px] font-bold">{{ type }}</span>
  </div>
</template>
