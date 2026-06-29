<script setup>
import { ref, computed, watch, onBeforeUnmount } from 'vue'
import { ZoomIn, ZoomOut, Maximize2 } from 'lucide-vue-next'

// 图片裁剪弹窗：新手友好的"先点中心→拖出矩形"交互
// 使用说明：
//   1. 点击图片任意位置确定矩形的一个角
//   2. 按住拖动到对角位置松手完成
//   3. 也可以在矩形内部拖动调整位置，拖动边角调整大小
const props = defineProps({
  visible: { type: Boolean, default: false },
  src: { type: String, default: '' },
  // 固定裁剪比例，如 1 表示 1:1 正方形，null 表示自由比例
  aspectRatio: { type: Number, default: null },
})
const emit = defineEmits(['update:visible', 'confirm', 'cancel'])

// 容器和图片元素
const containerEl = ref(null)
const imgEl = ref(null)
const naturalWidth = ref(0)
const naturalHeight = ref(0)

// 图片缩放比例（1 表示原始大小，默认 2 表示 200%）
const scale = ref(2)
const MIN_SCALE = 0.5
const MAX_SCALE = 5
const SCALE_STEP = 0.2

// 手势缩放相关
const pinchStartDistance = ref(0)
const pinchStartScale = ref(1)

// 图片偏移（用于支持缩放后的拖拽）
const offset = ref({ x: 0, y: 0 })
const MIN_OFFSET = { x: -800, y: -800 }
const MAX_OFFSET = { x: 800, y: 800 }

// 裁剪框相对于容器的百分比位置
const crop = ref({ x: 0.1, y: 0.1, w: 0.8, h: 0.8 })

// 拖拽模式
const MODE = {
  IDLE: 'idle',
  CREATE: 'create',     // 创建新裁剪框
  MOVE: 'move',         // 移动现有裁剪框
  RESIZE: 'resize',     // 调整大小
  PAN: 'pan',           // 移动图片
}

const dragState = ref({
  active: false,
  mode: MODE.IDLE,
  handle: '', // 'nw' | 'n' | 'ne' | 'e' | 'se' | 's' | 'sw' | 'w' | 'image' | 'create'
  startX: 0,
  startY: 0,
  startCrop: { x: 0, y: 0, w: 0, h: 0 },
  startOffset: { x: 0, y: 0 },
  // 创建模式下的初始点（百分比坐标）
  startPoint: { x: 0, y: 0 },
})

// 是否正在创建新裁剪框
const isCreating = computed(() => dragState.value.mode === MODE.CREATE && dragState.value.active)

// 加载图片并获取尺寸
function loadImageSize() {
  if (!props.src) return
  const img = new Image()
  img.onload = () => {
    naturalWidth.value = img.naturalWidth
    naturalHeight.value = img.naturalHeight
    scale.value = 2  // 默认 200% 显示
    offset.value = { x: 0, y: 0 }
    crop.value = { x: 0.1, y: 0.1, w: 0.8, h: 0.8 }
  }
  img.src = props.src
}

// ===== 手势缩放（双指触摸） =====
function getTouchDistance(e) {
  if (e.touches.length < 2) return 0
  const dx = e.touches[0].clientX - e.touches[1].clientX
  const dy = e.touches[0].clientY - e.touches[1].clientY
  return Math.sqrt(dx * dx + dy * dy)
}

function onTouchStart(e) {
  if (e.touches.length === 2) {
    e.preventDefault()
    pinchStartDistance.value = getTouchDistance(e)
    pinchStartScale.value = scale.value
  }
}

function onTouchMove(e) {
  if (e.touches.length === 2) {
    e.preventDefault()
    const dist = getTouchDistance(e)
    if (pinchStartDistance.value > 0) {
      const ratio = dist / pinchStartDistance.value
      const newScale = pinchStartScale.value * ratio
      scale.value = Math.min(MAX_SCALE, Math.max(MIN_SCALE, newScale))
    }
  }
}

// ===== 点击图片放大预览 =====
const showFullPreview = ref(false)

function openPreview() {
  showFullPreview.value = true
}
function closePreview() {
  showFullPreview.value = false
}

watch(() => props.src, loadImageSize, { immediate: true })

// 缩放控制
function zoomIn() {
  scale.value = Math.min(MAX_SCALE, scale.value + SCALE_STEP)
}

function zoomOut() {
  scale.value = Math.max(MIN_SCALE, scale.value - SCALE_STEP)
}

function resetZoom() {
  scale.value = 1
  offset.value = { x: 0, y: 0 }
}

// 获取指针在容器中的百分比坐标
function getPointerPercent(e) {
  const container = containerEl.value
  if (!container) return { x: 0, y: 0 }
  const rect = container.getBoundingClientRect()
  const x = (e.clientX - rect.left) / rect.width
  const y = (e.clientY - rect.top) / rect.height
  return {
    x: Math.max(0, Math.min(1, x)),
    y: Math.max(0, Math.min(1, y)),
  }
}

// 鼠标/触摸按下
function onPointerDown(e, mode = MODE.CREATE, handle = '') {
  // 中键或右键不处理
  if (e.button !== undefined && e.button !== 0) return
  e.preventDefault()
  e.stopPropagation()
  
  const container = containerEl.value
  if (!container) return
  
  const startPct = getPointerPercent(e)
  
  dragState.value = {
    active: true,
    mode,
    handle,
    startX: e.clientX,
    startY: e.clientY,
    startCrop: { ...crop.value },
    startOffset: { ...offset.value },
    startPoint: startPct,
  }
  window.addEventListener('pointermove', onPointerMove)
  window.addEventListener('pointerup', onPointerUp)
}

// 鼠标/触摸移动
function onPointerMove(e) {
  if (!dragState.value.active) return
  const container = containerEl.value
  if (!container) return
  const rect = container.getBoundingClientRect()
  const dx = (e.clientX - dragState.value.startX) / rect.width
  const dy = (e.clientY - dragState.value.startY) / rect.height
  const sc = dragState.value.startCrop
  const mode = dragState.value.mode
  const handle = dragState.value.handle

  if (mode === MODE.PAN) {
    const so = dragState.value.startOffset
    const newX = Math.min(Math.max(MIN_OFFSET.x, so.x + e.clientX - dragState.value.startX), MAX_OFFSET.x)
    const newY = Math.min(Math.max(MIN_OFFSET.y, so.y + e.clientY - dragState.value.startY), MAX_OFFSET.y)
    offset.value = { x: newX, y: newY }
    return
  }

  if (mode === MODE.CREATE) {
    // 拖动创建新矩形：从 startPoint 到当前指针位置
    const currentPct = getPointerPercent(e)
    const sx = dragState.value.startPoint.x
    const sy = dragState.value.startPoint.y
    const cx = currentPct.x
    const cy = currentPct.y
    crop.value = {
      x: Math.min(sx, cx),
      y: Math.min(sy, cy),
      w: Math.abs(cx - sx),
      h: Math.abs(cy - sy),
    }
    return
  }

  if (mode === MODE.MOVE) {
    const x = Math.min(Math.max(0, sc.x + dx), 1 - sc.w)
    const y = Math.min(Math.max(0, sc.y + dy), 1 - sc.h)
    crop.value = { x, y, w: sc.w, h: sc.h }
    return
  }

  if (mode === MODE.RESIZE) {
    let { x, y, w, h } = sc
    const minSize = 0.05
    const MIN_AREA = 0.005 // 最小面积 0.5%

    if (handle === 'nw') {
      const nx = Math.min(Math.max(0, sc.x + dx), sc.x + sc.w - minSize)
      const ny = Math.min(Math.max(0, sc.y + dy), sc.y + sc.h - minSize)
      w = sc.w + (sc.x - nx)
      h = sc.h + (sc.y - ny)
      x = nx
      y = ny
    } else if (handle === 'ne') {
      const ny = Math.min(Math.max(0, sc.y + dy), sc.y + sc.h - minSize)
      const nw = Math.min(Math.max(minSize, sc.w + dx), 1 - sc.x)
      h = sc.h + (sc.y - ny)
      y = ny
      w = nw
    } else if (handle === 'sw') {
      const nx = Math.min(Math.max(0, sc.x + dx), sc.x + sc.w - minSize)
      const nh = Math.min(Math.max(minSize, sc.h + dy), 1 - sc.y)
      w = sc.w + (sc.x - nx)
      x = nx
      h = nh
    } else if (handle === 'se') {
      w = Math.min(Math.max(minSize, sc.w + dx), 1 - sc.x)
      h = Math.min(Math.max(minSize, sc.h + dy), 1 - sc.y)
    } else if (handle === 'n') {
      const ny = Math.min(Math.max(0, sc.y + dy), sc.y + sc.h - minSize)
      h = sc.h + (sc.y - ny)
      y = ny
    } else if (handle === 's') {
      h = Math.min(Math.max(minSize, sc.h + dy), 1 - sc.y)
    } else if (handle === 'w') {
      const nx = Math.min(Math.max(0, sc.x + dx), sc.x + sc.w - minSize)
      w = sc.w + (sc.x - nx)
      x = nx
    } else if (handle === 'e') {
      w = Math.min(Math.max(minSize, sc.w + dx), 1 - sc.x)
    }
    // 防止过小区域
    if (w * h < MIN_AREA) return
    crop.value = { x, y, w, h }
  }
}

function onPointerUp() {
  // 创建模式结束：如果矩形太小则恢复上一次
  if (dragState.value.mode === MODE.CREATE) {
    const minArea = 0.001
    if (crop.value.w * crop.value.h < minArea) {
      // 恢复默认
      crop.value = { x: 0.1, y: 0.1, w: 0.8, h: 0.8 }
    }
  }
  dragState.value.active = false
  dragState.value.mode = MODE.IDLE
  window.removeEventListener('pointermove', onPointerMove)
  window.removeEventListener('pointerup', onPointerUp)
}

onBeforeUnmount(() => {
  window.removeEventListener('pointermove', onPointerMove)
  window.removeEventListener('pointerup', onPointerUp)
})

// 重置裁剪框到默认
function reset() {
  crop.value = { x: 0.1, y: 0.1, w: 0.8, h: 0.8 }
  resetZoom()
}

// 确认裁剪
function confirm() {
  console.log('点击完成按钮')
  const nw = naturalWidth.value
  const nh = naturalHeight.value
  console.log('图片尺寸', { nw, nh })
  
  // 如果图片尺寸没获取到，使用默认值（原图尺寸）
  let x, y, width, height
  if (!nw || !nh) {
    console.warn('图片尺寸未获取，使用默认值')
    x = Math.round(crop.value.x * 1000)
    y = Math.round(crop.value.y * 1000)
    width = Math.round(crop.value.w * 1000)
    height = Math.round(crop.value.h * 1000)
  } else {
    x = Math.round(crop.value.x * nw)
    y = Math.round(crop.value.y * nh)
    width = Math.round(crop.value.w * nw)
    height = Math.round(crop.value.h * nh)
  }

  // 如果区域太小（<5%），用全图兜底
  const minDim = nw || 1000
  if (width < minDim * 0.05 || height < minDim * 0.05) {
    console.log('区域太小，使用全图')
    x = 0
    y = 0
    width = nw || 1000
    height = nh || 1000
  }

  // 生成预览 Data URL
  let previewUrl = ''
  if (imgEl.value) {
    const canvas = document.createElement('canvas')
    canvas.width = width
    canvas.height = height
    const ctx = canvas.getContext('2d')
    if (ctx) {
      try {
        ctx.drawImage(imgEl.value, x, y, width, height, 0, 0, width, height)
        previewUrl = canvas.toDataURL('image/png')
        console.log('预览生成成功，长度:', previewUrl.length)
      } catch (e) {
        console.warn('生成预览失败', e)
        // 兜底：用原图
        previewUrl = props.src
      }
    }
  } else {
    console.warn('imgEl.value 为空，使用原图')
    previewUrl = props.src
  }
  
  console.log('触发 confirm 事件', { x, y, width, height, previewUrlLen: previewUrl.length })
  emit('confirm', { x, y, width, height, previewUrl })
  emit('update:visible', false)
}

function close() {
  emit('cancel')
  emit('update:visible', false)
}

// 样式计算
const cropStyle = computed(() => ({
  left: `${crop.value.x * 100}%`,
  top: `${crop.value.y * 100}%`,
  width: `${crop.value.w * 100}%`,
  height: `${crop.value.h * 100}%`,
}))

const imgStyle = computed(() => ({
  transform: `scale(${scale.value}) translate(${offset.value.x / scale.value}px, ${offset.value.y / scale.value}px)`,
  transition: dragState.value.active ? 'none' : 'transform 0.2s ease-out',
}))

// 角点坐标
function handleStyle(pos) {
  const baseStyle = {
    position: 'absolute',
    width: '24px',
    height: '24px',
    background: 'white',
    border: '3px solid #3b82f6',
    borderRadius: '50%',
    boxShadow: '0 2px 8px rgba(0,0,0,0.3)',
    zIndex: 10,
  }
  const offset = 12 // 半径
  const positions = {
    nw: { left: `-${offset}px`, top: `-${offset}px`, cursor: 'nwse-resize' },
    n:  { left: `calc(50% - ${offset}px)`, top: `-${offset}px`, cursor: 'ns-resize' },
    ne: { right: `-${offset}px`, top: `-${offset}px`, cursor: 'nesw-resize' },
    e:  { right: `-${offset}px`, top: `calc(50% - ${offset}px)`, cursor: 'ew-resize' },
    se: { right: `-${offset}px`, bottom: `-${offset}px`, cursor: 'nwse-resize' },
    s:  { left: `calc(50% - ${offset}px)`, bottom: `-${offset}px`, cursor: 'ns-resize' },
    sw: { left: `-${offset}px`, bottom: `-${offset}px`, cursor: 'nesw-resize' },
    w:  { left: `-${offset}px`, top: `calc(50% - ${offset}px)`, cursor: 'ew-resize' },
  }
  return { ...baseStyle, ...positions[pos] }
}
</script>

<template>
  <teleport to="body">
    <div
      v-if="visible"
      class="fixed inset-0 bg-slate-900/95 z-[100] flex flex-col"
    >
      <!-- 顶部工具栏 -->
      <div class="flex items-center justify-between px-6 py-4">
        <button
          class="text-white/60 text-[10px] font-bold tracking-widest"
          @click="close"
        >
          取消
        </button>
        <h3 class="text-white font-black text-sm tracking-tight">{{ isCreating ? '拖动鼠标绘制区域' : '调整裁剪区域' }}</h3>
        <button
          class="bg-blue-600 text-white px-6 py-2 rounded-full font-black text-sm tracking-widest shadow-lg active:scale-95 transition-all"
          @click="confirm"
        >
          完成
        </button>
      </div>

      <div class="flex-1 flex flex-col items-center justify-center px-6 pb-6">
        <!-- 图片容器 -->
        <div
          ref="containerEl"
          class="relative w-full max-w-md aspect-square border-2 border-white/20 rounded-3xl overflow-hidden touch-none select-none"
          :class="isCreating ? 'cursor-crosshair' : 'cursor-default'"
          @pointerdown="onPointerDown($event, MODE.CREATE)"
          @touchstart="onTouchStart"
          @touchmove="onTouchMove"
        >
          <!-- 底图 -->
          <img
            ref="imgEl"
            :src="src"
            alt="裁剪预览"
            class="w-full h-full object-contain pointer-events-none origin-center"
            :style="imgStyle"
            draggable="false"
          />
          
          <!-- 裁剪框阴影遮罩（高亮显示选中区域） -->
          <div 
            class="absolute inset-0 pointer-events-none transition-opacity"
            :class="isCreating ? 'opacity-30' : 'opacity-60'"
            style="background: rgba(15,23,42,0.7);"
          ></div>
          
          <!-- 裁剪框 -->
          <div
            v-show="!isCreating"
            class="absolute border-2 border-blue-500 shadow-[0_0_0_9999px_rgba(15,23,42,0.6)] cursor-move"
            :style="cropStyle"
            @pointerdown.stop="onPointerDown($event, MODE.MOVE)"
          >
            <!-- 8方向调整手柄：四角 + 四边 -->
            <div :style="handleStyle('nw')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'nw')"></div>
            <div :style="handleStyle('n')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'n')"></div>
            <div :style="handleStyle('ne')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'ne')"></div>
            <div :style="handleStyle('e')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'e')"></div>
            <div :style="handleStyle('se')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'se')"></div>
            <div :style="handleStyle('s')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 's')"></div>
            <div :style="handleStyle('sw')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'sw')"></div>
            <div :style="handleStyle('w')" @pointerdown.stop="onPointerDown($event, MODE.RESIZE, 'w')"></div>
            
            <!-- 中央拖动区域提示 -->
            <div class="absolute inset-2 border border-dashed border-white/30 pointer-events-none rounded-xl flex items-center justify-center">
              <span class="text-white/40 text-[10px] font-bold tracking-widest">拖动此处移动</span>
            </div>
          </div>
        </div>

        <!-- 操作提示 -->
        <p class="text-white/50 text-[10px] font-bold tracking-wider mt-6 text-center">
          {{ isCreating ? '松开鼠标完成绘制' : '点击图片重新绘制 · 拖中心移动 · 拖白点调整大小 · 双指缩放' }}
        </p>
        
        <!-- 放大查看按钮 -->
        <button
          class="mt-3 px-4 py-2 bg-white/10 text-white rounded-full text-[10px] font-bold tracking-widest active:scale-95 transition-all"
          @click="openPreview"
        >
          点击放大查看原图
        </button>
      </div>

      <!-- 底部缩放控制栏 -->
      <div class="flex items-center justify-center gap-6 pb-10">
        <button
          class="w-12 h-12 bg-white/10 text-white rounded-full flex items-center justify-center active:scale-90 transition-transform"
          @click="zoomOut"
        >
          <ZoomOut :size="20" />
        </button>
        <div class="text-white/80 text-xs font-bold w-16 text-center">
          {{ Math.round(scale * 100) }}%
        </div>
        <button
          class="w-12 h-12 bg-white/10 text-white rounded-full flex items-center justify-center active:scale-90 transition-transform"
          @click="zoomIn"
        >
          <ZoomIn :size="20" />
        </button>
        <button
          class="w-12 h-12 bg-white/10 text-white rounded-full flex items-center justify-center active:scale-90 transition-transform ml-4"
          @click="reset"
        >
          <Maximize2 :size="18" />
        </button>
      </div>

      <!-- 全屏放大预览遮罩 -->
      <teleport to="body">
        <div
          v-if="showFullPreview"
          class="fixed inset-0 bg-black/95 z-[200] flex items-center justify-center"
          @click="closePreview"
        >
          <img :src="src" class="max-w-[95vw] max-h-[90vh] object-contain" alt="放大预览" />
          <button
            class="absolute top-6 right-6 w-10 h-10 bg-white/20 text-white rounded-full flex items-center justify-center text-lg font-bold active:scale-90"
            @click.stop="closePreview"
          >
            ✕
          </button>
        </div>
      </teleport>
    </div>
  </teleport>
</template>
