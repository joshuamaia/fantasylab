import { definePreset } from '@primeuix/themes';
import Aura from '@primeuix/themes/aura';

/** PrimeNG Aura preset tuned to the FantasyLab green identity, with green-tinted dark surfaces. */
export const FantasyLabPreset = definePreset(Aura, {
  semantic: {
    primary: {
      50: '#ecfdf3',
      100: '#d1fae1',
      200: '#a6f3c6',
      300: '#6de6a5',
      400: '#34d07f',
      500: '#16b364',
      600: '#0d9351',
      700: '#0c7543',
      800: '#0e5d38',
      900: '#0d4c30',
      950: '#042b1a'
    },
    colorScheme: {
      light: {
        surface: {
          0: '#ffffff',
          50: '#f6f8f7',
          100: '#eef2f0',
          200: '#e2e8e4',
          300: '#cbd5cf',
          400: '#94a39a',
          500: '#66776d',
          600: '#4b5a51',
          700: '#36433b',
          800: '#222c26',
          900: '#141b17',
          950: '#0a0f0c'
        }
      },
      dark: {
        surface: {
          0: '#ffffff',
          50: '#e7eeea',
          100: '#c9d6cf',
          200: '#a5b6ac',
          300: '#7f9387',
          400: '#5f7267',
          500: '#45554b',
          600: '#2f3c35',
          700: '#223029',
          800: '#18231e',
          900: '#111a16',
          950: '#0b120f'
        }
      }
    }
  }
});
