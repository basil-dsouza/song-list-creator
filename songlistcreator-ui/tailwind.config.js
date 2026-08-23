/** @type {import('tailwindcss').Config} */
export default {
    content: [
        "./index.html",
        "./src/**/*.{js,ts,jsx,tsx}",
    ],
    theme: {
        extend: {
            colors: {
                // Warm amber/gold accent palette
                music: {
                    50:  '#fefce8',
                    100: '#fef9c3',
                    200: '#fef08a',
                    300: '#fde047',
                    400: '#f59e0b',
                    500: '#d4a026',
                    600: '#b8860b',
                    700: '#92680a',
                    800: '#6b4f09',
                    900: '#453208',
                },
                // Deep navy background
                navy: {
                    800: '#0d1525',
                    900: '#0a0f1a',
                    950: '#060a12',
                },
            },
            fontFamily: {
                heading: ['"Playfair Display"', 'Georgia', 'serif'],
                body: ['Inter', 'system-ui', 'sans-serif'],
                mono: ['"Courier New"', 'Courier', 'monospace'],
            },
        },
    },
    plugins: [],
}
