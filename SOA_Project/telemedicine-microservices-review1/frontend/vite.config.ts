import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
const gateway = process.env.VITE_DEV_API_TARGET || 'http://localhost:8080'
const proxy = Object.fromEntries(['/api', '/v3/api-docs', '/swagger-ui', '/swagger-ui.html'].map(path => [path, { target: gateway, changeOrigin: true }]))

export default defineConfig({ plugins: [react()], server: { host: '127.0.0.1', port: 5173, proxy } })
