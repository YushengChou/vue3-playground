import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import UnoCSS from 'unocss/vite'
import { fileURLToPath, URL } from 'node:url'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  // GitHub Pages needs the repository path; Capacitor serves dist at the
  // root of its native WebView.
  // Native WebView loads files from app assets, not the GitHub Pages path.
  base: mode === 'capacitor' || mode === 'joystick' ? './' : '/vue3-playground/',
  plugins: [
    vue(),
    AutoImport({
      imports: [
        'vue',
        'vue-router',
        'pinia'
      ],
      dirs: [
        'src/composables',
        'src/stores'
      ],
      dts: 'src/auto-imports.d.ts',
      vueTemplate: true,
    }),
    UnoCSS(),
    {
      name: 'joystick-entry',
      transformIndexHtml: {
        order: 'pre',
        handler(html) {
          return mode === 'joystick'
            ? html.replace('/src/main.ts', '/src/main-joystick.ts')
            : html
        },
      },
    },
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
}))
