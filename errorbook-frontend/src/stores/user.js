import { defineStore } from 'pinia'

// 用户 Store（一期单用户，固定三年级）
export const useUserStore = defineStore('user', {
  state: () => ({
    userId: 1,
    nickname: '小小学员',
    grade: '三年级',
    avatar: 'https://api.dicebear.com/7.x/avataaars/svg?seed=Felix',
  }),
})
