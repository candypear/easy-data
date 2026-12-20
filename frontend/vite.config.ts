import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [vue(), tailwindcss()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
      },
    },
    server: {
      port: 5173,
      proxy: {
        '/api': {
          target: env.VITE_API_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true,
        },
      },
    },
    build: {
      chunkSizeWarningLimit: 1200,
      rollupOptions: {
        output: {
          manualChunks(id) {
            if (
              id.includes('vite/preload-helper') ||
              id.includes('commonjsHelpers') ||
              id.includes('plugin-vue:export-helper')
            ) {
              return 'vendor-vue'
            }
            if (!id.includes('node_modules')) return undefined
            if (id.includes('w3c-keyname')) {
              return 'chunk-editor-shared'
            }
            if (id.includes('@tiptap') || id.includes('prosemirror')) {
              return 'chunk-tiptap'
            }
            if (id.includes('@codemirror/lang-sql') || id.includes('sql-formatter')) {
              return 'chunk-sql-editor'
            }
            if (id.includes('@codemirror') || id.includes('@lezer')) {
              return 'chunk-codemirror-core'
            }
            if (id.includes('md-editor-v3')) {
              return 'chunk-md-editor'
            }
            if (id.includes('echarts') || id.includes('zrender')) {
              return 'chunk-echarts'
            }
            if (id.includes('@xyflow') || id.includes('@dagrejs') || id.includes('html-to-image')) {
              return 'chunk-org-chart'
            }
            if (id.includes('exceljs')) {
              return 'chunk-excel'
            }
            if (id.includes('naive-ui')) {
              return 'vendor-naive'
            }
            if (
              id.includes('/vue/') ||
              id.includes('\\vue\\') ||
              id.includes('vue-router') ||
              id.includes('pinia') ||
              id.includes('vue-i18n') ||
              id.includes('@vueuse')
            ) {
              return 'vendor-vue'
            }
            return undefined
          },
        },
      },
    },
  }
})
