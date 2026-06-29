import { defineStore } from 'pinia'
import { getMySpace, updateConfig as apiUpdateConfig, getCurrentMotto } from '../api/myspace'
import { resolveFileUrl } from '../utils/request'

// 全局个性化配置 Store（名言 + AI 思考开关）
// 默认值与后端 application.yml 中 motto/ai 默认配置保持一致
export const useConfigStore = defineStore('config', {
  state: () => ({
    // 是否已加载过一次
    loaded: false,
    // 学生信息
    name: '杜博容',
    grade: '三年级',
    avatar: '/errorbook/avatar.jpg', // 默认头像（打包到 public 目录），由后端返回的 avatarUrl 经 resolveFileUrl 处理后覆盖
    // 统计数据
    totalQuestions: 0,
    pendingReview: 0,
    masteredCount: 0,
    // 名言配置
    showMotto: true,
    mottoMode: '随机', // 随机 / 自定义
    customMottos: ['好好学习，天天向上', '书山有路勤为径'],
    mottoFontSize: '适中', // 小字 / 适中
    mottoTextAlign: '居中', // 居左 / 居中
    // 爸爸提示字体大小
    dadTipFontSize: '中', // 小 / 中 / 大
    // AI 思考开关
    showAiThought: false,
    // OCR确认开关（默认开启）
    requireOcrConfirm: true,
    // 当前展示的名言文本
    currentMotto: '书山有路勤为径，学海无涯苦作舟。',
  }),
  getters: {
    // 是否显示名言
    shouldShowMotto: (state) => state.showMotto,
    // 名言字号 class
    mottoFontClass: (state) => (state.mottoFontSize === '小字' ? 'text-[9px]' : 'text-[10px]'),
    // 名言对齐 class
    mottoAlignClass: (state) => (state.mottoTextAlign === '居左' ? 'text-left' : 'text-center'),
  },
  actions: {
    // 拉取我的空间数据并初始化
    async load() {
      if (this.loaded) return
      try {
        const data = await getMySpace()
        if (!data) return
        this.name = data.name || this.name
        this.grade = data.grade || this.grade
        const resolvedAvatar = resolveFileUrl(data.avatarUrl)
        this.avatar = resolvedAvatar || this.avatar
        this.totalQuestions = data.totalQuestions ?? 0
        this.pendingReview = data.pendingReview ?? 0
        this.masteredCount = data.masteredCount ?? 0
        const cfg = data.userConfig || {}
        if (cfg.showMotto !== undefined) this.showMotto = !!cfg.showMotto
        if (cfg.mottoMode) this.mottoMode = cfg.mottoMode
        if (Array.isArray(cfg.customMottos)) this.customMottos = cfg.customMottos
        if (cfg.mottoFontSize) this.mottoFontSize = cfg.mottoFontSize
        if (cfg.mottoTextAlign) this.mottoTextAlign = cfg.mottoTextAlign
        if (cfg.dadTipFontSize) this.dadTipFontSize = cfg.dadTipFontSize
        if (cfg.showAiThought !== undefined) this.showAiThought = !!cfg.showAiThought
        if (cfg.requireOcrConfirm !== undefined) this.requireOcrConfirm = !!cfg.requireOcrConfirm
        this.loaded = true
        // 加载完成后异步刷新名言
        this.refreshMotto()
      } catch (e) {
        // 静默失败，使用默认值
        console.warn('加载个性化配置失败', e)
      }
    },
    // 刷新当前展示名言
    async refreshMotto() {
      if (!this.showMotto) {
        this.currentMotto = ''
        return
      }
      try {
        const text = await getCurrentMotto()
        if (typeof text === 'string') this.currentMotto = text
      } catch (e) {
        console.warn('加载名言失败', e)
      }
    },
    // 更新名言配置（同时持久化到后端）
    async updateMottoConfig(partial) {
      Object.assign(this, partial)
      const cfg = {
        showMotto: this.showMotto,
        mottoMode: this.mottoMode,
        customMottos: this.customMottos,
        mottoFontSize: this.mottoFontSize,
        mottoTextAlign: this.mottoTextAlign,
        dadTipFontSize: this.dadTipFontSize,
        showAiThought: this.showAiThought,
        requireOcrConfirm: this.requireOcrConfirm,
      }
      try {
        await apiUpdateConfig(cfg)
      } catch (e) {
        console.warn('保存配置失败', e)
      }
      // 配置变更后刷新名言
      this.refreshMotto()
    },
    // 切换 AI 思考开关
    async toggleAiThought(val) {
      this.showAiThought = val
      const cfg = {
        showMotto: this.showMotto,
        mottoMode: this.mottoMode,
        customMottos: this.customMottos,
        mottoFontSize: this.mottoFontSize,
        mottoTextAlign: this.mottoTextAlign,
        dadTipFontSize: this.dadTipFontSize,
        showAiThought: this.showAiThought,
        requireOcrConfirm: this.requireOcrConfirm,
      }
      try {
        await apiUpdateConfig(cfg)
      } catch (e) {
        console.warn('保存配置失败', e)
      }
    },
    // 切换 OCR 确认开关
    async toggleOcrConfirm(val) {
      this.requireOcrConfirm = val
      const cfg = {
        showMotto: this.showMotto,
        mottoMode: this.mottoMode,
        customMottos: this.customMottos,
        mottoFontSize: this.mottoFontSize,
        mottoTextAlign: this.mottoTextAlign,
        dadTipFontSize: this.dadTipFontSize,
        showAiThought: this.showAiThought,
        requireOcrConfirm: this.requireOcrConfirm,
      }
      try {
        await apiUpdateConfig(cfg)
      } catch (e) {
        console.warn('保存配置失败', e)
      }
    },
    // 清空自定义名言
    async clearCustomMottos() {
      this.customMottos = []
      await this.updateMottoConfig({ customMottos: [] })
    },
  },
})
