import { defineConfig } from 'astro/config';
import react from '@astrojs/react';
import tailwindcss from '@tailwindcss/vite';

// Vercel exposes the production domain at build time; canonical and Open Graph URLs are built from it
const productionHost = process.env.VERCEL_PROJECT_PRODUCTION_URL;

if (process.env.VERCEL && !productionHost) {
  throw new Error('VERCEL_PROJECT_PRODUCTION_URL is missing: enable "Automatically expose System Environment Variables" in the Vercel project settings.');
}

export default defineConfig({
  site: productionHost ? `https://${productionHost}` : 'http://localhost:4321',
  output: 'static',
  integrations: [react()],
  vite: {
    plugins: [tailwindcss()],
  },
});
