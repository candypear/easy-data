<script setup lang="ts">
import { darkTheme, NConfigProvider } from 'naive-ui'
</script>

<template>
  <!-- 数据大屏独立锁定暗黑语义 Token 作用域 -->
  <NConfigProvider :theme="darkTheme">
    <div class="dark min-h-screen w-screen overflow-hidden bg-canvas text-fg">
      <slot />
    </div>
  </NConfigProvider>
</template>
