<script setup lang="ts">
import { useRoute } from 'vue-router'
import BlankLayout from '@/core/layouts/BlankLayout.vue'
import { ExceptionPage } from '@/core/components'

defineOptions({ name: 'ServerError' })

const route = useRoute()
</script>

<template>
  <BlankLayout>
    <div class="p-4 h-screen">
      <ExceptionPage :status="500" :path="route.fullPath" trace-id="req_500a7b12" />
    </div>
  </BlankLayout>
</template>
