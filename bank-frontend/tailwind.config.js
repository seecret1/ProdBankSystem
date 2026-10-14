/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        'dark-purple': '#2D1B4D',
        'dark-grey': '#1A1A1A',
        'grey': '#333333',
        'light-grey': '#A0A0A0',
        'sakura-purple': '#E0B0FF',
        'sakura-grey': '#D1D1D1',
      },
    },
  },
  plugins: [],
}
