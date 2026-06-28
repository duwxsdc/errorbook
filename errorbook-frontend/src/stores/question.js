import { defineStore } from 'pinia'

// 错题 Store：当前详情 + 列表筛选条件
export const useQuestionStore = defineStore('question', {
  state: () => ({
    detail: null,
    filter: {
      subject: '',
      statusCode: '',
      keyword: '',
      page: 1,
      size: 20,
    },
  }),
  actions: {
    setDetail(d) {
      this.detail = d
    },
    setFilter(patch) {
      this.filter = { ...this.filter, ...patch }
    },
    resetFilter() {
      this.filter = { subject: '', statusCode: '', keyword: '', page: 1, size: 20 }
    },
  },
})
