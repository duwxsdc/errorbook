<script setup>
import { ref, watch, onMounted, onActivated, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  Search,
  Download,
  Trash2,
  Archive,
  ChevronRight,
  AlertCircle,
  X,
} from 'lucide-vue-next'
import { dadTip, dadConfirm } from '../utils/dadTip'
import {
  getQuestions,
  batchExportPdf,
  batchDelete,
  archiveQuestion,
  unarchiveQuestion,
} from '../api/question'
import { downloadBlob } from '../utils/request'
import EmptyState from '../components/EmptyState.vue'
import GlobalBack from '../components/GlobalBack.vue'
import CustomCheckbox from '../components/CustomCheckbox.vue'
import SubjectTag from '../components/SubjectTag.vue'
import ProficiencyIndicator from '../components/ProficiencyIndicator.vue'
import ProficiencyTag from '../components/ProficiencyTag.vue'
import ErrorTypeTag from '../components/ErrorTypeTag.vue'
import { cleanLatex } from '../utils/latexClean'

const router = useRouter()
const route = useRoute()

const subjects = ['全部', '数学', '语文', '英语', '科学']
// 年级筛选选项
const grades = ['全部', '一年级', '二年级', '三年级', '四年级', '五年级', '六年级']
// 熟练度下拉选项
const proficiencies = ['全部', '未掌握', '已复习', '已完全掌握', '反复错题']
// 年月下拉选项（简单生成本月及近 6 个月）
const months = computed(() => {
  const arr = ['全部']
  const now = new Date()
  for (let i = 0; i < 6; i++) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1)
    arr.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`)
  }
  return arr
})

const activeTab = ref('全部')
const activeGrade = ref('全部')
const activeProficiency = ref('全部')
const activeMonth = ref('全部')
const isBatchMode = ref(false)
const selectedItems = ref([])
const showArchived = ref(true)
const showDeleteHint = ref(false)

const keyword = ref('')
const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(20)
const total = ref(0)

const currentSubject = computed(() => (activeTab.value === '全部' ? '' : activeTab.value))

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

// 中文熟练度 → 状态码（用于筛选）
function levelCode(label) {
  return (
    {
      未掌握: 'UNMASTERED',
      已复习: 'REVIEWING',
      已完全掌握: 'MASTERED',
      反复错题: 'REPEAT',
    }[label] || ''
  )
}

// 完整时间格式化：年-月-日 时:分:秒
function formatTime(t) {
  if (!t) return ''
  const normalized = String(t).replace(/-/g, '/').replace('T', ' ')
  const d = new Date(normalized)
  if (isNaN(d.getTime())) return t
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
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

// 选中项中是否有已归档条目
const hasArchivedSelected = computed(() => {
  return selectedItems.value.some((id) => list.value.find((q) => q.id === id)?.archived)
})

// 选中项中是否有未归档条目（归档按钮只对未归档条目有效）
const hasUnarchivedSelected = computed(() => {
  return selectedItems.value.some((id) => {
    const q = list.value.find((item) => item.id === id)
    return q && !q.archived
  })
})

// 批量删除按钮：选中数量 0 时置灰；选中归档时置灰并提示
const deleteBtnClass = computed(() => {
  if (selectedItems.value.length === 0) return 'bg-white/5 text-white/20'
  if (hasArchivedSelected.value) return 'bg-rose-900/40 text-rose-500/50'
  return 'bg-rose-500 text-white shadow-lg shadow-rose-500/20'
})

async function fetchList() {
  loading.value = true
  try {
    const res = await getQuestions({
      subject: currentSubject.value,
      grade: activeGrade.value === '全部' ? '' : activeGrade.value,
      keyword: keyword.value,
      statusCode: levelCode(activeProficiency.value),
      month: activeMonth.value === '全部' ? '' : activeMonth.value,
      showArchived: showArchived.value,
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

watch([activeTab, activeGrade, activeProficiency, activeMonth, showArchived], () => {
  page.value = 1
  fetchList()
})

async function onCardClick(q) {
  if (isBatchMode.value) {
    toggleSelect(q.id)
  } else if (q.archived) {
    // 已归档条目在非批量模式下执行取消归档
    try {
      await unarchiveQuestion(q.id)
      dadTip('已取消归档', { type: 'success' })
      fetchList()
    } catch (e) {
      // 响应拦截器已 Toast
    }
  } else {
    router.push(`/detail/${q.id}`)
  }
}

// 批量归档
async function handleBatchArchive() {
  if (selectedItems.value.length === 0) {
    dadTip('请先选择错题', { type: 'warning' })
    return
  }
  // 只对未归档的选中项执行归档
  const unarchivedIds = selectedItems.value.filter((id) => {
    const q = list.value.find((item) => item.id === id)
    return q && !q.archived
  })
  if (unarchivedIds.length === 0) {
    dadTip('选中的条目已全部归档', { type: 'warning' })
    return
  }
  try {
    await Promise.all(unarchivedIds.map((id) => archiveQuestion(id)))
    dadTip('归档成功', { type: 'success' })
    selectedItems.value = []
    isBatchMode.value = false
    fetchList()
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

// 批量导出 PDF
async function handleBatchExport() {
  if (selectedItems.value.length === 0) {
    dadTip('请先选择错题', { type: 'warning' })
    return
  }
  try {
    const blob = await batchExportPdf(selectedItems.value)
    downloadBlob(blob, '错题导出.pdf')
    dadTip('导出成功', { type: 'success' })
  } catch (e) {
    // 响应拦截器已 Toast
  }
}

// 批量删除：含归档条目则弹提示，不执行
async function handleBatchDelete() {
  if (selectedItems.value.length === 0) {
    dadTip('请先选择错题', { type: 'warning' })
    return
  }
  if (hasArchivedSelected.value) {
    showDeleteHint.value = true
    setTimeout(() => (showDeleteHint.value = false), 3000)
    return
  }
  try {
    await dadConfirm(`确认删除选中的 ${selectedItems.value.length} 道错题？`, { title: '确认删除' })
    await batchDelete(selectedItems.value)
    dadTip('删除成功', { type: 'success' })
    selectedItems.value = []
    fetchList()
  } catch (e) {
    // 取消或失败
  }
}

onMounted(() => {
  // 读取 URL 查询参数（从个人中心统计卡片跳转）
  const proficiencyParam = route.query.proficiency
  if (proficiencyParam && typeof proficiencyParam === 'string') {
    const codeToLabel = {
      UNMASTERED: '未掌握',
      REVIEWING: '已复习',
      MASTERED: '已完全掌握',
      REPEAT: '反复错题',
    }
    const label = codeToLabel[proficiencyParam.toUpperCase()]
    if (label) {
      activeProficiency.value = label
    }
  }
  fetchList()
})

// keep-alive 缓存后重新激活时读取路由参数
onActivated(() => {
  const proficiencyParam = route.query.proficiency
  if (proficiencyParam && typeof proficiencyParam === 'string') {
    const codeToLabel = {
      UNMASTERED: '未掌握',
      REVIEWING: '已复习',
      MASTERED: '已完全掌握',
      REPEAT: '反复错题',
    }
    const label = codeToLabel[proficiencyParam.toUpperCase()]
    if (label && label !== activeProficiency.value) {
      activeProficiency.value = label
      fetchList()
    }
  }
})

// 监听路由参数变化（从个人中心统计卡片跳转）
watch(() => route.query.proficiency, (newVal) => {
  if (newVal && typeof newVal === 'string') {
    const codeToLabel = {
      UNMASTERED: '未掌握',
      REVIEWING: '已复习',
      MASTERED: '已完全掌握',
      REPEAT: '反复错题',
    }
    const label = codeToLabel[newVal.toUpperCase()]
    if (label && label !== activeProficiency.value) {
      activeProficiency.value = label
      fetchList()
    }
  }
})
</script>

<template>
  <div class="min-h-screen bg-slate-50/50 pb-32">
    <GlobalBack title="错题资源库" />

    <header class="bg-white p-6 space-y-6 shadow-sm">
      <div class="flex justify-between items-center">
        <div class="flex items-center gap-2">
          <span class="text-[10px] font-black text-slate-400 tracking-widest">显示已归档</span>
          <button
            class="w-8 h-5 rounded-full transition-colors relative"
            :class="showArchived ? 'bg-blue-600' : 'bg-slate-200'"
            @click="showArchived = !showArchived"
          >
            <div
              class="absolute top-1 w-3 h-3 rounded-full bg-white transition-transform"
              :class="showArchived ? 'left-4' : 'left-1'"
            ></div>
          </button>
        </div>
        <button
          class="text-blue-600 text-xs font-black tracking-wider px-4 py-2 bg-blue-50 rounded-xl"
          @click="toggleBatchMode"
        >
          {{ isBatchMode ? '取消选择' : '批量管理' }}
        </button>
      </div>

      <!-- 搜索框 -->
      <div class="flex items-center gap-4 bg-slate-50 px-5 py-3 rounded-2xl border border-slate-100">
        <Search :size="18" class="text-slate-400" />
        <input
          v-model="keyword"
          type="text"
          placeholder="搜索关键词"
          class="bg-transparent border-none focus:ring-0 text-sm w-full font-medium"
        />
      </div>

      <!-- 学科筛选 -->
      <div class="flex gap-2 overflow-x-auto no-scrollbar">
        <button
          v-for="s in subjects"
          :key="s"
          class="whitespace-nowrap px-5 py-2 rounded-xl text-[10px] font-black tracking-widest transition-all"
          :class="activeTab === s ? 'bg-slate-900 text-white shadow-lg shadow-slate-200' : 'bg-white text-slate-400 border border-slate-100'"
          @click="activeTab = s"
        >
          {{ s }}
        </button>
      </div>

      <!-- 年级 + 熟练度 + 年月下拉筛选 -->
      <div class="flex gap-3">
        <select
          v-model="activeGrade"
          class="flex-1 bg-slate-50 border border-slate-100 rounded-xl px-3 py-2 text-[10px] font-bold text-slate-600"
        >
          <option v-for="g in grades" :key="g" :value="g">年级：{{ g }}</option>
        </select>
        <select
          v-model="activeProficiency"
          class="flex-1 bg-slate-50 border border-slate-100 rounded-xl px-3 py-2 text-[10px] font-bold text-slate-600"
        >
          <option v-for="p in proficiencies" :key="p" :value="p">熟练度：{{ p }}</option>
        </select>
        <select
          v-model="activeMonth"
          class="flex-1 bg-slate-50 border border-slate-100 rounded-xl px-3 py-2 text-[10px] font-bold text-slate-600"
        >
          <option v-for="m in months" :key="m" :value="m">月份：{{ m }}</option>
        </select>
      </div>
    </header>

    <!-- 归档删除限制浮层提示 -->
    <transition name="fade">
      <div
        v-if="showDeleteHint"
        class="fixed top-24 left-6 right-6 z-[80] bg-slate-900 text-white p-4 rounded-2xl shadow-2xl flex items-center justify-between border border-white/10"
      >
        <div class="flex items-center gap-3">
          <AlertCircle :size="18" class="text-rose-500" />
          <p class="text-[11px] font-bold">已归档错题无法删除，请先取消归档后再操作。</p>
        </div>
        <button @click="showDeleteHint = false"><X :size="16" /></button>
      </div>
    </transition>

    <div class="p-6 space-y-4">
      <div v-if="loading" class="flex justify-center py-10">
        <van-loading type="spinner" color="#3b82f6" />
      </div>

      <EmptyState v-else-if="list.length === 0" description="暂无错题记录" />

      <template v-else>
        <div
          v-for="q in list"
          :key="q.id"
          class="relative bg-white rounded-[40px] p-6 transition-all flex items-center gap-4 cursor-pointer active:bg-slate-50 border border-slate-100 shadow-sm"
          :class="selectedItems.includes(q.id) ? 'ring-2 ring-blue-500 ring-offset-2' : ''"
          @click="onCardClick(q)"
        >
          <ProficiencyIndicator :level="levelLabel(q.statusCode)" />
          <CustomCheckbox
            v-if="isBatchMode"
            :checked="selectedItems.includes(q.id)"
            @change="toggleSelect(q.id)"
          />

          <div class="flex-1 space-y-3 pl-1">
            <div class="flex justify-between items-center">
              <div class="flex items-center gap-2">
                <SubjectTag :subject="q.subject" />
                <span
                  v-if="q.grade"
                  class="text-[9px] font-black px-2 py-0.5 bg-indigo-50 text-indigo-600 rounded-lg tracking-tighter"
                >
                  {{ q.grade }}
                </span>
                <ProficiencyTag :level="levelLabel(q.statusCode)" />
              </div>
              <span
                v-if="q.archived"
                class="text-[9px] font-black px-2 py-0.5 bg-slate-100 text-slate-400 rounded-lg tracking-tighter"
              >
                已归档
              </span>
            </div>
            <h4 class="font-black text-slate-800 text-sm tracking-tight line-clamp-1">{{ cleanLatex(q.title) }}</h4>
            <div class="flex gap-4 items-center">
              <ErrorTypeTag :type="q.errorType || '粗心计算'" />
              <span class="text-[9px] font-bold text-slate-300 tracking-widest">{{ formatTime(q.createTime) }}</span>
            </div>
          </div>

          <ChevronRight v-if="!isBatchMode" :size="18" class="text-slate-200" />
        </div>
      </template>
    </div>

    <!-- 批量操作栏 -->
    <transition name="fade">
      <div
        v-if="isBatchMode"
        class="fixed bottom-10 left-6 right-6 bg-slate-900 text-white p-5 rounded-[40px] flex items-center justify-between shadow-2xl z-[70] border border-white/10"
      >
        <div class="px-4">
          <p class="text-[10px] font-black text-white/40 tracking-widest">已选条目</p>
          <p class="text-xl font-black italic">{{ String(selectedItems.length).padStart(2, '0') }}</p>
        </div>
        <div class="flex gap-2">
          <button
            class="p-4 rounded-2xl transition-all"
            :class="hasUnarchivedSelected ? 'bg-blue-600 text-white shadow-lg shadow-blue-500/20' : 'bg-white/5 text-white/20'"
            @click="handleBatchArchive"
          >
            <Archive :size="18" />
          </button>
          <button
            class="p-4 rounded-2xl transition-all"
            :class="selectedItems.length > 0 ? 'bg-white text-slate-900 shadow-lg' : 'bg-white/5 text-white/20'"
            @click="handleBatchExport"
          >
            <Download :size="18" />
          </button>
          <button
            :class="['p-4 rounded-2xl transition-all', deleteBtnClass]"
            @click="handleBatchDelete"
          >
            <Trash2 :size="18" />
          </button>
        </div>
      </div>
    </transition>
  </div>
</template>
