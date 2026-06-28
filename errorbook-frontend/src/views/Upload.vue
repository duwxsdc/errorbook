<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { Camera, Image as ImageIcon, ChevronLeft, Loader2 } from 'lucide-vue-next'
import { showToast } from 'vant'
import { uploadImage, analyzeQuestion } from '../api/upload'
import ImageWithFallback from '../components/ImageWithFallback.vue'

const router = useRouter()

const subjects = ['语文', '数学', '英语', '科学']
const scenarios = ['日常作业', '单元试卷', '随堂练习']

const subject = ref('数学')
const scenario = ref('日常作业')
const isUploading = ref(false)
const preview = ref(null)
const selectedFile = ref(null)

// 选择文件 → 生成本地预览
function handleFileChange(e) {
  const file = e.target.files && e.target.files[0]
  if (file) {
    selectedFile.value = file
    const reader = new FileReader()
    reader.onload = (ev) => {
      preview.value = ev.target.result
    }
    reader.readAsDataURL(file)
  }
  // 清空 input value，允许重复选择同一文件
  e.target.value = ''
}

function clearPreview() {
  preview.value = null
  selectedFile.value = null
}

// 提交：先上传图片拿 fileKey，再触发 AI 解析，成功后跳详情
async function handleUpload() {
  if (!selectedFile.value) {
    showToast('请先上传错题图片')
    return
  }
  isUploading.value = true
  try {
    const uploadRes = await uploadImage(selectedFile.value)
    const fileKey = uploadRes?.fileKey
    if (!fileKey) {
      showToast('文件上传失败')
      return
    }
    const analyzeRes = await analyzeQuestion({
      fileKey,
      subject: subject.value,
      scenario: scenario.value,
    })
    const questionId = analyzeRes?.questionId
    if (!questionId) {
      showToast('AI 解析未返回结果')
      return
    }
    showToast({ message: '解析完成', position: 'bottom' })
    router.replace(`/detail/${questionId}`)
  } catch (e) {
    // 响应拦截器已统一 Toast
  } finally {
    isUploading.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-white pb-20">
    <header class="px-5 py-4 flex items-center gap-4 sticky top-0 bg-white z-10">
      <button @click="router.back()"><ChevronLeft :size="24" /></button>
      <h1 class="text-lg font-bold">拍照传错题</h1>
    </header>

    <div class="px-5 space-y-8 mt-4">
      <p class="text-gray-500 text-sm">拍照上传作业/试卷错题，AI自动整理解析</p>

      <!-- Upload Area -->
      <div class="relative aspect-video rounded-3xl bg-gray-50 border-2 border-dashed border-gray-200 flex flex-col items-center justify-center gap-4 overflow-hidden group">
        <ImageWithFallback v-if="preview" :src="preview" alt="preview" class="w-full h-full object-contain" />
        <div v-else class="flex gap-4">
          <label class="flex flex-col items-center gap-2 cursor-pointer transition-transform active:scale-95">
            <div class="w-16 h-16 rounded-full bg-blue-600 text-white flex items-center justify-center shadow-lg shadow-blue-200">
              <Camera :size="32" />
            </div>
            <span class="text-xs font-medium text-gray-600">拍照上传</span>
            <input type="file" accept="image/*" capture="environment" class="hidden" @change="handleFileChange" />
          </label>
          <label class="flex flex-col items-center gap-2 cursor-pointer transition-transform active:scale-95">
            <div class="w-16 h-16 rounded-full bg-gray-200 text-gray-600 flex items-center justify-center">
              <ImageIcon :size="32" />
            </div>
            <span class="text-xs font-medium text-gray-600">相册选择</span>
            <input type="file" accept="image/*" class="hidden" @change="handleFileChange" />
          </label>
        </div>
        <button
          v-if="preview"
          class="absolute top-2 right-2 bg-black/50 text-white p-2 rounded-full backdrop-blur-md text-xs"
          @click="clearPreview"
        >
          重新上传
        </button>
      </div>

      <!-- Form Selection -->
      <div class="space-y-6">
        <div class="space-y-3">
          <h3 class="font-bold text-gray-800 text-sm">选择学科</h3>
          <div class="flex flex-wrap gap-2">
            <button
              v-for="s in subjects"
              :key="s"
              class="px-6 py-2 rounded-full text-sm font-medium transition-all"
              :class="subject === s ? 'bg-blue-600 text-white' : 'bg-gray-100 text-gray-500'"
              @click="subject = s"
            >
              {{ s }}
            </button>
          </div>
        </div>

        <div class="space-y-3">
          <h3 class="font-bold text-gray-800 text-sm">出现场景</h3>
          <div class="flex flex-wrap gap-2">
            <button
              v-for="s in scenarios"
              :key="s"
              class="px-6 py-2 rounded-full text-sm font-medium transition-all"
              :class="scenario === s ? 'bg-blue-600 text-white' : 'bg-gray-100 text-gray-500'"
              @click="scenario = s"
            >
              {{ s }}
            </button>
          </div>
        </div>
      </div>

      <!-- Submit -->
      <div class="pt-4">
        <button
          :disabled="isUploading || !preview"
          class="w-full py-4 rounded-2xl font-bold flex items-center justify-center gap-2 shadow-lg transition-all disabled:cursor-not-allowed"
          :class="preview ? 'bg-blue-600 text-white shadow-blue-200' : 'bg-gray-200 text-gray-400'"
          @click="handleUpload"
        >
          <template v-if="isUploading">
            <Loader2 class="animate-spin" :size="18" />
            正在智能解析...
          </template>
          <template v-else>开始AI解析错题</template>
        </button>
      </div>
    </div>

    <!-- AI 解析 Loading 弹窗 -->
    <transition name="fade">
      <div v-if="isUploading" class="fixed inset-0 bg-black/60 z-[100] flex items-center justify-center p-10">
        <div class="bg-white rounded-3xl p-8 w-full max-w-xs text-center space-y-4">
          <div class="relative w-20 h-20 mx-auto">
            <Loader2 class="w-full h-full text-blue-600 animate-spin" />
            <div class="absolute inset-0 flex items-center justify-center text-blue-600 font-bold text-xs uppercase">AI</div>
          </div>
          <div>
            <h4 class="font-bold text-lg">AI正在深度解析</h4>
            <p class="text-gray-500 text-xs mt-1">正在识别题目、拆解知识点...</p>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>
