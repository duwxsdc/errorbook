<script setup>
import { ref, watch, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Search, ChevronRight, FileText, Download, CheckCircle2, Circle } from 'lucide-vue-next'
import { showConfirmDialog, showToast } from 'vant'
import { getQuestions, batchExportPdf, batchDelete } from '../api/question'
import { downloadBlob } from '../utils/request'
import EmptyState from '../components/EmptyState.vue'

const router = useRouter()

const subjects = ['全部', '数学', '语文', '英语', '科学']
const activeTab = ref('全部')
const isBatchMode = ref(false)
const selectedItems = ref([])

const keyword = ref('')
const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(20)
const total = ref(0)

// 学科 tab → 接口 subject 参数
const currentSubject = computed(() => (activeTab.value === '全部' ? '' : activeTab.value))

// 学科标签样式
function subjectTagClass(subject) {
  return {
    数学: 'bg-blue-100 text-blue-600',
    语文: 'bg-red-100 text-red-600',
    英语: 'bg-green-100 text-green-600',
    科学: 'bg-amber-100 text-amber-600',
  }[subject] || 'bg-gray-100 text-gray-500'
}

// 状态标签样式（已掌握 green / 复习中 orange / 未掌握 gray / 反复错题 red）
function statusTagClass(statusCode) {
  return {
    MASTERED: 'bg-green-100 text-green-600',
    REVIEWING: 'bg-orange-100 text-orange-600',
    UNMASTERED: 'bg-gray-100 text-gray-500',
    REPEAT: 'bg-red-100 text-red-600',
  }[statusCode] || 'bg-gray-100 text-gray-500'
}

function toggleSelect(id) {
  if (selectedItems.value.includes(id)) {
    selectedItems.value = selectedItems.value.filter((i) => i !== id)
  } else {
    selectedItems.value = [...selectedItems.value, id]
  }
}

function toggleBatchMode() {
  isBatchMode.value = !isBatchMode.value
  if (!isBatchMode.value) selectedItems.value = []
}

async function fetchList() {
  loading.value = true
  try {
    const res = await getQuestions({
      subject: currentSubject.value,
      keyword: keyword.value,
      page: page.value,
      size: size.value,
    })
    list.value = res?.records || []
    total.value = res?.total || 0
  } finally {
    loading.value = false
  }
}

// 关键词搜索防抖
let keywordTimer = null
watch(keyword, () => {
  clearTimeout(keywordTimer)
  keywordTimer = setTimeout(() => {
    page.value = 1
    fetchList()
  }, 400)
})

watch(activeTab, () => {
  page.value = 1
  fetchList()
})

function onCardClick(q) {
  if (isBatchMode.value) {
    toggleSelect(q.id)
  } else {
    router.push(`/detail/${q.id}`)
  }
}

// 批量导出 PDF
async function handleBatchExport() {
  if (selectedItems.value.length === 0) {
    showToast('请先选择错题')
    return
  }
  try {
    const blob = await batchExportPdf(selectedItems.value)
    downloadBlob(blob, 'error-questions-batch.pdf')
    showToast('导出成功')
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

// 批量删除
async function handleBatchDelete() {
  if (selectedItems.value.length === 0) {
    showToast('请先选择错题')
    return
  }
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: `确认删除选中的 ${selectedItems.value.length} 道错题？`,
    })
    await batchDelete(selectedItems.value)
    showToast('删除成功')
    selectedItems.value = []
    fetchList()
  } catch (e) {
    // 取消或失败
  }
}

onMounted(fetchList)
</script>

<template>
  <div class="min-h-screen bg-gray-50 pb-24">
    <header class="bg-white p-5 sticky top-0 z-10 shadow-sm space-y-4">
      <div class="flex justify-between items-center">
        <h1 class="text-xl font-bold text-gray-800">全部错题库</h1>
        <button class="text-blue-600 text-sm font-medium" @click="toggleBatchMode">
          {{ isBatchMode ? '取消批量' : '批量管理' }}
        </button>
      </div>

      <div class="flex items-center gap-3 bg-gray-50 px-4 py-2.5 rounded-2xl border border-gray-100">
        <Search :size="18" class="text-gray-400" />
        <input
          v-model="keyword"
          type="text"
          placeholder="搜索题目、知识点关键字"
          class="bg-transparent border-none focus:ring-0 text-sm w-full"
        />
      </div>

      <div class="flex gap-4 overflow-x-auto no-scrollbar pb-1">
        <button
          v-for="s in subjects"
          :key="s"
          class="whitespace-nowrap text-sm font-medium transition-colors pb-2 px-1 relative"
          :class="activeTab === s ? 'text-blue-600' : 'text-gray-400'"
          @click="activeTab = s"
        >
          {{ s }}
          <span v-if="activeTab === s" class="absolute bottom-0 left-0 right-0 h-0.5 bg-blue-600 rounded-full"></span>
        </button>
      </div>
    </header>

    <div class="p-4 space-y-3">
      <div v-if="loading" class="flex justify-center py-10">
        <van-loading type="spinner" color="#3b82f6" />
      </div>

      <EmptyState v-else-if="list.length === 0" description="暂无错题记录" />

      <template v-else>
        <div
          v-for="q in list"
          :key="q.id"
          class="bg-white rounded-2xl p-4 shadow-sm border transition-all flex items-center gap-3"
          :class="selectedItems.includes(q.id) ? 'border-blue-200 bg-blue-50/30' : 'border-gray-50'"
          @click="onCardClick(q)"
        >
          <div v-if="isBatchMode" :class="selectedItems.includes(q.id) ? 'text-blue-600' : 'text-gray-300'">
            <CheckCircle2 v-if="selectedItems.includes(q.id)" :size="24" fill="currentColor" class="text-white" />
            <Circle v-else :size="24" />
          </div>

          <div class="flex-1 space-y-2">
            <div class="flex justify-between items-start">
              <div class="flex items-center gap-2">
                <span class="text-[10px] font-bold px-2 py-0.5 rounded-md" :class="subjectTagClass(q.subject)">
                  {{ q.subject }}
                </span>
                <span class="text-xs text-gray-400">{{ q.date }}</span>
              </div>
              <span class="text-[10px] font-bold px-2 py-0.5 rounded-full" :class="statusTagClass(q.statusCode)">
                {{ q.statusName }}
              </span>
            </div>
            <h4 class="font-bold text-gray-800 text-sm line-clamp-1">{{ q.title }}</h4>
            <div class="flex gap-4">
              <div class="flex flex-col">
                <span class="text-[10px] text-gray-400">知识点</span>
                <span class="text-xs text-gray-600">{{ q.knowledge || '—' }}</span>
              </div>
              <div class="flex flex-col">
                <span class="text-[10px] text-gray-400">错误类型</span>
                <span class="text-xs text-gray-600">{{ q.error || '—' }}</span>
              </div>
            </div>
          </div>

          <ChevronRight v-if="!isBatchMode" :size="18" class="text-gray-300" />
        </div>
      </template>
    </div>

    <!-- Batch Action Bar -->
    <transition name="fade">
      <div
        v-if="isBatchMode"
        class="fixed bottom-24 left-4 right-4 bg-gray-900 text-white p-4 rounded-3xl flex items-center justify-between shadow-2xl z-20"
      >
        <div class="text-sm font-medium">已选择 {{ selectedItems.length }} 项</div>
        <div class="flex gap-4">
          <button class="flex flex-col items-center gap-1 text-[10px]" @click="handleBatchExport">
            <Download :size="20" />
            导出PDF
          </button>
          <button class="flex flex-col items-center gap-1 text-[10px] text-red-400" @click="handleBatchDelete">
            <FileText :size="20" />
            删除
          </button>
        </div>
      </div>
    </transition>
  </div>
</template>
