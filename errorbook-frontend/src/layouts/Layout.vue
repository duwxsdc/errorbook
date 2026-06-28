<script setup>
import BottomNav from '../components/BottomNav.vue'
</script>

<template>
  <div class="min-h-screen bg-gray-50 flex flex-col max-w-md mx-auto relative shadow-xl overflow-hidden">
    <main class="flex-1 overflow-y-auto pb-24">
      <router-view v-slot="{ Component }">
        <keep-alive>
          <component :is="Component" />
        </keep-alive>
      </router-view>
    </main>
    <BottomNav />
  </div>
</template>
