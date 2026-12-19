import { defineAsyncComponent } from 'vue'

export const ProUpload = defineAsyncComponent(() => import('./ProUpload.vue'))
export type { UploadMode } from './ProUpload.vue'
