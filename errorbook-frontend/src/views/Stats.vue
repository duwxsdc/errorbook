<script setup>
import { ref, onMounted, onActivated, onBeforeUnmount, nextTick } from 'vue'
import { TrendingUp, Award, Info } from 'lucide-vue-next'
import * as echarts from 'echarts'
import { getOverview, getSubjectDistribution, getWeakPoints, getTrend } from '../api/stats'
import EmptyState from '../components/EmptyState.vue'
import GlobalBack from '../components/GlobalBack.vue'

const loading = ref(true)
const overview = ref({ masteredCount: 0, totalCount: 0, masteryRate: 0, improvementRate: 0 })
const barData = ref([])
const weakPoints = ref([])
const trendData = ref([])

// ECharts 实例引用
const barChartEl = ref(null)
const lineChartEl = ref(null)
let barChart = null
let lineChart = null

// 掌握率百分比（0-100）
const masteryRatePct = ref(0)

// 薄弱知识点进度条最大值
const weakMax = ref(1)

function renderBar() {
  if (!barChartEl.value || barData.value.length === 0) return
  if (!barChart) barChart = echarts.init(barChartEl.value)
  barChart.setOption({
    grid: { left: 0, right: 0, top: 10, bottom: 24, containLabel: false },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'none' },
      borderWidth: 0,
      borderRadius: 12,
      extraCssText: 'box-shadow: 0 4px 12px rgba(0,0,0,0.05);',
    },
    xAxis: {
      type: 'category',
      data: barData.value.map((d) => d.name),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { fontSize: 10, color: '#9ca3af' },
    },
    yAxis: {
      show: false,
      splitLine: { show: true, lineStyle: { type: 'dashed', color: '#f5f5f5' } },
    },
    series: [
      {
        type: 'bar',
        data: barData.value.map((d) => d.count),
        barWidth: 24,
        itemStyle: { color: '#2563eb', borderRadius: [6, 6, 6, 6] },
      },
    ],
  })
}

function renderLine() {
  if (!lineChartEl.value || trendData.value.length === 0) return
  if (!lineChart) lineChart = echarts.init(lineChartEl.value)
  lineChart.setOption({
    grid: { left: 0, right: 0, top: 10, bottom: 24, containLabel: false },
    tooltip: {
      trigger: 'axis',
      borderWidth: 0,
      borderRadius: 12,
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trendData.value.map((d) => d.day),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { fontSize: 10, color: '#9ca3af' },
    },
    yAxis: {
      show: false,
      splitLine: { show: true, lineStyle: { type: 'dashed', color: '#f5f5f5' } },
    },
    series: [
      {
        type: 'line',
        smooth: true,
        data: trendData.value.map((d) => d.count),
        lineStyle: { color: '#2563eb', width: 3 },
        itemStyle: { color: '#2563eb', borderColor: '#fff', borderWidth: 2 },
        symbol: 'circle',
        symbolSize: 8,
        showSymbol: true,
      },
    ],
  })
}

function handleResize() {
  barChart && barChart.resize()
  lineChart && lineChart.resize()
}

async function loadAll() {
  loading.value = true
  try {
    const [ov, dist, weak, trend] = await Promise.all([
      getOverview(),
      getSubjectDistribution(),
      getWeakPoints(),
      getTrend(),
    ])
    overview.value = ov || overview.value
    barData.value = Array.isArray(dist) ? dist : []
    weakPoints.value = Array.isArray(weak) ? weak : []
    trendData.value = Array.isArray(trend) ? trend : []

    masteryRatePct.value = Math.max(0, Math.min(100, Number(overview.value.masteryRate) || 0))
    weakMax.value = Math.max(1, ...weakPoints.value.map((p) => Number(p.count) || 0))

    await nextTick()
    renderBar()
    renderLine()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAll()
  window.addEventListener('resize', handleResize)
})

// keep-alive 缓存后重新激活时刷新图表
onActivated(() => {
  loadAll()
  // 确保 DOM 渲染后再 resize 图表
  nextTick(() => {
    handleResize()
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  barChart && barChart.dispose()
  lineChart && lineChart.dispose()
})
</script>

<template>
  <div class="min-h-screen bg-gray-50 pb-24">
    <GlobalBack title="学情数据报告" />

    <div class="p-5 space-y-6">
      <div v-if="loading" class="flex justify-center py-10">
        <van-loading type="spinner" color="#3b82f6" />
      </div>

      <template v-else>
        <!-- Overview Cards -->
        <div class="grid grid-cols-2 gap-3">
          <div class="bg-gradient-to-br from-blue-600 to-blue-500 p-5 rounded-[24px] text-white shadow-lg shadow-blue-100 relative overflow-hidden">
            <Award class="absolute -right-2 -bottom-2 opacity-20 w-20 h-20" />
            <p class="text-[10px] opacity-80 mb-1">累计掌握</p>
            <p class="text-2xl font-bold">
              {{ overview.masteredCount || 0 }} <span class="text-xs font-normal">道</span>
            </p>
            <div class="mt-3 bg-white/20 h-1 rounded-full overflow-hidden">
              <div class="bg-white h-full" :style="{ width: masteryRatePct + '%' }"></div>
            </div>
          </div>
          <div class="bg-white p-5 rounded-[24px] shadow-sm border border-gray-50 flex flex-col justify-between">
            <div>
              <p class="text-[10px] text-gray-400 mb-1">总错题数</p>
              <p class="text-2xl font-bold text-gray-800">
                {{ overview.totalCount || 0 }} <span class="text-xs font-normal">道</span>
              </p>
            </div>
            <p class="text-[10px] text-green-500 flex items-center gap-1">
              <TrendingUp :size="10" /> 掌握率提高 {{ overview.improvementRate || 0 }}%
            </p>
          </div>
        </div>

        <!-- Bar Chart: Subject Distribution -->
        <section class="bg-white p-5 rounded-[24px] shadow-sm space-y-4">
          <div class="flex justify-between items-center">
            <h3 class="font-bold text-sm text-gray-800">各学科错题分布</h3>
            <button class="text-gray-300"><Info :size="16" /></button>
          </div>
          <EmptyState v-if="barData.length === 0 || barData.every(d => d.count === 0)" description="暂无学科分布数据" />
          <div v-else ref="barChartEl" class="h-48 w-full"></div>
        </section>

        <!-- Weak Points Ranking -->
        <section class="bg-white p-5 rounded-[24px] shadow-sm space-y-4">
          <h3 class="font-bold text-sm text-gray-800">薄弱知识点排行</h3>
          <EmptyState v-if="weakPoints.length === 0" description="暂无薄弱知识点数据" />
          <div v-else class="space-y-4">
            <div v-for="(point, i) in weakPoints.slice(0, 4)" :key="point.name + i" class="flex items-center gap-4">
              <span
                class="w-6 h-6 rounded-full flex items-center justify-center text-[10px] font-bold"
                :class="i === 0 ? 'bg-orange-100 text-orange-600' : 'bg-gray-100 text-gray-400'"
              >
                {{ i + 1 }}
              </span>
              <div class="flex-1">
                <div class="flex justify-between items-center mb-1">
                  <span class="text-xs font-medium text-gray-800">{{ point.name }}</span>
                  <span class="text-[10px] text-gray-400">{{ point.count }}次错误</span>
                </div>
                <div class="bg-gray-50 h-1.5 rounded-full overflow-hidden">
                  <div
                    class="h-full rounded-full"
                    :class="i === 0 ? 'bg-orange-500' : 'bg-blue-400'"
                    :style="{ width: ((Number(point.count) || 0) / weakMax) * 100 + '%' }"
                  ></div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- New Question Trend -->
        <section class="bg-white p-5 rounded-[24px] shadow-sm space-y-4">
          <h3 class="font-bold text-sm text-gray-800">近期错题新增趋势</h3>
          <EmptyState v-if="trendData.length === 0 || trendData.every(d => d.count === 0)" description="暂无趋势数据" />
          <div v-else ref="lineChartEl" class="h-40 w-full"></div>
          <p v-if="trendData.length > 0 && trendData.some(d => d.count > 0)" class="text-[10px] text-center text-gray-400 italic">✨ 数据显示，孩子最近一周错题量正在稳步下降哦！</p>
        </section>
      </template>
    </div>
  </div>
</template>
