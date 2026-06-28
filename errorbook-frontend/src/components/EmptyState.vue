<script setup>
// 通用空状态：基于 Vant van-empty
defineProps({
  description: { type: String, default: '暂无数据' },
})
</script>

<template>
  <van-empty :description="description" />
</template>
