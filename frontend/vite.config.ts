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
  build: {
    // The ArcGIS/Calcite CSS uses light-dark() for its theme colors. With Vite's default
    // (older) CSS target, the minifier rewrites light-dark() into a var() fallback hack that
    // resolves to an invalid color, so widget backgrounds (e.g. the legend) become transparent
    // in production only. ArcGIS Maps SDK 5.x already requires these evergreen browsers, so
    // targeting them keeps light-dark() as-is.
    cssTarget: ['chrome123', 'edge123', 'firefox120', 'safari17.5'],
  },
  test: {
    // Pure logic tests (validation, sorting): no browser DOM needed.
    environment: 'node',
    include: ['src/**/*.test.ts'],
  },
})
