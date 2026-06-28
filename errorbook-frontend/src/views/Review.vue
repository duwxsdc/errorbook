<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ChevronLeft, Brain, Eye, CheckCircle2, ArrowRight, Quote, Sparkles } from 'lucide-vue-next'
import { showToast } from 'vant'
import { getTodayTasks, markReview } from '../api/review'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()

const loading = ref(true)
const tasks = ref([])
const currentIndex = ref(0)
const showAnswer = ref(false)

const currentTask = computed(() => tasks.value[currentIndex.value])
const isFinished = computed(() => currentIndex.value >= tasks.value.length)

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
// result: UNDERSTOOD 已掌握 / STILL_NOT 仍不会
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

onMounted(loadTasks)
</script>

<template>
  <div class="min-h-screen bg-slate-950 text-white selection:bg-blue-500/30">
    <!-- Zen Header -->
    <header class="px-8 py-8 flex items-center justify-between opacity-60 hover:opacity-100 transition-opacity">
      <button class="p-2 -ml-2 hover:bg-white/5 rounded-full" @click="router.back()">
        <ChevronLeft :size="24" />
      </button>
      <div class="text-center flex flex-col items-center gap-1">
        <Brain :size="20" class="text-blue-500" />
        <p class="text-[10px] font-black uppercase tracking-[0.2em]">Focused Review Mode</p>
      </div>
      <div class="text-[11px] font-black tracking-widest">{{ currentIndex + 1 }} / {{ tasks.length }}</div>
    </header>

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
        <div class="space-y-4">
          <h3 class="text-4xl font-black tracking-tighter italic">Deep Cycle Complete.</h3>
          <p class="text-white/40 font-medium text-sm tracking-widest uppercase">Neural paths reinforced + 12%</p>
        </div>
        <button
          class="px-12 py-5 bg-white text-slate-950 rounded-full font-black uppercase tracking-widest text-[12px] active:scale-95 transition-all inline-flex items-center gap-3"
          @click="router.push('/')"
        >
          Back to Command Center <ArrowRight :size="18" :stroke-width="2.5" />
        </button>
      </div>

      <!-- 题目卡片 -->
      <transition v-else name="fade" mode="out-in">
        <div :key="currentTask.taskId" class="space-y-12 py-12">
          <!-- Question Space -->
          <div class="space-y-6">
            <div class="flex items-center gap-3">
              <span class="text-[10px] font-black px-2 py-0.5 border border-white/20 rounded uppercase tracking-widest text-white/60">
                {{ currentTask.subject }}
              </span>
              <div class="h-px flex-1 bg-white/10"></div>
            </div>
            <div class="relative">
              <Quote :size="40" class="absolute -left-6 -top-6 text-white/5" />
              <h2 class="text-3xl font-black tracking-tight leading-tight">
                {{ currentTask.content }}
              </h2>
            </div>
          </div>

          <!-- Interaction Area -->
          <div class="space-y-8 min-h-[200px]">
            <transition name="fade" mode="out-in">
              <div
                v-if="showAnswer"
                key="answer"
                class="p-8 rounded-[40px] bg-blue-600 shadow-2xl shadow-blue-500/20 relative overflow-hidden"
              >
                <Sparkles class="absolute -right-8 -bottom-8 text-white/10 w-48 h-48" />
                <div class="relative z-10 space-y-4">
                  <p class="text-[10px] font-black uppercase tracking-[0.2em] opacity-60">Analysis &amp; Solution</p>
                  <p class="text-xl font-bold leading-relaxed italic tracking-tight">
                    “{{ currentTask.answer }}”
                  </p>
                </div>
              </div>
              <div
                v-else
                key="hint"
                class="p-8 rounded-[40px] border border-white/10 bg-white/5 backdrop-blur-sm"
              >
                <p class="text-[10px] font-black uppercase tracking-[0.2em] text-white/40 mb-3">Diagnostic Hint</p>
                <p class="text-sm font-medium text-white/70 leading-relaxed italic">
                  {{ currentTask.hint || '（暂无提示）' }}
                </p>
              </div>
            </transition>
          </div>

          <!-- Floating Controls -->
          <div class="fixed bottom-12 left-8 right-8 max-w-md mx-auto">
            <transition name="fade" mode="out-in">
              <button
                v-if="!showAnswer"
                key="reveal"
                class="w-full py-5 bg-white text-slate-950 rounded-full font-black uppercase tracking-widest text-[13px] shadow-2xl flex items-center justify-center gap-2 active:scale-95 transition-all"
                @click="showAnswer = true"
              >
                <Eye :size="18" :stroke-width="2.5" /> Reveal Solution
              </button>
              <div v-else key="actions" class="flex gap-4">
                <button
                  class="flex-1 py-5 bg-white/10 hover:bg-white/20 border border-white/10 rounded-full font-black uppercase tracking-widest text-[11px] transition-all"
                  @click="next('STILL_NOT')"
                >
                  Keep Training
                </button>
                <button
                  class="flex-1 py-5 bg-blue-600 text-white rounded-full font-black uppercase tracking-widest text-[11px] shadow-xl shadow-blue-500/20 flex items-center justify-center gap-2 active:scale-95 transition-all"
                  @click="next('UNDERSTOOD')"
                >
                  Mastered <CheckCircle2 :size="16" :stroke-width="3" />
                </button>
              </div>
            </transition>
          </div>
        </div>
      </transition>
    </div>
  </div>
</template>
