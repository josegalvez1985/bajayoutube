import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  // Rutas relativas: funciona en https://usuario.github.io/<repo>/ sin importar el nombre del repo.
  base: './',
  plugins: [react()],
})
