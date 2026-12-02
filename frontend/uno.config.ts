import { defineConfig, presetUno } from 'unocss'

export default defineConfig({
  presets: [presetUno()],
  theme: {
    colors: {
      canvas: '#f4f1ea',
      paper: '#fffdf8',
      ink: '#202421',
      muted: '#69716c',
      accent: '#2f6b5f',
      line: '#d9d7ce',
      amber: '#8b673c'
    }
  }
})
