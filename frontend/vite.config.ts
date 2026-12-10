/// <reference types="vitest/config" />
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    // Dev only: the browser calls /api on the Vite origin (localhost:5173) and Vite forwards it
    // to Spring Boot. Same origin for the browser, so no CORS setup is needed.
    proxy: {
      '/api': 'http://localhost:8081',
    },
  },
  test: {
    // Pure logic tests (validation, sorting): no browser DOM needed.
    environment: 'node',
    include: ['src/**/*.test.ts'],
  },
})
