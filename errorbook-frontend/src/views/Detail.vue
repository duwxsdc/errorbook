<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import {
  ChevronLeft,
  MoreHorizontal,
  Sparkles,
  AlertCircle,
  Share2,
  Printer,
  Bookmark,
} from 'lucide-vue-next'
import { getQuestion, updateStatus, exportPdf } from '../api/question'
import { downloadBlob } from '../utils/request'
import EmptyState from '../components/EmptyState.vue'
import ImageWithFallback from '../components/ImageWithFallback.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const detail = ref(null)
// 当前选中状态码（UNMASTERED/REVIEWING/MASTERED/REPEAT）
const currentStatus = ref('UNMASTERED')

// 底部 3 个状态按钮（与原型一致：未掌握 / 巩固中 / 已精通）
const statusButtons = [
  { label: '未掌握', code: 'UNMASTERED' },
  { label: '巩固中', code: 'REVIEWING' },
  { label: '已精通', code: 'MASTERED' },
]

// Case ID：补零 4 位
const caseId = computed(() => String(route.params.id || '').padStart(4, '0'))

// 学科 · 错误类型 标签
const subjectTag = computed(() => {
  if (!detail.value) return ''
  const sub = detail.value.subject || ''
  const et = detail.value.errorType || ''
  return et ? `${sub} · ${et}` : sub
})

// 录入日期格式 yyyy-MM-dd → yyyy.MM.dd
const errorTimeText = computed(() => {
  const t = detail.value?.errorTime
  if (!t) return ''
  return String(t).replace(/-/g, '.')
})

// AI 分析对象
const analysis = computed(() => detail.value?.analysis || null)

// 解题步骤数组（兜底空数组）
const solveSteps = computed(() => analysis.value?.solveSteps || [])

// 步骤序号补零
function stepNo(i) {
  return String(i + 1).padStart(2, '0')
}

// 步骤圆点样式：最后一步蓝色，第一步深色，其余浅灰
function dotClass(i, last) {
  if (i === last) return 'bg-blue-600 border-white shadow-lg shadow-blue-200'
  if (i === 0) return 'bg-slate-900 border-white'
  return 'bg-slate-300 border-white'
}

async function loadDetail() {
  loading.value = true
  try {
    const data = await getQuestion(route.params.id)
    detail.value = data
    if (data?.statusCode) currentStatus.value = data.statusCode
  } finally {
    loading.value = false
  }
}

// 切换状态
async function handleStatus(code) {
  if (currentStatus.value === code) return
  currentStatus.value = code
  try {
    await updateStatus(route.params.id, code)
    if (detail.value) detail.value.statusCode = code
    showToast('状态已更新')
  } catch (e) {
    // 失败回滚
    if (detail.value) currentStatus.value = detail.value.statusCode || 'UNMASTERED'
  }
}

// 导出 PDF
async function handleExport() {
  try {
    const blob = await exportPdf(route.params.id)
    downloadBlob(blob, `error-question-${route.params.id}.pdf`)
    showToast('PDF 导出成功')
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

// 顶部按钮占位交互（与原型保持图标一致，未实现具体业务）
function noop() {}

onMounted(loadDetail)
</script>

<template>
  <div class="min-h-screen bg-white pb-32">
    <header class="px-6 py-4 flex items-center justify-between sticky top-0 glass z-30 border-b border-slate-100/50">
      <div class="flex items-center gap-4">
        <button class="p-2 -ml-2 hover:bg-slate-50 rounded-full transition-colors" @click="router.back()">
          <ChevronLeft :size="24" class="text-slate-900" />
        </button>
        <div class="h-4 w-px bg-slate-200"></div>
        <div>
          <h1 class="text-sm font-black text-slate-900 tracking-tight uppercase">分析报告</h1>
          <p class="text-[10px] text-slate-400 font-bold uppercase tracking-widest">Case ID: #{{ caseId }}</p>
        </div>
      </div>
      <div class="flex items-center gap-1">
        <button class="p-2 text-slate-400 hover:text-slate-900 transition-colors" @click="noop"><Bookmark :size="20" /></button>
        <button class="p-2 text-slate-400 hover:text-slate-900 transition-colors" @click="noop"><Share2 :size="20" /></button>
        <button class="p-2 text-slate-400 hover:text-slate-900 transition-colors" @click="noop"><MoreHorizontal :size="20" /></button>
      </div>
    </header>

    <div v-if="loading" class="flex justify-center py-20">
      <van-loading type="spinner" color="#3b82f6" />
    </div>

    <EmptyState v-else-if="!detail" description="错题不存在或已删除" />

    <div v-else class="max-w-xl mx-auto px-6 py-8 space-y-10">
      <!-- Document Header Info -->
      <div class="flex justify-between items-end border-b border-slate-100 pb-6">
        <div class="space-y-2">
          <span class="bg-slate-900 text-white text-[10px] font-black px-2 py-1 rounded tracking-widest uppercase">{{ subjectTag }}</span>
          <h2 class="text-xl font-black text-slate-900 tracking-tight">{{ detail.title }}</h2>
        </div>
        <p v-if="errorTimeText" class="text-[11px] font-bold text-slate-400 uppercase tracking-tighter">录入于 {{ errorTimeText }}</p>
      </div>

      <!-- Visual Evidence -->
      <section class="space-y-4">
        <h3 class="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none">原始图像记录</h3>
        <div class="group relative rounded-[32px] overflow-hidden border border-slate-100 shadow-sm bg-slate-50">
          <ImageWithFallback
            :src="detail.imageUrl"
            alt="handwritten"
            class="w-full h-64 object-cover opacity-90 transition-transform duration-700 group-hover:scale-105"
          />
          <div class="absolute inset-0 bg-gradient-to-t from-slate-900/40 to-transparent"></div>
          <div class="absolute bottom-6 left-6 text-white">
            <p class="text-[10px] font-bold uppercase tracking-widest opacity-80">OCR 识别文本</p>
            <p class="text-sm font-medium leading-relaxed mt-1 max-w-sm">
              {{ detail.ocrText || '（暂无 OCR 文本）' }}
            </p>
          </div>
        </div>
      </section>

      <!-- Intelligent Insights -->
      <section class="space-y-6">
        <div class="flex items-center gap-3">
          <div class="w-8 h-8 rounded-xl bg-blue-600 text-white flex items-center justify-center shadow-lg shadow-blue-200">
            <Sparkles :size="16" />
          </div>
          <h3 class="text-[11px] font-black text-slate-400 uppercase tracking-widest">智能诊断结果</h3>
        </div>

        <div class="space-y-8 pl-1">
          <div class="grid grid-cols-2 gap-4">
            <div class="p-5 bg-slate-50 rounded-[24px] border border-slate-100">
              <p class="text-[10px] font-black text-slate-400 uppercase tracking-widest mb-3">知识图谱定位</p>
              <p class="text-[13px] font-bold text-slate-800 leading-snug italic">
                {{ analysis?.knowledge || '（暂无知识点定位）' }}
              </p>
            </div>
            <div class="p-5 bg-rose-50/50 rounded-[24px] border border-rose-100/50">
              <p class="text-[10px] font-black text-rose-400 uppercase tracking-widest mb-3">关键错误根源</p>
              <div class="flex gap-2">
                <AlertCircle :size="14" class="text-rose-500 shrink-0 mt-0.5" />
                <p class="text-[12px] font-bold text-rose-800 leading-snug tracking-tight">
                  {{ analysis?.errorRootCause || '（暂无错误根源）' }}
                </p>
              </div>
            </div>
          </div>

          <!-- 解析步骤 timeline -->
          <div
            v-if="solveSteps.length"
            class="relative pl-8 space-y-8 before:absolute before:left-3 before:top-2 before:bottom-2 before:w-px before:bg-slate-100"
          >
            <div v-for="(step, i) in solveSteps" :key="i" class="relative">
              <div
                class="absolute -left-[25px] top-1 w-2.5 h-2.5 rounded-full border-4 border-white"
                :class="dotClass(i, solveSteps.length - 1)"
              ></div>
              <p
                class="text-[10px] font-black uppercase tracking-widest mb-2"
                :class="i === solveSteps.length - 1 ? 'text-blue-600' : 'text-slate-400'"
              >
                解析步骤 {{ stepNo(i) }}<template v-if="i === solveSteps.length - 1"> (终值)</template>
              </p>
              <p
                :class="i === solveSteps.length - 1 ? 'text-base font-black text-slate-900 tracking-tighter' : 'text-sm font-bold text-slate-700 tracking-tight'"
              >
                {{ step }}
              </p>
            </div>
          </div>
        </div>
      </section>

      <!-- Actionable Feedback -->
      <section class="bg-slate-900 rounded-[32px] p-8 text-white relative overflow-hidden">
        <div class="relative z-10 space-y-4">
          <h3 class="text-[11px] font-black text-slate-400 uppercase tracking-widest leading-none">系统建议</h3>
          <p class="text-lg font-bold leading-relaxed tracking-tight">
            {{ analysis?.tip || '（暂无系统建议）' }}
          </p>
        </div>
        <Sparkles :size="120" class="absolute -right-10 -bottom-10 text-white/5 rotate-12" />
      </section>
    </div>

    <!-- Modern Control Bar -->
    <footer v-if="!loading && detail" class="fixed bottom-0 left-0 right-0 max-w-xl mx-auto p-6 flex justify-center z-40">
      <div class="bg-white/80 backdrop-blur-xl border border-slate-200/50 p-2 rounded-[28px] shadow-2xl flex items-center gap-2 w-full">
        <div class="flex-1 flex gap-1 px-2">
          <button
            v-for="s in statusButtons"
            :key="s.code"
            class="flex-1 py-3 rounded-[20px] text-[10px] font-black uppercase tracking-widest transition-all"
            :class="currentStatus === s.code ? 'bg-slate-900 text-white shadow-lg shadow-slate-200 scale-105' : 'text-slate-400 hover:text-slate-600'"
            @click="handleStatus(s.code)"
          >
            {{ s.label }}
          </button>
        </div>
        <div class="w-px h-10 bg-slate-100 mx-1"></div>
        <button
          class="w-14 h-14 rounded-[22px] bg-blue-600 text-white flex items-center justify-center shadow-lg shadow-blue-200 hover:scale-110 active:scale-95 transition-all"
          @click="handleExport"
        >
          <Printer :size="20" :stroke-width="2.5" />
        </button>
      </div>
    </footer>
  </div>
</template>
