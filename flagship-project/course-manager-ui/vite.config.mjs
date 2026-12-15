import vue from '@vitejs/plugin-vue';
import { defineConfig } from 'vite';

const port = Number(process.env.COURSE_API_PORT ?? '8080');
if (!Number.isInteger(port) || port < 1 || port > 65535) {
  throw new Error('COURSE_API_PORT must be a valid TCP port');
}
const direct = process.env.COURSE_API_DIRECT === 'true';
const proxy = { '^/api/(?:courses(?:/|$)|session$|login$|logout$)': { target: `http://127.0.0.1:${port}` } };

export default defineConfig({
  plugins: [vue()],
  define: {
    'import.meta.env.COURSE_API_ORIGIN': JSON.stringify(direct ? `http://127.0.0.1:${port}` : '')
  },
  server: { host: '127.0.0.1', proxy },
  preview: { host: '127.0.0.1', proxy }
});
