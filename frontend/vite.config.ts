import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// O navegador fala só com o Vite; as chamadas /api seguem para o servidor.
const proxy = { '/api': process.env.API_URL ?? 'http://localhost:8080' }

export default defineConfig({
  plugins: [react()],
  server: { proxy },
  preview: { proxy },
  test: {
    environment: 'jsdom',
    include: ['src/**/*.test.{ts,tsx}'],
    setupFiles: ['src/teste/preparar.ts'],
  },
})
