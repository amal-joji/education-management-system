/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          900: '#0B1F33',
          800: '#0F2942',
          700: '#163A5C',
          600: '#1E4E7A',
        },
        teal: {
          700: '#0F766E',
          600: '#0D9488',
          500: '#14B8A6',
          50: '#F0FDFA',
        },
        brand: {
          blue: '#2B6CB0',
          muted: '#EBF4FF',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 3px 0 rgba(15, 41, 66, 0.06), 0 1px 2px -1px rgba(15, 41, 66, 0.04)',
        elevated: '0 4px 12px -2px rgba(15, 41, 66, 0.08)',
      },
    },
  },
  plugins: [],
};
