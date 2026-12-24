import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  // The backend only accepts calls from this port (see CORS_ALLOWED_ORIGINS), so don't pick another one.
  server: { port: 5173, strictPort: true },
})
