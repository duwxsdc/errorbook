<script setup>
import { useRoute } from 'vue-router'
import { LayoutGrid, Camera, BookOpen, BarChart3, RotateCw } from 'lucide-vue-next'

const route = useRoute()

// 5 项导航，中间"记录"为主按钮凸起
const navItems = [
  { icon: LayoutGrid, label: '概览', path: '/' },
  { icon: BookOpen, label: '库', path: '/library' },
  { icon: Camera, label: '记录', path: '/upload', primary: true },
  { icon: RotateCw, label: '复习', path: '/review' },
  { icon: BarChart3, label: '分析', path: '/stats' },
]
</script>

<template>
  <nav class="fixed bottom-0 left-0 right-0 glass border-t border-slate-100/50 px-8 py-3 flex justify-between items-center z-50 pb-safe">
    <router-link
      v-for="item in navItems"
      :key="item.path"
      :to="item.path"
      class="flex flex-col items-center gap-1.5 transition-all duration-300"
      :class="
        item.primary
          ? 'bg-slate-900 p-3 rounded-2xl -mt-12 shadow-xl shadow-slate-200 text-white active:scale-95'
          : route.path === item.path
            ? 'text-blue-600 scale-110'
            : 'text-slate-400'
      "
    >
      <component :is="item.icon" :size="item.primary ? 24 : 20" :stroke-width="item.primary ? 2.5 : 2" />
      <span v-if="!item.primary" class="text-[10px] font-semibold tracking-wide uppercase">{{ item.label }}</span>
    </router-link>
  </nav>
</template>
