import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    // Listen on LAN so phones on the same Wi-Fi can open http://<pc-ip>:5173
    host: true,
    port: 5173,
    strictPort: true,
  },
})
