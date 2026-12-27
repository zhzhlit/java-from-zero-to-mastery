<script setup lang="ts">
import { BookOpenText, ExternalLink, LoaderCircle, Search, X } from 'lucide-vue-next';
import { computed, onUnmounted, ref } from 'vue';
import { citationLink } from './citation';
import type { CourseApi, LessonAnswer } from './contracts';

const props = defineProps<{ api: CourseApi }>();
const emit = defineEmits<{ expired: [] }>();
const dialog = ref<HTMLDialogElement>();
const question = ref('');
const answer = ref<LessonAnswer>();
const failed = ref(false);
const pending = ref(false);
const link = computed(() => answer.value?.source && citationLink(answer.value.source));
let active: AbortController | undefined;

function clearResult() {
  active?.abort();
  active = undefined;
  pending.value = false;
  failed.value = false;
  answer.value = undefined;
}

function reset() {
  clearResult();
  question.value = '';
}

async function search() {
  const query = question.value.trim();
  if (!query || pending.value) return;
  clearResult();
  const request = new AbortController();
  active = request;
  pending.value = true;
  try {
    const result = await props.api.answer(query, request.signal);
    if (!request.signal.aborted) answer.value = result;
  } catch (error) {
    if (request.signal.aborted) return;
    if (error instanceof Error && error.message === '会话已失效') return emit('expired');
    failed.value = true;
  } finally {
    if (active === request) {
      active = undefined;
      pending.value = false;
    }
  }
}
onUnmounted(clearResult);
</script>

<template>
  <button type="button" class="text-button" aria-haspopup="dialog" @click="dialog?.showModal()">
    <BookOpenText :size="17" aria-hidden="true" /> 学习助手
  </button>
  <dialog ref="dialog" aria-labelledby="assistant-title" @close="reset">
    <header>
      <h2 id="assistant-title">学习助手</h2>
      <button type="button" aria-label="关闭学习助手" title="关闭" @click="dialog?.close()"><X :size="19" /></button>
    </header>
    <form @submit.prevent="search">
      <label for="question">Java 入门 · 讲义原文</label>
      <div class="query">
        <input id="question" v-model="question" maxlength="100" placeholder="例如：什么是值传递？"
          autofocus autocomplete="off" @input="clearResult" />
        <button v-if="pending" type="button" aria-label="取消检索" title="取消检索" @click="clearResult">
          <X :size="18" />
        </button>
        <button v-else type="submit" :disabled="!question.trim()" aria-label="检索讲义" title="检索讲义">
          <Search :size="18" />
        </button>
      </div>
    </form>
    <div aria-live="polite">
      <p v-if="pending"><LoaderCircle class="spinner" :size="15" /> 检索中</p>
      <p v-else-if="failed" role="alert">暂时无法读取讲义，请重试。</p>
      <template v-else-if="answer">
        <p><template v-for="(part, index) in answer.text.split(/(`[^`]+`)/)" :key="index">
          <code v-if="index % 2">{{ part.slice(1, -1) }}</code><template v-else>{{ part }}</template>
        </template></p>
        <a v-if="answer.found && link" :href="link" target="_blank" rel="noopener noreferrer">
          {{ answer.source.lesson }} · {{ answer.source.section }} · 第 {{ answer.source.line }} 行
          <ExternalLink :size="14" aria-hidden="true" />
        </a>
      </template>
    </div>
  </dialog>
</template>

<style scoped>
dialog {
  width: min(480px, calc(100% - 32px)); max-height: 85dvh; padding: 20px;
  color: inherit; border: 1px solid var(--line); border-radius: 8px;
}
dialog::backdrop { background: rgb(17 34 25 / 42%); }
header, .query { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
h2 { font-size: 18px; }
dialog button { display: grid; place-items: center; border: 0; width: 36px; height: 36px; background: none; color: var(--green); }
label { display: block; margin: 12px 0 8px; font-size: 13px; color: var(--muted); }
.query { padding: 4px; border-radius: 6px; border: 1px solid var(--line); }
.query:focus-within { border-color: var(--green); }
.query button { background: var(--green); color: white; border-radius: 4px; }
.query button:disabled { opacity: .5; }
input { min-width: 0; flex: 1; padding: 6px; font: inherit; border: 0; outline: none; }
p, a { display: block; margin-top: 16px; line-height: 1.75; overflow-wrap: anywhere; font-size: 15px; }
code { padding: 1px 4px; background: var(--surface); border-radius: 3px; font-size: 14px; }
a { color: var(--green); font-size: 13px; text-decoration: underline; text-underline-offset: 3px; }
</style>
