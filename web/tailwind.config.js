/** @type {import('tailwindcss').Config} */
export default {
  // 关键：让 Tailwind 扫描所有可能包含 Tailwind 类的文件
  content: [
    "./index.html", // 根目录的 HTML 文件
    "./src/**/*.{vue,js,ts,jsx,tsx}", // 覆盖 src 下所有子文件夹（components、views 等）的所有文件
  ],
  theme: {
    extend: {},
  },
  plugins: [],
}