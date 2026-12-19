import { defineAsyncComponent } from 'vue'

/** 独立懒加载 ECharts 5 图表组件 (chunk-echarts) */
export const ProChart = defineAsyncComponent(() => import('./ProChartImpl.vue'))

/** 纯轻量大屏自适应缩放容器（不引入 ECharts） */
export { default as ScaleScreen } from './ScaleScreen.vue'
