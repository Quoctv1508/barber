import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Mọi request bắt đầu bằng /api sẽ được Vite chuyển tiếp sang Spring Boot.
    // Trình duyệt chỉ thấy localhost:5173 -> không bị lỗi CORS khi dev.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
