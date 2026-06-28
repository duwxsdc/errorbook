<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ChevronLeft } from 'lucide-vue-next'
import { useConfigStore } from '../stores/config'

// 全局返回组件（1:1 复刻原型 CommonComponents.GlobalBack）
// 顶部：← 返回 + 标题；下方：名言窄条（受全局开关控制）
const props = defineProps({
  title: { type: String, default: '' },
})

const router = useRouter()
const config = useConfigStore()

// 名言展示受全局 showMotto 开关控制
const showMotto = computed(() => config.showMotto)
const mottoText = computed(() => config.currentMotto)
const mottoFontClass = computed(() => config.mottoFontClass)
const mottoAlignClass = computed(() => config.mottoAlignClass)

function goBack() {
  // 优先 history.back()，无历史则跳首页
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/')
  }
}
</script>

<template>
  <div class="sticky top-0 z-[60] bg-white/95 backdrop-blur-md border-b border-slate-50">
    <div class="flex items-center gap-2 py-3 px-4">
      <button
        class="flex items-center gap-1 active:scale-95 transition-all text-slate-900"
        @click="goBack"
      >
        <ChevronLeft :size="22" :stroke-width="2.5" />
        <span class="text-[13px] font-bold text-slate-500">返回</span>
      </button>
      <div class="h-4 w-px bg-slate-100 mx-2"></div>
      <span class="text-sm font-black text-slate-900 tracking-tight">{{ title }}</span>
    </div>
    <div
      v-if="showMotto && mottoText"
      class="bg-slate-50/80 px-4 py-1.5 border-t border-slate-50/50"
    >
      <p
        class="font-medium text-slate-400 italic tracking-tight"
        :class="[mottoFontClass, mottoAlignClass]"
      >
        {{ mottoText }}
      </p>
    </div>
  </div>
</template>
