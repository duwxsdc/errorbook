<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import {
  Camera,
  Image as ImageIcon,
  Check,
  Loader2,
  Scissors,
  RotateCcw,
  Plus,
  Trash2,
  Edit3,
} from 'lucide-vue-next'
import { dadTip } from '../utils/dadTip'
import { uploadImage, analyzeQuestion, ocrOnly } from '../api/upload'
import { useConfigStore } from '../stores/config'
import ImageWithFallback from '../components/ImageWithFallback.vue'
import GlobalBack from '../components/GlobalBack.vue'
import CropDialog from '../components/CropDialog.vue'
import { cleanLatex } from '../utils/latexClean'

const router = useRouter()
const config = useConfigStore()

const subjects = ['语文', '数学', '英语', '科学']
const scenarios = ['日常作业', '单元试卷', '随堂练习']

const subject = ref('数学')
const scenario = ref('日常作业')
const isUploading = ref(false)
const preview = ref(null)
const selectedFile = ref(null)

// 裁剪弹窗显示控制
const showCrop = ref(false)

// 多题目裁剪区域列表（支持批量解析）
const cropAreas = ref([])
// 解析结果列表
const parsedQuestions = ref([])

// OCR确认环节状态
const showOcrConfirm = ref(false)
const ocrText = ref('')
const currentFileKey = ref('')
const currentCropArea = ref(null)

// 计算属性：是否有已添加的裁剪区域
const hasCropAreas = computed(() => cropAreas.value.length > 0)

// 选择文件 → 生成本地预览
function handleFileChange(e) {
  const file = e.target.files && e.target.files[0]
  if (file) {
    selectedFile.value = file
    const reader = new FileReader()
    reader.onload = (ev) => {
      preview.value = ev.target.result
      // 重置裁剪区域
      cropAreas.value = []
      parsedQuestions.value = []
    }
    reader.readAsDataURL(file)
  }
  e.target.value = ''
}

function clearPreview() {
  preview.value = null
  selectedFile.value = null
  cropAreas.value = []
  parsedQuestions.value = []
}

// 打开裁剪弹窗添加新题目
function openCropDialog() {
  showCrop.value = true
}

// 裁剪回调：添加新的裁剪区域
function onCrop(payload) {
  const newCrop = {
    x: payload.x,
    y: payload.y,
    width: payload.width,
    height: payload.height,
    previewUrl: payload.previewUrl,
  }
  cropAreas.value.push(newCrop)
  dadTip(`已添加第 ${cropAreas.value.length} 道题目`)
}

// 删除指定裁剪区域（删除后剩余自动重新排列编号）
function removeCropArea(index) {
  cropAreas.value.splice(index, 1)
}

// 点击放大查看裁剪区域原图
const previewCropUrl = ref('')
function openCropPreview(url) {
  previewCropUrl.value = url
}
function closeCropPreview() {
  previewCropUrl.value = ''
}

// 批量提交：依次解析所有裁剪区域
async function handleUpload() {
  if (!selectedFile.value) {
    dadTip('请先上传错题图片', { type: 'warning' })
    return
  }
  
  isUploading.value = true
  parsedQuestions.value = []
  
  try {
    // 先上传原始图片
    const uploadRes = await uploadImage(selectedFile.value)
    const fileKey = uploadRes?.fileKey
    if (!fileKey) {
      dadTip('文件上传失败', { type: 'error' })
      return
    }
    
    // 如果没有裁剪区域，整图解析
    if (cropAreas.value.length === 0) {
      // OCR确认环节：先执行OCR，让用户确认
      if (config.requireOcrConfirm) {
        currentFileKey.value = fileKey
        currentCropArea.value = null
        const ocrRes = await ocrOnly(fileKey, null)
        ocrText.value = ocrRes?.ocrText || ''
        showOcrConfirm.value = true
        isUploading.value = false
        return
      }
      
      const analyzeRes = await analyzeQuestion({
        fileKey,
        subject: subject.value,
        scenario: scenario.value,
        cropArea: null,
      })
      const questionId = analyzeRes?.questionId
      if (questionId) {
        dadTip('解析完成', { type: 'success' })
        router.replace(`/detail/${questionId}`)
      } else {
        dadTip('解析未返回结果', { type: 'warning' })
      }
      return
    }
    
    // 多题目批量解析：暂不支持OCR确认（直接解析）
    for (let i = 0; i < cropAreas.value.length; i++) {
      const crop = cropAreas.value[i]
      try {
        const analyzeRes = await analyzeQuestion({
          fileKey,
          subject: subject.value,
          scenario: scenario.value,
          cropArea: { x: crop.x, y: crop.y, width: crop.width, height: crop.height },
        })
        if (analyzeRes?.questionId) {
          parsedQuestions.value.push({
            index: i + 1,
            questionId: analyzeRes.questionId,
            success: true,
          })
        } else {
          parsedQuestions.value.push({
            index: i + 1,
            success: false,
            error: '解析未返回结果',
          })
        }
      } catch (e) {
        parsedQuestions.value.push({
          index: i + 1,
          success: false,
          error: e.message || '解析失败',
        })
      }
    }
    
    const successCount = parsedQuestions.value.filter(q => q.success).length
    dadTip(`成功解析 ${successCount}/${cropAreas.value.length} 道题目`, { type: 'success' })
    
    // 跳转到第一道成功的题目详情
    const firstSuccess = parsedQuestions.value.find(q => q.success)
    if (firstSuccess) {
      router.replace(`/detail/${firstSuccess.questionId}`)
    }
  } catch (e) {
    // 响应拦截器已统一 Toast
  } finally {
    isUploading.value = false
  }
}

// OCR确认后提交分析
async function confirmOcrAndAnalyze() {
  showOcrConfirm.value = false
  isUploading.value = true
  
  try {
    const analyzeRes = await analyzeQuestion({
      fileKey: currentFileKey.value,
      subject: subject.value,
      scenario: scenario.value,
      cropArea: currentCropArea.value,
      userOcrText: ocrText.value,
    })
    const questionId = analyzeRes?.questionId
    if (questionId) {
      dadTip('解析完成', { type: 'success' })
      router.replace(`/detail/${questionId}`)
    } else {
      dadTip('解析未返回结果', { type: 'warning' })
    }
  } catch (e) {
    // 响应拦截器已统一 Toast
  } finally {
    isUploading.value = false
  }
}

// 取消OCR确认
function cancelOcrConfirm() {
  showOcrConfirm.value = false
  ocrText.value = ''
  currentFileKey.value = ''
  currentCropArea.value = null
}
</script>

<template>
  <div class="min-h-screen bg-white pb-32">
    <div class="px-5">
      <GlobalBack title="上传错题" />
    </div>

    <div class="px-6 space-y-8 mt-2">
      <div class="space-y-1">
        <h2 class="text-xl font-black text-slate-900 tracking-tight">记录新的错题</h2>
        <p class="text-slate-400 text-xs font-medium tracking-wider">拍照或选择相册中的题目图片</p>
      </div>

      <!-- 预览区域：展示原图，裁剪后在上方叠加显示裁剪子图列表 -->
      <div
        class="relative aspect-video rounded-[32px] bg-slate-50 border-2 border-dashed border-slate-100 overflow-hidden"
      >
        <!-- 原图预览（始终显示） -->
        <ImageWithFallback
          v-if="preview"
          :src="preview"
          alt="预览图片"
          class="w-full h-full object-contain"
        />
        <!-- 初始状态：选择文件 -->
        <template v-else>
          <div class="absolute inset-0 flex flex-col items-center justify-center gap-4">
            <div class="flex gap-6">
              <label class="flex flex-col items-center gap-2 cursor-pointer active:scale-95 transition-transform">
                <div class="w-16 h-16 rounded-[24px] bg-slate-900 text-white flex items-center justify-center shadow-lg shadow-slate-200">
                  <Camera :size="28" />
                </div>
                <span class="text-[10px] font-black text-slate-400 tracking-widest">拍照录入</span>
                <input type="file" accept="image/*" capture="environment" class="hidden" @change="handleFileChange" />
              </label>
              <label class="flex flex-col items-center gap-2 cursor-pointer active:scale-95 transition-transform">
                <div class="w-16 h-16 rounded-[24px] bg-white border border-slate-100 text-slate-600 flex items-center justify-center shadow-sm">
                  <ImageIcon :size="28" />
                </div>
                <span class="text-[10px] font-black text-slate-400 tracking-widest">相册选择</span>
                <input type="file" accept="image/*" class="hidden" @change="handleFileChange" />
              </label>
            </div>
          </div>
        </template>

        <div v-if="preview" class="absolute top-4 right-4 flex gap-2 z-20">
          <!-- 裁剪按钮 -->
          <button
            class="bg-blue-600 text-white p-3 rounded-2xl shadow-sm active:scale-90 transition-all"
            @click="openCropDialog"
            title="开始裁剪"
          >
            <Scissors :size="18" />
          </button>
          <!-- 添加更多裁剪区域 -->
          <button
            v-if="cropAreas.length > 0"
            class="bg-blue-500 text-white p-3 rounded-2xl shadow-sm active:scale-90 transition-all"
            @click="openCropDialog"
            title="添加更多题目"
          >
            <Plus :size="18" />
          </button>
          <!-- 清除所有 -->
          <button
            v-if="cropAreas.length > 0"
            class="bg-white/80 backdrop-blur-md text-slate-900 p-3 rounded-2xl shadow-sm border border-slate-100 active:scale-90 transition-all"
            @click="clearPreview"
            title="清除所有"
          >
            <RotateCcw :size="18" />
          </button>
        </div>

        <!-- 裁剪后：叠加显示裁剪子图列表 -->
        <div v-if="cropAreas.length > 0" class="absolute inset-0 p-3 pt-16 overflow-y-auto bg-gradient-to-br from-slate-50/90 to-blue-50/90 z-10">
          <div class="flex items-center justify-between mb-2">
            <h4 class="text-[10px] font-black text-blue-600 tracking-widest">已裁剪题目 ({{ cropAreas.length }})</h4>
            <span class="text-[9px] text-slate-400 font-bold">点击 + 继续添加</span>
          </div>
          <div class="grid grid-cols-2 gap-2">
            <div
              v-for="(crop, index) in cropAreas"
              :key="index"
              class="relative bg-white rounded-xl overflow-hidden border-2 border-blue-200 shadow-sm"
            >
              <img
                :src="crop.previewUrl"
                class="w-full h-24 object-contain bg-slate-50 cursor-pointer"
                :alt="'第' + (index + 1) + '题'"
                @click="openCropPreview(crop.previewUrl)"
              />
              <div class="absolute top-1 left-1 bg-blue-600 text-white text-[9px] font-black px-1.5 py-0.5 rounded">
                第 {{ index + 1 }} 题
              </div>
              <button
                class="absolute top-1 right-1 w-5 h-5 bg-rose-500 text-white rounded-full flex items-center justify-center"
                @click="removeCropArea(index)"
              >
                <Trash2 :size="10" />
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 表单选择 -->
      <div class="space-y-8">
        <div class="space-y-4">
          <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none px-1">选择对应学科</h3>
          <div class="flex flex-wrap gap-3">
            <button
              v-for="s in subjects"
              :key="s"
              class="px-6 py-3 rounded-2xl text-xs font-black transition-all border"
              :class="subject === s ? 'bg-slate-900 text-white border-slate-900 shadow-lg shadow-slate-200' : 'bg-white text-slate-400 border-slate-100'"
              @click="subject = s"
            >
              {{ s }}
            </button>
          </div>
        </div>

        <div class="space-y-4">
          <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none px-1">出现场景</h3>
          <div class="flex flex-wrap gap-3">
            <button
              v-for="s in scenarios"
              :key="s"
              class="px-6 py-3 rounded-2xl text-xs font-black transition-all border"
              :class="scenario === s ? 'bg-slate-900 text-white border-slate-900 shadow-lg shadow-slate-200' : 'bg-white text-slate-400 border-slate-100'"
              @click="scenario = s"
            >
              {{ s }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 底部提交按钮 -->
    <div class="fixed bottom-0 left-0 right-0 p-6 bg-white/80 backdrop-blur-xl border-t border-slate-50 z-20">
      <button
        :disabled="isUploading || !preview"
        class="w-full py-5 rounded-[24px] font-black text-sm tracking-widest transition-all shadow-xl flex items-center justify-center gap-3"
        :class="preview ? 'bg-blue-600 text-white shadow-blue-200 active:scale-95' : 'bg-slate-100 text-slate-300 shadow-none'"
        @click="handleUpload"
      >
        <Loader2 v-if="isUploading" class="animate-spin" :size="18" />
        <Check v-else :size="20" :stroke-width="3" />
        {{ cropAreas.length > 0 ? `批量解析 (${cropAreas.length} 题)` : '开始智能解析' }}
      </button>
    </div>

    <!-- 裁剪弹窗 -->
    <CropDialog
      v-model:visible="showCrop"
      :src="preview"
      @confirm="onCrop"
      @cancel="showCrop = false"
    />

    <!-- 裁剪区域放大预览 -->
    <transition name="fade">
      <div
        v-if="previewCropUrl"
        class="fixed inset-0 bg-black/90 z-[130] flex items-center justify-center"
        @click="closeCropPreview"
      >
        <img :src="previewCropUrl" class="max-w-[95vw] max-h-[90vh] object-contain" alt="放大预览" />
        <button
          class="absolute top-6 right-6 w-10 h-10 bg-white/20 text-white rounded-full flex items-center justify-center text-lg font-bold active:scale-90"
          @click.stop="closeCropPreview"
        >
          ✕
        </button>
      </div>
    </transition>

    <!-- 解析中状态弹窗 -->
    <transition name="fade">
      <div
        v-if="isUploading"
        class="fixed inset-0 bg-slate-900/60 z-[110] flex items-center justify-center p-10 backdrop-blur-md"
      >
        <div class="bg-white rounded-[40px] p-10 w-full max-w-xs text-center space-y-6 shadow-2xl">
          <div class="relative w-20 h-20 mx-auto">
            <Loader2 class="w-full h-full text-blue-600 animate-spin" :stroke-width="1" />
            <div class="absolute inset-0 flex items-center justify-center text-slate-900 font-black text-xs">
              智
            </div>
          </div>
          <div>
            <h4 class="font-black text-xl tracking-tighter italic">深度解析中</h4>
            <p class="text-slate-400 text-[10px] font-bold tracking-widest mt-2">正在识别题目、拆解知识点...</p>
          </div>
        </div>
      </div>
    </transition>

    <!-- OCR确认弹窗 -->
    <transition name="fade">
      <div
        v-if="showOcrConfirm"
        class="fixed inset-0 bg-slate-900/60 z-[120] flex items-center justify-center p-6 backdrop-blur-md"
      >
        <div class="bg-white rounded-[32px] p-8 w-full max-w-md space-y-6 shadow-2xl">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 bg-blue-600 rounded-xl flex items-center justify-center">
              <Edit3 :size="20" class="text-white" />
            </div>
            <div>
              <h3 class="font-black text-lg text-slate-900">确认识别文本</h3>
              <p class="text-[10px] text-slate-400 font-bold">请检查并修正OCR识别结果</p>
            </div>
          </div>
          
          <div class="bg-slate-50 rounded-2xl p-4 border border-slate-100">
            <textarea
              :value="cleanLatex(ocrText)"
              @input="ocrText = $event.target.value"
              rows="8"
              class="w-full bg-transparent text-sm text-slate-700 font-medium leading-relaxed resize-none focus:outline-none"
              placeholder="识别文本..."
            />
          </div>
          
          <div class="flex gap-3">
            <button
              class="flex-1 py-4 bg-slate-100 text-slate-600 rounded-2xl font-black tracking-widest text-[11px] active:scale-95 transition-all"
              @click="cancelOcrConfirm"
            >
              取消
            </button>
            <button
              class="flex-1 py-4 bg-blue-600 text-white rounded-2xl font-black tracking-widest text-[11px] shadow-lg shadow-blue-200 active:scale-95 transition-all"
              @click="confirmOcrAndAnalyze"
            >
              确认并解析
            </button>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>
