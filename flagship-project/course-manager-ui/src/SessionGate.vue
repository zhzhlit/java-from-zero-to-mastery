<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { Coffee, LogIn } from 'lucide-vue-next';
import App from './App.vue';
import type { CourseApi, Session } from './contracts';

const { api } = defineProps<{ api: CourseApi }>();
const session = ref<Session>();
const username = ref('');
const password = ref('');
const pending = ref(false);
const error = ref('');

async function refresh(action?: 'login' | 'logout') {
  if (pending.value) return;
  pending.value = true;
  error.value = '';
  const current = session.value;
  session.value = undefined;
  try {
    if (current && action === 'login') {
      await api.login(username.value.trim(), password.value, current.csrf);
    } else if (current && action === 'logout') {
      await api.logout(current.csrf);
      username.value = '';
    }
    session.value = await api.session();
  } catch (cause) {
    if (cause instanceof Error && cause.message === '账号或密码不正确') {
      session.value = current;
      error.value = cause.message;
    } else {
      error.value = action === 'logout' ? '无法确认退出状态，请重新检查会话' : '无法读取会话，请重试';
    }
  } finally {
    password.value = '';
    pending.value = false;
  }
}

onMounted(() => refresh());
</script>

<template>
  <App v-if="session && (!session.enabled || session.username)" :session="session" :api="api"
    @logout="refresh('logout')" @expired="refresh()" />
  <main v-else class="signin">
    <div class="brand"><span class="brand-icon"><Coffee :size="21" /></span>Java Mastery</div>
    <h1>登录学习工作台</h1>
    <p v-if="error" role="alert">{{ error }}</p>
    <form v-if="session" @submit.prevent="refresh('login')">
      <label>账号<input v-model="username" autocomplete="username" required /></label>
      <label>密码<input v-model="password" type="password" autocomplete="current-password" required /></label>
      <button type="submit"><LogIn :size="17" />登录</button>
    </form>
    <p v-else-if="pending" role="status">正在确认会话</p>
    <button v-else type="button" @click="refresh()">重新检查会话</button>
  </main>
</template>
