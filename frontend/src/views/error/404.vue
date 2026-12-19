<script setup lang="ts">
import { useRoute } from 'vue-router'
import { ExceptionPage, PageContainer } from '@/core/components'

defineOptions({ name: 'NotFound' })

const route = useRoute()
</script>

<template>
  <PageContainer full-height>
    <ExceptionPage :status="404" :path="route.fullPath" trace-id="req_404f1e29" />
  </PageContainer>
</template>
