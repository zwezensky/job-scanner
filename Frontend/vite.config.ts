import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    // Forwards /api calls to Spring, so the browser sees one origin and no CORS is needed.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
