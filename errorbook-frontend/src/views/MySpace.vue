<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Edit3,
  Settings2,
  ShieldCheck,
  MessageSquareQuote,
  AlignLeft,
  AlignCenter,
  Trash2,
} from 'lucide-vue-next'
import { dadTip } from '../utils/dadTip'
import GlobalBack from '../components/GlobalBack.vue'
import ImageWithFallback from '../components/ImageWithFallback.vue'
import CropDialog from '../components/CropDialog.vue'
import { useConfigStore } from '../stores/config'
import { updateProfile, uploadAvatar } from '../api/myspace'
import { resolveFileUrl } from '../utils/request'

// 我的空间页面：学生名片 + 名言配置 + AI 思考开关 + 头像编辑
const config = useConfigStore()
const router = useRouter()

// 本地编辑态（与全局 store 同步，输入框等场景下先编辑后保存）
const editingName = ref(false)
const editingGrade = ref(false)
const localName = ref('')
const localGrade = ref('')

// 头像上传相关
const showAvatarCrop = ref(false)
const avatarPreview = ref('')
const avatarFile = ref(null)

onMounted(async () => {
  // 强制重新加载最新数据（避免主页跳转过来时显示旧值）
  config.loaded = false
  await config.load()
  localName.value = config.name
  localGrade.value = config.grade
})

watch(
  () => config.name,
  (v) => (localName.value = v),
)
watch(
  () => config.grade,
  (v) => (localGrade.value = v),
)

// 学期文案（基于年级固定显示，一期不做切换）
const semesterText = computed(() => `${config.grade} · 第二学期`)

// 编辑姓名/年级：失焦后调用后端更新接口
async function commitName() {
  editingName.value = false
  if (localName.value && localName.value !== config.name) {
    config.name = localName.value
    try {
      await updateProfile(config.name, config.grade)
    } catch (e) {
      console.warn('保存姓名失败', e)
    }
  }
}
async function commitGrade() {
  editingGrade.value = false
  if (localGrade.value && localGrade.value !== config.grade) {
    config.grade = localGrade.value
    try {
      await updateProfile(config.name, config.grade)
    } catch (e) {
      console.warn('保存年级失败', e)
    }
  }
}

// 名言总开关
async function toggleMotto(val) {
  await config.updateMottoConfig({ showMotto: val })
}

// 模式切换
async function selectMode(mode) {
  await config.updateMottoConfig({ mottoMode: mode })
}

// 自定义短句编辑
function updateCustomMotto(idx, val) {
  const next = [...config.customMottos]
  next[idx] = val
  config.customMottos = next
}
function removeCustomMotto(idx) {
  const next = config.customMottos.filter((_, i) => i !== idx)
  config.updateMottoConfig({ customMottos: next })
}
function addCustomMotto() {
  if (config.customMottos.length >= 3) return
  config.customMottos = [...config.customMottos, '']
}
async function clearCustomMottos() {
  await config.clearCustomMottos()
}

// 字号 / 对齐切换
async function selectFontSize(s) {
  await config.updateMottoConfig({ mottoFontSize: s })
}
async function selectAlign(a) {
  await config.updateMottoConfig({ mottoTextAlign: a })
}

// 爸爸提示字体大小切换
async function selectDadTipFontSize(s) {
  await config.updateMottoConfig({ dadTipFontSize: s })
}

// 预览：刷新一次名言
function previewMotto() {
  config.refreshMotto()
}

// AI 思考开关
async function toggleAiThought(val) {
  await config.toggleAiThought(val)
}

// OCR确认开关
async function toggleOcrConfirm(val) {
  await config.toggleOcrConfirm(val)
}

// 头像上传：选择图片后进入裁剪流程
function handleAvatarChange(e) {
  const file = e.target.files && e.target.files[0]
  if (file) {
    avatarFile.value = file
    const reader = new FileReader()
    reader.onload = (ev) => {
      avatarPreview.value = ev.target.result
      showAvatarCrop.value = true
    }
    reader.readAsDataURL(file)
  }
  e.target.value = ''
}

// 头像裁剪完成：上传并更新
async function onAvatarCrop(payload) {
  showAvatarCrop.value = false
  if (payload.previewUrl) {
    try {
      // 将裁剪后的数据URL转换为Blob
      const res = await fetch(payload.previewUrl)
      const blob = await res.blob()
      const file = new File([blob], 'avatar.png', { type: 'image/png' })
      
      const result = await uploadAvatar(file)
      if (result?.avatarUrl) {
        config.avatar = resolveFileUrl(result.avatarUrl)
        dadTip('头像更新成功', { type: 'success' })
      }
    } catch (e) {
      dadTip('头像上传失败', { type: 'error' })
    }
  }
}
</script>

<template>
  <div class="min-h-screen bg-slate-50/50 pb-32">
    <GlobalBack title="个人中心与偏好设置" />

    <div class="p-6 space-y-8">
      <!-- 学生名片 -->
      <section
        class="bg-white rounded-[40px] p-8 border border-slate-100 shadow-sm flex flex-col items-center text-center space-y-4"
      >
        <div class="relative">
          <div class="w-24 h-24 rounded-[32px] bg-slate-50 border border-slate-100 p-1">
            <ImageWithFallback :src="config.avatar" class="w-full h-full rounded-[28px]" />
          </div>
          <label class="absolute -bottom-2 -right-2 w-10 h-10 bg-blue-600 text-white rounded-2xl flex items-center justify-center shadow-lg shadow-blue-200 cursor-pointer active:scale-95 transition-transform">
            <Edit3 :size="18" />
            <input type="file" accept="image/*" class="hidden" @change="handleAvatarChange" />
          </label>
        </div>
        <div>
          <div class="flex items-center justify-center gap-2">
            <input
              v-if="editingName"
              v-model="localName"
              @blur="commitName"
              @keyup.enter="commitName"
              class="text-xl font-black text-slate-900 tracking-tight italic text-center bg-slate-50 rounded-lg px-2 py-1 outline-none w-32"
              placeholder="姓名"
            />
            <h2
              v-else
              class="text-xl font-black text-slate-900 tracking-tight italic cursor-pointer"
              @click="editingName = true"
            >
              {{ config.name }}同学
            </h2>
          </div>
          <div class="flex items-center justify-center gap-2 mt-1">
            <input
              v-if="editingGrade"
              v-model="localGrade"
              @blur="commitGrade"
              @keyup.enter="commitGrade"
              class="text-slate-400 text-[10px] font-bold tracking-widest text-center bg-slate-50 rounded px-2 py-0.5 outline-none w-20"
              placeholder="年级"
            />
            <p
              v-else
              class="text-slate-400 text-[10px] font-bold tracking-widest cursor-pointer"
              @click="editingGrade = true"
            >
              {{ semesterText }}
            </p>
          </div>
        </div>
      </section>

      <!-- 统计卡片 -->
      <section class="grid grid-cols-3 gap-3">
        <div class="bg-white rounded-[24px] p-4 border border-slate-100 shadow-sm text-center cursor-pointer hover:shadow-md transition-shadow" @click="router.push('/library')">
          <p class="text-slate-400 text-[10px] font-bold mb-1">总错题</p>
          <p class="text-2xl font-black text-slate-800 tracking-tight">{{ config.totalQuestions }}</p>
        </div>
        <div class="bg-white rounded-[24px] p-4 border border-slate-100 shadow-sm text-center cursor-pointer hover:shadow-md transition-shadow" @click="router.push('/review')">
          <p class="text-slate-400 text-[10px] font-bold mb-1">待复习</p>
          <p class="text-2xl font-black text-rose-500 tracking-tight">{{ config.pendingReview }}</p>
        </div>
        <div class="bg-white rounded-[24px] p-4 border border-slate-100 shadow-sm text-center cursor-pointer hover:shadow-md transition-shadow" @click="router.push({ path: '/library', query: { proficiency: 'MASTERED' } })">
          <p class="text-slate-400 text-[10px] font-bold mb-1">已掌握</p>
          <p class="text-2xl font-black text-emerald-500 tracking-tight">{{ config.masteredCount }}</p>
        </div>
      </section>

      <!-- 励志名言设置模块 -->
      <section class="space-y-4">
        <div class="flex items-center gap-2 px-1">
          <MessageSquareQuote :size="16" class="text-slate-400" />
          <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none">
            励志名言展示设置
          </h3>
        </div>

        <div
          class="bg-white rounded-[40px] border border-slate-100 shadow-sm overflow-hidden divide-y divide-slate-50"
        >
          <!-- 展示总开关 -->
          <div class="p-6 flex items-center justify-between">
            <div class="space-y-1">
              <p class="font-black text-slate-800 text-sm">页面顶部展示名言</p>
              <p class="text-[10px] text-slate-400 font-medium">开启后在各页导航栏下方显示激励短句</p>
            </div>
            <button
              class="w-12 h-7 rounded-full transition-colors relative"
              :class="config.showMotto ? 'bg-blue-600' : 'bg-slate-200'"
              @click="toggleMotto(!config.showMotto)"
            >
              <div
                class="absolute top-1 w-5 h-5 rounded-full bg-white shadow-sm transition-transform"
                :class="config.showMotto ? 'left-6' : 'left-1'"
              ></div>
            </button>
          </div>

          <template v-if="config.showMotto">
            <!-- 模式选择 -->
            <div class="p-6 space-y-4">
              <p class="text-[10px] font-black text-slate-400 tracking-widest">内容模式</p>
              <div class="flex gap-3">
                <button
                  v-for="m in ['网络随机', '自定义固定']"
                  :key="m"
                  class="flex-1 py-3 rounded-2xl text-[10px] font-black transition-all"
                  :class="
                    (config.mottoMode === '随机' && m.includes('随机')) ||
                    (config.mottoMode === '自定义' && m.includes('自定义'))
                      ? 'bg-slate-900 text-white shadow-lg'
                      : 'bg-slate-50 text-slate-400 border border-slate-100'
                  "
                  @click="selectMode(m.includes('随机') ? '随机' : '自定义')"
                >
                  {{ m }}
                </button>
              </div>
            </div>

            <!-- 自定义输入框 -->
            <div v-if="config.mottoMode === '自定义'" class="p-6 space-y-4">
              <p class="text-[10px] font-black text-slate-400 tracking-widest flex justify-between">
                <span>自定义短句</span>
                <span>{{ config.customMottos.length }}/3</span>
              </p>
              <div
                v-for="(m, i) in config.customMottos"
                :key="i"
                class="flex gap-2"
              >
                <input
                  type="text"
                  :value="m"
                  @input="updateCustomMotto(i, $event.target.value)"
                  class="flex-1 bg-slate-50 border border-slate-100 rounded-xl px-4 py-3 text-xs font-bold text-slate-600 focus:ring-1 focus:ring-blue-100 outline-none"
                  placeholder="请输入名言短句"
                />
                <button
                  class="text-rose-400 p-2"
                  @click="removeCustomMotto(i)"
                >
                  <Trash2 :size="16" />
                </button>
              </div>
              <button
                v-if="config.customMottos.length < 3"
                class="w-full py-3 border border-dashed border-slate-200 rounded-xl text-[10px] font-black text-slate-400 tracking-widest active:bg-slate-50 transition-all"
                @click="addCustomMotto"
              >
                + 添加新名言
              </button>
            </div>

            <!-- 样式设置 -->
            <div class="p-6 space-y-6">
              <div class="flex items-center justify-between">
                <p class="text-[10px] font-black text-slate-400 tracking-widest">字体大小</p>
                <div class="flex bg-slate-50 p-1 rounded-xl">
                  <button
                    v-for="s in ['小字', '适中']"
                    :key="s"
                    class="px-4 py-1.5 rounded-lg text-[10px] font-black transition-all"
                    :class="
                      config.mottoFontSize === s
                        ? 'bg-white text-slate-900 shadow-sm'
                        : 'text-slate-400'
                    "
                    @click="selectFontSize(s)"
                  >
                    {{ s }}
                  </button>
                </div>
              </div>
              <div class="flex items-center justify-between">
                <p class="text-[10px] font-black text-slate-400 tracking-widest">文字对齐</p>
                <div class="flex gap-2">
                  <button
                    class="p-2 rounded-lg"
                    :class="
                      config.mottoTextAlign === '居左'
                        ? 'bg-slate-900 text-white'
                        : 'bg-slate-50 text-slate-400'
                    "
                    @click="selectAlign('居左')"
                  >
                    <AlignLeft :size="16" />
                  </button>
                  <button
                    class="p-2 rounded-lg"
                    :class="
                      config.mottoTextAlign === '居中'
                        ? 'bg-slate-900 text-white'
                        : 'bg-slate-50 text-slate-400'
                    "
                    @click="selectAlign('居中')"
                  >
                    <AlignCenter :size="16" />
                  </button>
                </div>
              </div>
            </div>

            <!-- 功能按钮 -->
            <div class="p-6 flex gap-3">
              <button
                class="flex-1 py-4 bg-rose-50 text-rose-500 rounded-2xl text-[10px] font-black tracking-widest active:scale-95 transition-all"
                @click="clearCustomMottos"
              >
                清空内容
              </button>
              <button
                class="flex-1 py-4 bg-blue-600 text-white rounded-2xl text-[10px] font-black tracking-widest shadow-lg shadow-blue-200 active:scale-95 transition-all"
                @click="previewMotto"
              >
                预览效果
              </button>
            </div>
          </template>
        </div>
      </section>

      <!-- AI 配置 -->
      <section class="space-y-4">
        <div class="flex items-center gap-2 px-1">
          <Settings2 :size="16" class="text-slate-400" />
          <h3 class="text-[11px] font-black text-slate-400 tracking-widest leading-none">
            全局解析配置
          </h3>
        </div>

        <div
          class="bg-white rounded-[40px] border border-slate-100 shadow-sm overflow-hidden divide-y divide-slate-50"
        >
          <div class="p-6 flex items-center justify-between">
            <div class="space-y-1">
              <p class="font-black text-slate-800 text-sm">解析中显示思考过程</p>
              <p class="text-[10px] text-slate-400 font-medium">开启后将展示推理逻辑</p>
            </div>
            <button
              class="w-12 h-7 rounded-full transition-colors relative"
              :class="config.showAiThought ? 'bg-blue-600' : 'bg-slate-200'"
              @click="toggleAiThought(!config.showAiThought)"
            >
              <div
                class="absolute top-1 w-5 h-5 rounded-full bg-white transition-transform"
                :class="config.showAiThought ? 'left-6' : 'left-1'"
              ></div>
            </button>
          </div>

          <div class="p-6 space-y-4">
            <div class="flex items-center justify-between">
              <p class="text-[10px] font-black text-slate-400 tracking-widest">爸爸提示字体</p>
              <div class="flex bg-slate-50 p-1 rounded-xl">
                <button
                  v-for="s in ['小', '中', '大']"
                  :key="s"
                  class="px-4 py-1.5 rounded-lg text-[10px] font-black transition-all"
                  :class="
                    config.dadTipFontSize === s
                      ? 'bg-white text-slate-900 shadow-sm'
                      : 'text-slate-400'
                  "
                  @click="selectDadTipFontSize(s)"
                >
                  {{ s }}
                </button>
              </div>
            </div>
          </div>

          <div class="p-6 flex items-center justify-between">
            <div class="space-y-1">
              <p class="font-black text-slate-800 text-sm">识别文本确认</p>
              <p class="text-[10px] text-slate-400 font-medium">开启后解析前需确认OCR识别结果</p>
            </div>
            <button
              class="w-12 h-7 rounded-full transition-colors relative"
              :class="config.requireOcrConfirm ? 'bg-blue-600' : 'bg-slate-200'"
              @click="toggleOcrConfirm(!config.requireOcrConfirm)"
            >
              <div
                class="absolute top-1 w-5 h-5 rounded-full bg-white shadow-sm transition-transform"
                :class="config.requireOcrConfirm ? 'left-6' : 'left-1'"
              ></div>
            </button>
          </div>
        </div>
      </section>

      <!-- 安全说明 -->
      <section
        class="bg-blue-50/50 rounded-[32px] p-6 border border-blue-100/50 flex items-start gap-4"
      >
        <ShieldCheck :size="20" class="text-blue-600 shrink-0" />
        <div class="space-y-2">
          <h4 class="text-[11px] font-black text-blue-600 tracking-widest">单账户数据保护</h4>
          <p class="text-blue-800/60 text-[10px] font-bold leading-relaxed">
            您的所有错题数据、解析记录及名言设置均已实现个人空间隔离，确保学习进度的私密性。
          </p>
        </div>
      </section>
    </div>

    <!-- 头像裁剪弹窗 -->
    <CropDialog
      v-if="showAvatarCrop"
      :src="avatarPreview"
      title="裁剪头像"
      :aspect-ratio="1"
      @confirm="onAvatarCrop"
      @cancel="showAvatarCrop = false"
    />
  </div>
</template>
