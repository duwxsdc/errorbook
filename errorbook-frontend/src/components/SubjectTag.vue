<script setup>
import { computed } from 'vue'
import { Book, Calculator, Type, Hash } from 'lucide-vue-next'

// 学科标签（1:1 复刻原型 CommonComponents.SubjectTag）
// 数学浅蓝 / 语文浅红 / 英语浅绿 / 科学琥珀，各配小图标
const props = defineProps({
  subject: { type: String, default: '数学' },
})

const configs = {
  数学: { bg: 'bg-blue-50', text: 'text-blue-600', icon: Calculator, label: '数学' },
  语文: { bg: 'bg-rose-50', text: 'text-rose-600', icon: Book, label: '语文' },
  英语: { bg: 'bg-emerald-50', text: 'text-emerald-600', icon: Type, label: '英语' },
  科学: { bg: 'bg-amber-50', text: 'text-amber-600', icon: Hash, label: '科学' },
}

const cfg = computed(() => configs[props.subject] || configs.数学)
</script>

<template>
  <div
    class="flex items-center gap-1 px-2 py-0.5 rounded-lg"
    :class="[cfg.bg, cfg.text]"
  >
    <component :is="cfg.icon" :size="10" />
    <span class="text-[9px] font-black tracking-tighter">{{ cfg.label }}</span>
  </div>
</template>
