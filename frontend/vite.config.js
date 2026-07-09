import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd())
  
  return {
    plugins: [vue()],
    server: {
      host: '127.0.0.1',
      port: Number(env.VITE_PORT || process.env.FRONTEND_PORT || 8235),
      strictPort: true,
      proxy: {
        '/api': {
          target: env.VITE_API_URL || `http://localhost:${process.env.BACKEND_PORT || 8335}`,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/api/, '')
        }
      }
    },
    preview: {
      host: '127.0.0.1',
      port: Number(env.VITE_PORT || process.env.FRONTEND_PORT || 8235),
      strictPort: true
    },
    resolve: {
      alias: {
        '@': resolve(__dirname, 'src')
      }
    }
  }
})
