import { defineAsyncComponent } from 'vue'

/** 独立懒加载 @xyflow/vue + @dagrejs/dagre 组织架构画布 (chunk-org-chart) */
export const OrgChartCanvas = defineAsyncComponent(() => import('./OrgChartCanvasImpl.vue'))
export type { OrgTreeNode } from './OrgChartCanvasImpl.vue'
