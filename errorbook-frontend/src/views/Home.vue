<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import {
  Camera,
  RefreshCw,
  BookMarked,
  ChevronRight,
  ArrowUpRight,
  UserCircle2,
} from 'lucide-vue-next'
import { getSummary, getRecentActivities } from '../api/home'
import { useConfigStore } from '../stores/config'
import EmptyState from '../components/EmptyState.vue'
import ImageWithFallback from '../components/ImageWithFallback.vue'
import GlobalBack from '../components/GlobalBack.vue'
import SubjectTag from '../components/SubjectTag.vue'
import ProficiencyIndicator from '../components/ProficiencyIndicator.vue'
import ProficiencyTag from '../components/ProficiencyTag.vue'

const router = useRouter()
const config = useConfigStore()

const loading = ref(true)
const summary = ref({
  todayDate: '',
  weekday: '',
  todayNewCount: 0,
  pendingReviewCount: 0,
  masteredCount: 0,
})
const activities = ref([])

// 本地日期兜底（后端未返回时使用）
const today = new Date().toLocaleDateString('zh-CN', { month: '2-digit', day: '2-digit' })
const weekday = new Date().toLocaleDateString('zh-CN', { weekday: 'long' })

// 今日新增补零为两位数（与原型 05 一致）
const todayNewPadded = computed(() => String(summary.value.todayNewCount ?? 0).padStart(2, '0'))

// 完整时间格式化：年-月-日 时:分:秒
function formatTime(t) {
  if (!t) return ''
  // 兼容 "2026-06-28 14:30:05"、"2026-06-28T19:56:28" 与 ISO
  const normalized = String(t).replace(/-/g, '/').replace('T', ' ')
  const d = new Date(normalized)
  if (isNaN(d.getTime())) return t
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

// 状态码转中文标签
function levelLabel(code) {
  return (
    {
      UNMASTERED: '未掌握',
      REVIEWING: '已复习',
      MASTERED: '已完全掌握',
      REPEAT: '反复错题',
    }[code] || '未掌握'
  )
}

async function loadData() {
  loading.value = true
  try {
    const [s, list] = await Promise.all([getSummary(), getRecentActivities()])
    if (s) Object.assign(summary.value, s)
    activities.value = Array.isArray(list) ? list.slice(0, 3) : []
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <div class="bg-slate-50/50 min-h-screen">
    <!-- 顶部返回栏 + 名言区域 -->
    <GlobalBack title="学习大厅" />

    <div class="p-6 space-y-8">
      <!-- 头部学生信息 -->
      <header class="flex justify-between items-start">
        <div class="space-y-1">
          <p class="text-[11px] font-bold text-slate-400 tracking-widest leading-none">小学智能错题本</p>
          <h2 class="text-2xl font-black text-slate-900 flex items-baseline gap-2">
            我的工作台
            <span class="text-sm font-medium text-slate-300">{{ summary.todayDate || today }} · {{ summary.weekday || weekday }}</span>
          </h2>
        </div>
        <div class="relative cursor-pointer active:scale-95 transition-transform" @click="router.push('/myspace')">
          <div class="w-12 h-12 rounded-2xl bg-white shadow-sm border border-slate-100 flex items-center justify-center p-0.5">
            <ImageWithFallback :src="config.avatar" class="w-full h-full rounded-[14px]" />
          </div>
          <div class="absolute -bottom-1 -right-1 w-4 h-4 bg-green-500 border-2 border-slate-50 rounded-full"></div>
        </div>
      </header>

      <div v-if="loading" class="flex justify-center py-10">
        <van-loading type="spinner" color="#3b82f6" />
      </div>

      <template v-else>
        <!-- 数据面板 -->
        <div class="grid grid-cols-6 gap-4">
          <div
            class="col-span-3 bg-slate-900 rounded-[32px] p-6 text-white relative overflow-hidden flex flex-col justify-between min-h-[160px] shadow-xl shadow-slate-200"
          >
            <div class="relative z-10">
              <p class="text-slate-400 text-[10px] font-bold tracking-wider mb-1">待复习任务</p>
              <h3 class="text-5xl font-black tracking-tighter">{{ summary.pendingReviewCount ?? 0 }}</h3>
            </div>
            <button
              class="relative z-10 w-fit px-4 py-2 bg-white/10 hover:bg-white/20 rounded-xl text-[10px] font-bold backdrop-blur-md transition-all flex items-center gap-2 border border-white/10"
              @click="router.push('/review')"
            >
              进入训练 <ArrowUpRight :size="14" />
            </button>
            <RefreshCw class="absolute -right-4 -bottom-4 text-white/5 w-32 h-32 rotate-12" />
          </div>

          <div class="col-span-3 space-y-4">
            <div class="bg-white rounded-[28px] p-5 border border-slate-100 shadow-sm flex flex-col justify-between min-h-[85px]">
              <p class="text-slate-400 text-[10px] font-bold tracking-wider">今日新增</p>
              <p class="text-2xl font-black text-slate-800 tracking-tight">{{ todayNewPadded }}</p>
            </div>
            <div class="bg-white rounded-[28px] p-5 border border-slate-100 shadow-sm flex flex-col justify-between min-h-[85px]">
              <p class="text-slate-400 text-[10px] font-bold tracking-wider">已掌握</p>
              <p class="text-2xl font-black text-blue-600 tracking-tight">{{ summary.masteredCount ?? 0 }}</p>
            </div>
          </div>
        </div>

        <!-- 功能面板 -->
        <section class="space-y-4">
          <h3 class="px-1 text-[11px] font-black text-slate-400 tracking-widest leading-none">功能面板</h3>
          <div class="grid grid-cols-2 gap-4">
            <button
              class="group bg-white border border-slate-100 hover:border-blue-200 p-6 rounded-[32px] flex flex-col gap-6 shadow-sm transition-all text-left active:scale-95"
              @click="router.push('/upload')"
            >
              <div class="w-12 h-12 rounded-2xl bg-slate-50 text-slate-900 flex items-center justify-center group-hover:bg-blue-600 group-hover:text-white transition-all duration-300">
                <Camera :size="24" />
              </div>
              <div>
                <p class="font-black text-slate-800 text-sm">快拍录入</p>
                <p class="text-[10px] text-slate-400 mt-0.5 leading-tight font-medium">视觉识别与自动归档</p>
              </div>
            </button>

            <button
              class="group bg-white border border-slate-100 hover:border-slate-300 p-6 rounded-[32px] flex flex-col gap-6 shadow-sm transition-all text-left active:scale-95"
              @click="router.push('/library')"
            >
              <div class="w-12 h-12 rounded-2xl bg-slate-50 text-slate-900 flex items-center justify-center group-hover:bg-slate-900 group-hover:text-white transition-all duration-300">
                <BookMarked :size="24" />
              </div>
              <div>
                <p class="font-black text-slate-800 text-sm">全部错题</p>
                <p class="text-[10px] text-slate-400 mt-0.5 leading-tight font-medium">多维筛选与批量管理</p>
              </div>
            </button>
          </div>
        </section>

        <!-- 最近记录 -->
        <section class="space-y-4">
          <div class="flex justify-between items-center px-1">
            <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none">最近记录</h3>
            <button class="text-blue-600 text-[10px] font-bold tracking-tight" @click="router.push('/library')">查看全部历史</button>
          </div>

          <div v-if="activities.length === 0" class="bg-white rounded-[32px] border border-slate-100/80 shadow-sm">
            <EmptyState description="暂无最近动态" />
          </div>

          <div v-else class="space-y-3">
            <div
              v-for="task in activities"
              :key="task.id"
              class="relative bg-white rounded-[32px] border border-slate-100 shadow-sm p-5 flex items-center justify-between group cursor-pointer active:bg-slate-50 transition-all"
              @click="router.push(`/detail/${task.id}`)"
            >
              <ProficiencyIndicator :level="levelLabel(task.statusCode)" />
              <div class="flex-1 pl-2">
                <div class="flex items-center gap-2 mb-2">
                  <SubjectTag :subject="task.subject" />
                  <ProficiencyTag :level="levelLabel(task.statusCode)" />
                </div>
                <h4 class="font-black text-slate-800 text-[13px] tracking-tight">{{ task.title }}</h4>
                <p class="text-[9px] font-bold text-slate-300 tracking-widest mt-1">记录于 {{ formatTime(task.createTime) }}</p>
              </div>
              <ChevronRight :size="16" class="text-slate-200 group-hover:text-slate-400 transition-all" />
            </div>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>
