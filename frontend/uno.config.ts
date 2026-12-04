import { defineConfig, presetUno } from 'unocss'

export default defineConfig({
  presets: [presetUno()],
  theme: {
    colors: {
      canvas: '#f5f5f7',
      surface: '#ffffff',
      ink: '#1d1d1f',
      muted: '#6e6e73',
      accent: '#0071e3',
      line: 'rgba(0, 0, 0, 0.08)'
    }
  }
})
