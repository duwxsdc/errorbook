<script setup>
// 增强复选框（1:1 复刻原型 CommonComponents.CustomCheckbox）
// 未勾选：白底+灰边；勾选：浅蓝填充+白色实心对勾
const props = defineProps({
  checked: { type: Boolean, default: false },
})
const emit = defineEmits(['update:checked', 'change'])

function toggle(e) {
  e.stopPropagation()
  const next = !props.checked
  emit('update:checked', next)
  emit('change', next)
}
</script>

<template>
  <div
    class="w-6 h-6 rounded-lg border-2 flex items-center justify-center transition-all"
    :class="checked
      ? 'bg-blue-600 border-blue-600 shadow-sm shadow-blue-100'
      : 'bg-white border-slate-200'"
    @click="toggle"
  >
    <div
      v-if="checked"
      class="w-3 h-3 border-r-2 border-b-2 border-white rotate-45 -mt-1"
    ></div>
  </div>
</template>
