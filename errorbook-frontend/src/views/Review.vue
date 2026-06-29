<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  Eye,
  CheckCircle2,
  ArrowRight,
  Quote,
  Sparkles,
  XCircle,
  MousePointer2,
  X,
} from 'lucide-vue-next'
import { getTodayTasks, markReview } from '../api/review'
import EmptyState from '../components/EmptyState.vue'
import GlobalBack from '../components/GlobalBack.vue'
import ImageWithFallback from '../components/ImageWithFallback.vue'
import { cleanLatex } from '../utils/latexClean'

const router = useRouter()

const loading = ref(true)
const tasks = ref([])
const currentIndex = ref(0)
const showAnswer = ref(false)
const showTutorial = ref(false)

// 图片放大查看
const showImagePreview = ref(false)
const imageScale = ref(1)
const initialPinchDistance = ref(0)

function openImagePreview() {
  imageScale.value = 1
  showImagePreview.value = true
}

function closeImagePreview() {
  showImagePreview.value = false
}

function onTouchStart(e) {
  if (e.touches.length === 2) {
    initialPinchDistance.value = getPinchDistance(e)
  }
}

function onTouchMove(e) {
  if (e.touches.length === 2) {
    const dist = getPinchDistance(e)
    const ratio = dist / initialPinchDistance.value
    imageScale.value = Math.min(Math.max(imageScale.value * ratio, 1), 5)
    initialPinchDistance.value = dist
  }
}

function getPinchDistance(e) {
  const dx = e.touches[0].clientX - e.touches[1].clientX
  const dy = e.touches[0].clientY - e.touches[1].clientY
  return Math.sqrt(dx * dx + dy * dy)
}

const currentTask = computed(() => tasks.value[currentIndex.value])
const isFinished = computed(() => currentIndex.value >= tasks.value.length)
const progress = computed(() => (tasks.value.length === 0 ? 0 : (currentIndex.value / tasks.value.length) * 100))

async function loadTasks() {
  loading.value = true
  try {
    const data = await getTodayTasks()
    tasks.value = Array.isArray(data) ? data : []
  } finally {
    loading.value = false
  }
}

// 标记复习结果并进入下一题
// result: UNDERSTOOD 已弄懂 / STILL_NOT 仍不懂
async function next(result) {
  if (!currentTask.value) return
  try {
    await markReview(currentTask.value.taskId, result)
  } catch (e) {
    // 失败仍继续，避免卡住流程；响应拦截器已 Toast
  }
  showAnswer.value = false
  currentIndex.value += 1
}

// 关闭新手指引
function closeTutorial() {
  showTutorial.value = false
  localStorage.setItem('review_tutorial', 'true')
}

const tutorialSteps = [
  { step: '01', title: '点开错题', desc: '仔细阅读题目记录' },
  { step: '02', title: '自主作答', desc: '先思考后看智能解析' },
  { step: '03', title: '标记掌握', desc: '根据反馈更新熟练度' },
]

onMounted(async () => {
  await loadTasks()
  // 首次进入且有任务时才显示指引
  const hasSeen = localStorage.getItem('review_tutorial')
  if (!hasSeen && tasks.value.length > 0) {
    showTutorial.value = true
  }
})
</script>

<template>
  <div class="min-h-screen bg-slate-950 text-white selection:bg-blue-500/30 overflow-x-hidden">
    <div class="px-5">
      <GlobalBack title="深度复习训练" />
    </div>

    <!-- 顶部进度条 -->
    <div class="px-8 mt-2">
      <div class="h-1.5 w-full bg-white/5 rounded-full overflow-hidden">
        <div
          class="h-full bg-blue-500 transition-all"
          :style="{ width: progress + '%', boxShadow: '0 0 12px rgba(59,130,246,0.5)' }"
        ></div>
      </div>
      <p class="text-[9px] font-black text-white/30 tracking-[0.2em] mt-3 flex justify-between">
        <span>当前进度</span>
        <span>{{ Math.round(progress) }}%</span>
      </p>
    </div>

    <div class="max-w-md mx-auto px-8 pb-32">
      <div v-if="loading" class="flex justify-center py-20">
        <van-loading type="spinner" color="#3b82f6" />
      </div>

      <EmptyState v-else-if="tasks.length === 0" description="今日暂无复习任务" />

      <!-- 完成页 -->
      <div v-else-if="isFinished" class="py-24 text-center space-y-12">
        <div class="relative inline-block">
          <div class="w-32 h-32 rounded-full border border-blue-500/30 flex items-center justify-center animate-pulse">
            <CheckCircle2 :size="64" class="text-blue-500" :stroke-width="1" />
          </div>
        </div>
        <div class="space-y-4 px-6">
          <h3 class="text-4xl font-black tracking-tighter italic leading-tight">今日训练已闭环</h3>
          <p class="text-white/40 font-bold text-[10px] tracking-[0.2em]">核心知识点强化进度 + 12%</p>
        </div>
        <button
          class="px-12 py-5 bg-white text-slate-950 rounded-full font-black tracking-widest text-[12px] active:scale-95 transition-all inline-flex items-center gap-3"
          @click="router.push('/')"
        >
          回到任务大厅 <ArrowRight :size="18" :stroke-width="2.5" />
        </button>
      </div>

      <!-- 题目卡片 -->
      <transition v-else name="fade" mode="out-in">
        <div :key="currentTask.taskId" class="space-y-12 py-10">
          <!-- 题目展示 -->
          <div class="space-y-6">
            <div class="flex items-center gap-3">
              <span class="text-[10px] font-black px-2 py-0.5 border border-white/20 rounded tracking-widest text-white/60">
                {{ currentTask.subject }} · {{ currentTask.knowledge || '复习题' }}
              </span>
              <div class="h-px flex-1 bg-white/10"></div>
            </div>
            
            <!-- 题目原图（点击放大） -->
            <div
              v-if="currentTask.imageUrl"
              class="rounded-[24px] overflow-hidden border border-white/10 bg-white/5 relative group cursor-pointer"
              @click="openImagePreview"
            >
              <ImageWithFallback
                :src="currentTask.imageUrl"
                alt="题目原图"
                class="w-full max-h-64 object-contain"
              />
              <div class="absolute inset-0 bg-black/0 group-hover:bg-black/20 transition-colors flex items-center justify-center">
                <span class="opacity-0 group-hover:opacity-100 transition-opacity text-white text-xs font-black tracking-widest bg-black/40 px-3 py-1.5 rounded-full backdrop-blur-sm">点击放大查看</span>
              </div>
            </div>
            
            <div class="relative">
              <Quote :size="40" class="absolute -left-6 -top-6 text-white/5" />
              <h2 class="text-3xl font-black tracking-tight leading-tight break-words overflow-wrap-anywhere">
                {{ cleanLatex(currentTask.content) }}
              </h2>
            </div>
          </div>

          <!-- 答案与解析区 -->
          <div class="space-y-8 min-h-[220px]">
            <transition name="fade" mode="out-in">
              <div
                v-if="showAnswer"
                key="answer"
                class="p-8 rounded-[40px] bg-blue-600 shadow-2xl shadow-blue-500/20 relative overflow-hidden"
              >
                <Sparkles class="absolute -right-8 -bottom-8 text-white/10 w-48 h-48" />
                <div class="relative z-10 space-y-6">
                  <p class="text-[10px] font-black tracking-[0.2em] opacity-60 italic underline decoration-white/20">智能解析报告</p>

                  <!-- 正确答案 -->
                  <div v-if="currentTask.correctAnswer" class="space-y-1.5">
                    <p class="text-[10px] font-black tracking-widest text-white/50 uppercase">正确答案</p>
                    <p class="text-lg font-bold leading-relaxed tracking-tight text-white">
                      {{ cleanLatex(currentTask.correctAnswer) }}
                    </p>
                  </div>

                  <!-- 错误分析 -->
                  <div v-if="currentTask.errorAnalysis" class="space-y-1.5">
                    <p class="text-[10px] font-black tracking-widest text-white/50 uppercase">错误分析</p>
                    <p class="text-sm font-medium leading-relaxed text-white/90">
                      {{ cleanLatex(currentTask.errorAnalysis) }}
                    </p>
                  </div>

                  <!-- 解题思路总结 -->
                  <div v-if="currentTask.summary" class="space-y-1.5">
                    <p class="text-[10px] font-black tracking-widest text-white/50 uppercase">解题思路</p>
                    <p class="text-sm font-medium leading-relaxed text-white/90">
                      {{ cleanLatex(currentTask.summary) }}
                    </p>
                  </div>

                  <!-- 易错提醒 -->
                  <div v-if="currentTask.hint" class="space-y-1.5">
                    <p class="text-[10px] font-black tracking-widest text-white/50 uppercase">易错提醒</p>
                    <p class="text-sm font-medium leading-relaxed text-white/90">
                      {{ cleanLatex(currentTask.hint) }}
                    </p>
                  </div>

                  <!-- 知识点 -->
                  <div v-if="currentTask.knowledge" class="space-y-1.5">
                    <p class="text-[10px] font-black tracking-widest text-white/50 uppercase">知识点</p>
                    <p class="text-sm font-medium leading-relaxed text-white/90">
                      {{ cleanLatex(currentTask.knowledge) }}
                    </p>
                  </div>

                  <!-- 上次错误点 -->
                  <div v-if="currentTask.lastErrorPoint" class="space-y-1.5">
                    <p class="text-[10px] font-black tracking-widest text-white/50 uppercase">上次错误点</p>
                    <p class="text-sm font-medium leading-relaxed text-white/90">
                      {{ cleanLatex(currentTask.lastErrorPoint) }}
                    </p>
                  </div>
                </div>
              </div>
              <div
                v-else-if="currentTask.hint"
                key="hint"
                class="p-8 rounded-[40px] border border-white/10 bg-white/5 backdrop-blur-sm"
              >
                <p class="text-[10px] font-black tracking-[0.2em] text-white/40 mb-3">复习指引提示</p>
                <p class="text-sm font-bold text-white/70 leading-relaxed italic">
                  {{ currentTask.hint }}
                </p>
              </div>
            </transition>
          </div>

          <!-- 浮动控制栏 -->
          <div class="fixed bottom-12 left-8 right-8 max-w-md mx-auto z-50">
            <transition name="fade" mode="out-in">
              <button
                v-if="!showAnswer"
                key="reveal"
                class="w-full py-5 bg-white text-slate-950 rounded-full font-black tracking-widest text-[13px] shadow-2xl flex items-center justify-center gap-3 active:scale-95 transition-all"
                @click="showAnswer = true"
              >
                <Eye :size="18" :stroke-width="2.5" /> 查看解析详情
              </button>
              <div v-else key="actions" class="flex gap-4">
                <button
                  class="flex-1 py-5 bg-rose-500/20 text-rose-500 border border-rose-500/30 rounded-full font-black tracking-widest text-[11px] transition-all flex items-center justify-center gap-2"
                  @click="next('STILL_NOT')"
                >
                  <XCircle :size="16" /> 仍不懂
                </button>
                <button
                  class="flex-1 py-5 bg-blue-600 text-white rounded-full font-black tracking-widest text-[11px] shadow-xl shadow-blue-500/20 flex items-center justify-center gap-2 active:scale-95 transition-all"
                  @click="next('UNDERSTOOD')"
                >
                  已弄懂 <CheckCircle2 :size="16" :stroke-width="3" />
                </button>
              </div>
            </transition>
          </div>
        </div>
      </transition>
    </div>

    <!-- 图片放大查看遮罩层 -->
    <transition name="fade">
      <div
        v-if="showImagePreview"
        class="fixed inset-0 z-[200] bg-black/90 flex items-center justify-center backdrop-blur-sm"
        @click="closeImagePreview"
      >
        <!-- 关闭按钮 -->
        <button
          class="absolute top-6 right-6 z-10 w-10 h-10 rounded-full bg-white/10 flex items-center justify-center text-white active:scale-90 transition-all"
          @click.stop="closeImagePreview"
        >
          <X :size="20" />
        </button>

        <!-- 放大图片 -->
        <img
          :src="currentTask.imageUrl"
          alt="题目原图放大"
          class="max-w-[95vw] max-h-[90vh] object-contain transition-transform duration-200"
          :style="{ transform: `scale(${imageScale})` }"
          @click.stop
          @touchstart="onTouchStart"
          @touchmove="onTouchMove"
        />
      </div>
    </transition>

    <!-- 新手操作指引弹窗 -->
    <transition name="fade">
      <div
        v-if="showTutorial"
        class="fixed inset-0 bg-slate-950/90 z-[100] flex items-center justify-center p-8 backdrop-blur-sm"
      >
        <div class="bg-slate-900 border border-white/10 p-10 rounded-[48px] w-full max-w-sm space-y-10 shadow-3xl">
          <div class="flex flex-col items-center gap-2">
            <MousePointer2 class="text-blue-500 mb-2" :size="32" />
            <h4 class="font-black text-xl tracking-tight">操作指引</h4>
            <div class="h-px w-10 bg-blue-500/50"></div>
          </div>

          <div class="space-y-8 pl-4 border-l border-white/5 relative">
            <div v-for="(s, i) in tutorialSteps" :key="i" class="relative">
              <div class="absolute -left-[29px] top-1 w-2.5 h-2.5 rounded-full bg-blue-600 border-4 border-slate-900"></div>
              <p class="text-[9px] font-black text-white/30 tracking-widest mb-1">步骤 {{ s.step }}</p>
              <p class="text-sm font-black text-white">{{ s.title }}</p>
              <p class="text-[10px] font-bold text-white/40 mt-1">{{ s.desc }}</p>
            </div>
          </div>

          <button
            class="w-full py-5 bg-blue-600 text-white rounded-full font-black tracking-widest text-[11px] shadow-lg shadow-blue-500/20 active:scale-95 transition-all"
            @click="closeTutorial"
          >
            开始了
          </button>
        </div>
      </div>
    </transition>
  </div>
</template>
