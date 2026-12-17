/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{vue,ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['Noto Sans SC', 'sans-serif'],
        display: ['Noto Serif SC', 'serif'],
      },
      colors: {
        scrollland: {
          'ink-dark': '#2c2620',
          'ink-text': '#3b342c',
          'ink-muted': '#7c746a',
          // 宣纸棕褐色
          'scroll-brown': '#8c5e38',
        },
      },
      screens: {
        // 设计稿约定 max-md 对应 760px 以下（覆盖默认的 768px）
        md: '760px',
      },
    },
  },
  plugins: [],
}
