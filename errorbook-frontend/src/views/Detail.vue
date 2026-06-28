<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { dadTip } from '../utils/dadTip'
import {
  Sparkles,
  AlertCircle,
  MessageCircleCode,
  ZoomIn,
  RefreshCw,
  Archive,
  Printer,
} from 'lucide-vue-next'
import { getQuestion, updateStatus, exportPdf, retryAnalyze, unarchiveQuestion } from '../api/question'
import { downloadBlob } from '../utils/request'
import { useConfigStore } from '../stores/config'
import EmptyState from '../components/EmptyState.vue'
import ImageWithFallback from '../components/ImageWithFallback.vue'
import GlobalBack from '../components/GlobalBack.vue'
import SubjectTag from '../components/SubjectTag.vue'
import ProficiencyIndicator from '../components/ProficiencyIndicator.vue'
import ProficiencyTag from '../components/ProficiencyTag.vue'
import ErrorTypeTag from '../components/ErrorTypeTag.vue'
import { cleanLatex } from '../utils/latexClean'

const route = useRoute()
const router = useRouter()
const config = useConfigStore()

const loading = ref(true)
const detail = ref(null)
const currentStatus = ref('UNMASTERED')
// 本地 AI 思考开关（受全局开关初始化）
const showThought = ref(false)

// 图片放大查看
const showImagePreview = ref(false)
const previewImageUrl = ref('')

function openImagePreview(url) {
  previewImageUrl.value = url
  showImagePreview.value = true
}

function closeImagePreview() {
  showImagePreview.value = false
}

// 状态按钮：未掌握 / 巩固中 / 已精通
const statusButtons = [
  { label: '未掌握', code: 'UNMASTERED' },
  { label: '巩固中', code: 'REVIEWING' },
  { label: '已精通', code: 'MASTERED' },
]

const caseId = computed(() => String(route.params.id || '').padStart(4, '0'))

// 状态码 → 中文熟练度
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

// 完整时间格式化：年.月.日 时:分:秒（与原型一致使用点分隔）
function formatTime(t) {
  if (!t) return ''
  const normalized = String(t).replace(/-/g, '/').replace('T', ' ')
  const d = new Date(normalized)
  if (isNaN(d.getTime())) return t
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}.${pad(d.getMonth() + 1)}.${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

const analysis = computed(() => detail.value?.analysis || null)

// OCR 文本：自动过滤 \textbf{} \section{} \item ```latex 等 LaTeX 冗余标记
const cleanedOcrText = computed(() => {
  const raw = detail.value?.ocrText || ''
  if (!raw) return '（暂无识别文本）'
  return cleanLatex(raw)
})

// 解析步骤数组
const solveSteps = computed(() => analysis.value?.solveSteps || [])

function stepNo(i) {
  return String(i + 1).padStart(2, '0')
}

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
    dadTip('状态已更新', { type: 'success' })
  } catch (e) {
    if (detail.value) currentStatus.value = detail.value.statusCode || 'UNMASTERED'
  }
}

// 导出 PDF
async function handleExport() {
  try {
    const blob = await exportPdf(route.params.id)
    downloadBlob(blob, `错题解析报告-${route.params.id}.pdf`)
    dadTip('导出成功', { type: 'success' })
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

// 删除按钮：归档条目置灰
const isArchived = computed(() => !!detail.value?.archived)

// 重试解析
async function handleRetryAnalyze() {
  try {
    await retryAnalyze(route.params.id)
    dadTip('解析已触发，请稍后刷新查看结果', { type: 'info' })
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

// 取消归档
async function handleUnarchive() {
  try {
    await unarchiveQuestion(route.params.id)
    dadTip('已取消归档', { type: 'success' })
    detail.value.archived = 0
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

onMounted(() => {
  loadDetail()
  // AI 思考开关初始值跟随全局配置
  showThought.value = config.showAiThought
})
</script>

<template>
  <div class="min-h-screen bg-white pb-32">
    <GlobalBack title="错题解析报告" />

    <div v-if="loading" class="flex justify-center py-20">
      <van-loading type="spinner" color="#3b82f6" />
    </div>

    <EmptyState v-else-if="!detail" description="错题不存在或已删除" />

    <div v-else class="max-w-xl mx-auto px-6 py-8 space-y-10">
      <!-- 顶部差异化信息区 -->
      <div class="relative p-6 bg-slate-50 rounded-[32px] border border-slate-100 overflow-hidden">
        <ProficiencyIndicator :level="levelLabel(currentStatus)" />
        <div class="space-y-4">
          <div class="flex flex-wrap gap-2 items-center">
            <SubjectTag :subject="detail.subject" />
            <div class="h-3 w-px bg-slate-200 mx-1"></div>
            <ProficiencyTag :level="levelLabel(currentStatus)" />
            <div class="h-3 w-px bg-slate-200 mx-1"></div>
            <ErrorTypeTag :type="detail.errorType || '粗心计算'" />
          </div>
          <h2 class="text-xl font-black text-slate-900 tracking-tight leading-tight">{{ detail.title }}</h2>
          <div class="flex justify-between items-center pt-2 border-t border-slate-100">
            <span class="text-[10px] font-bold text-slate-400">编号：#{{ caseId }}</span>
            <span class="text-[10px] font-bold text-slate-400">录入时间：{{ formatTime(detail.createTime) }}</span>
          </div>
        </div>
      </div>

      <!-- 归档限制提示 -->
      <div
        v-if="isArchived"
        class="bg-amber-50 rounded-2xl p-4 flex items-center gap-3 border border-amber-100"
      >
        <AlertCircle :size="18" class="text-amber-500 shrink-0" />
        <p class="text-[11px] font-bold text-amber-800">该错题已归档入库，不可直接执行删除操作。如需删除请先取消归档。</p>
      </div>

      <!-- 原始记录区 -->
      <section class="space-y-4">
        <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none px-1">原图记录</h3>
        <div class="group relative rounded-[32px] overflow-hidden border border-slate-100 shadow-sm bg-slate-50">
          <ImageWithFallback
            :src="detail.imageUrl"
            alt="题目原图"
            class="w-full h-64 object-contain cursor-zoom-in transition-transform duration-300"
            @click="openImagePreview(detail.imageUrl)"
          />
          <button
            class="absolute top-4 right-4 w-10 h-10 bg-white/90 backdrop-blur-sm rounded-full flex items-center justify-center shadow-lg opacity-0 group-hover:opacity-100 transition-opacity"
            @click="openImagePreview(detail.imageUrl)"
          >
            <ZoomIn :size="18" class="text-slate-700" />
          </button>
        </div>
        <!-- OCR 识别文本单独区块展示 -->
        <div class="p-5 bg-slate-50 rounded-[24px] border border-slate-100">
          <p class="text-[10px] font-black text-slate-400 tracking-widest mb-2">智能识别文本</p>
          <p class="text-sm font-medium text-slate-700 leading-relaxed">{{ cleanedOcrText }}</p>
        </div>
      </section>

      <!-- AI 解析区 -->
      <section class="space-y-6">
        <div class="flex items-center justify-between px-1">
          <div class="flex items-center gap-3">
            <div class="w-8 h-8 rounded-xl bg-blue-600 text-white flex items-center justify-center shadow-lg shadow-blue-200">
              <Sparkles :size="16" />
            </div>
            <h3 class="text-[11px] font-black text-slate-400 tracking-widest">智能诊断报告</h3>
          </div>
          <div class="flex items-center gap-2">
            <span class="text-[10px] font-bold text-slate-400">显示思考过程</span>
            <button
              class="w-10 h-6 rounded-full transition-colors relative"
              :class="showThought ? 'bg-blue-600' : 'bg-slate-200'"
              @click="showThought = !showThought"
            >
              <div
                class="absolute top-1 w-4 h-4 rounded-full bg-white transition-transform"
                :class="showThought ? 'left-5' : 'left-1'"
              ></div>
            </button>
          </div>
        </div>

        <div class="space-y-8 pl-1">
          <!-- 思考过程展开区 -->
          <transition name="fade">
            <div v-if="showThought && analysis?.thoughtProcess" class="overflow-hidden">
              <div class="p-6 bg-slate-900 rounded-[24px] text-white/80 text-[11px] font-medium leading-relaxed border border-white/10">
                <div class="flex items-center gap-2 mb-3 border-b border-white/5 pb-2">
                  <MessageCircleCode :size="12" class="text-blue-400" />
                  <p class="text-white/40 font-black tracking-widest">内部逻辑分析</p>
                </div>
                <p class="whitespace-pre-line">{{ analysis.thoughtProcess }}</p>
              </div>
            </div>
          </transition>

          <!-- 知识点卡片（含核心概念） -->
          <div class="p-6 bg-gradient-to-br from-blue-50 to-white rounded-[24px] border border-blue-100">
            <div class="flex items-center gap-2 mb-3">
              <div class="w-8 h-8 bg-blue-600 rounded-xl flex items-center justify-center text-white text-xs font-black">知</div>
              <div>
                <p class="text-[10px] font-black text-blue-400 tracking-widest">考查知识点</p>
                <p class="text-sm font-bold text-blue-800">{{ analysis?.knowledge || '（暂无知识点定位）' }}</p>
              </div>
            </div>
            <p v-if="analysis?.knowledgeConcept" class="text-xs text-blue-600/80 mt-2 pl-10">
              {{ analysis.knowledgeConcept }}
            </p>
          </div>

          <!-- 错误类型 + 错误分析 -->
          <div class="grid grid-cols-2 gap-4">
            <div class="p-5 bg-rose-50/50 rounded-[24px] border border-rose-100/50">
              <p class="text-[10px] font-black text-rose-400 tracking-widest mb-3">错误类型</p>
              <p class="text-[12px] font-bold text-rose-800">{{ analysis?.errorType || '未分类' }}</p>
            </div>
            <div class="p-5 bg-amber-50/50 rounded-[24px] border border-amber-100/50">
              <p class="text-[10px] font-black text-amber-400 tracking-widest mb-3">错误根源</p>
              <p class="text-[12px] font-bold text-amber-800 leading-snug">{{ analysis?.errorRootCause || '（暂无）' }}</p>
            </div>
          </div>

          <!-- 错误详细分析 -->
          <div v-if="analysis?.errorAnalysis" class="p-5 bg-rose-50/30 rounded-[24px] border border-rose-100/30">
            <p class="text-[10px] font-black text-rose-400 tracking-widest mb-3">错误分析</p>
            <p class="text-sm font-medium text-rose-900 leading-relaxed">{{ analysis.errorAnalysis }}</p>
          </div>

          <!-- 正确答案 -->
          <div v-if="analysis?.correctAnswer" class="p-5 bg-green-50/50 rounded-[24px] border border-green-100/50">
            <p class="text-[10px] font-black text-green-400 tracking-widest mb-3">正确答案</p>
            <p class="text-sm font-bold text-green-800">{{ analysis.correctAnswer }}</p>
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
                class="text-[10px] font-black tracking-widest mb-2"
                :class="i === solveSteps.length - 1 ? 'text-blue-600' : 'text-slate-400'"
              >
                步骤 {{ stepNo(i) }}<template v-if="i === solveSteps.length - 1"> · 最终结论</template>
              </p>
              <p
                :class="i === solveSteps.length - 1 ? 'text-base font-black text-slate-900 tracking-tighter' : 'text-sm font-bold text-slate-700 tracking-tight'"
              >
                {{ step }}
              </p>
            </div>
          </div>
        </div>

        <!-- 举一反三指导 -->
        <div v-if="analysis?.summary" class="p-6 bg-gradient-to-br from-purple-50 to-white rounded-[24px] border border-purple-100 mt-6">
          <div class="flex items-center gap-2 mb-3">
            <div class="w-8 h-8 bg-purple-600 rounded-xl flex items-center justify-center text-white text-xs font-black">反</div>
            <p class="text-[10px] font-black text-purple-400 tracking-widest">举一反三</p>
          </div>
          <p class="text-sm font-medium text-purple-900 leading-relaxed">{{ analysis.summary }}</p>
        </div>

        <!-- 类似练习题推荐 -->
        <div v-if="analysis?.similarQuestions && analysis.similarQuestions.length > 0" class="mt-6 space-y-4">
          <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none px-1">巩固练习题</h3>
          <div v-for="(q, i) in analysis.similarQuestions" :key="i" class="p-5 bg-white rounded-[20px] border border-slate-100 shadow-sm">
            <p class="text-xs text-slate-400 mb-1">练习题 {{ i + 1 }}</p>
            <p class="text-sm font-medium text-slate-800 mb-3">{{ q.question }}</p>
            <details class="text-xs">
              <summary class="text-blue-600 cursor-pointer font-bold">查看答案</summary>
              <p class="mt-2 text-slate-600 pl-4">{{ q.answer }}</p>
            </details>
          </div>
        </div>

        <!-- 模型来源标注 -->
        <div class="pt-4 text-center">
          <p class="text-[9px] font-bold text-slate-300 tracking-widest">
            由 {{ analysis?.modelDisplayName || '阿里云百炼' }} 提供智能算力
          </p>
        </div>
      </section>

      <!-- 系统建议 -->
      <section class="bg-slate-900 rounded-[32px] p-8 text-white relative overflow-hidden">
        <div class="relative z-10 space-y-4">
          <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none">系统建议</h3>
          <p class="text-lg font-bold leading-relaxed tracking-tight">
            {{ analysis?.tip || '（暂无系统建议）' }}
          </p>
        </div>
        <Sparkles :size="120" class="absolute -right-10 -bottom-10 text-white/5 rotate-12" />
      </section>
    </div>

    <!-- 控制中心 -->
    <footer v-if="!loading && detail" class="fixed bottom-0 left-0 right-0 max-w-xl mx-auto p-6 flex gap-3 justify-center z-40">
      <!-- 重试解析按钮 -->
      <button
        class="flex-1 py-4 bg-orange-500 text-white rounded-[24px] font-black tracking-widest text-[11px] shadow-lg shadow-orange-200 active:scale-95 transition-all flex items-center justify-center gap-2"
        @click="handleRetryAnalyze"
      >
        <RefreshCw :size="16" :stroke-width="2.5" />
        重试解析
      </button>
      <!-- 取消归档按钮（仅归档状态显示） -->
      <button
        v-if="isArchived"
        class="flex-1 py-4 bg-green-500 text-white rounded-[24px] font-black tracking-widest text-[11px] shadow-lg shadow-green-200 active:scale-95 transition-all flex items-center justify-center gap-2"
        @click="handleUnarchive"
      >
        <Archive :size="16" :stroke-width="2.5" />
        取消归档
      </button>
      <!-- 导出PDF按钮 -->
      <button
        class="flex-1 py-4 bg-blue-600 text-white rounded-[24px] font-black tracking-widest text-[11px] shadow-lg shadow-blue-200 active:scale-95 transition-all flex items-center justify-center gap-3"
        @click="handleExport"
      >
        <Printer :size="18" :stroke-width="2.5" />
        导出报告
      </button>
    </footer>

    <!-- 图片放大预览 -->
    <teleport to="body">
      <transition name="fade">
        <div
          v-if="showImagePreview"
          class="fixed inset-0 bg-slate-950/95 z-[200] flex items-center justify-center"
          @click="closeImagePreview"
        >
          <button
            class="absolute top-4 right-4 text-white/80 text-[10px] font-bold tracking-widest p-4"
            @click="closeImagePreview"
          >
            关闭
          </button>
          <img
            :src="previewImageUrl"
            alt="原图预览"
            class="max-w-full max-h-full object-contain"
            @click.stop
          />
        </div>
      </transition>
    </teleport>
  </div>
</template>
