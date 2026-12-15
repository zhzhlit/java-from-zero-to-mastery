import { createApp } from 'vue';
import App from './SessionGate.vue';
import { api as solution } from './solution/api';
import { api as starter } from './starter/api';
import './style.css';

createApp(App, { api: import.meta.env.MODE === 'starter' ? starter : solution }).mount('#app');
