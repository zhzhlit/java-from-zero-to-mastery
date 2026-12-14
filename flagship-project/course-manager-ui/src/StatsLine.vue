<script setup lang="ts">
import { RotateCw } from 'lucide-vue-next';
import { ref, watch } from 'vue';
import type { CourseApi, Progress, ProgressStats } from './contracts';

const props = defineProps<{ api: CourseApi; progress: Progress }>();
const emit = defineEmits<{ expired: [] }>();
const stats = ref<ProgressStats>();
const unavailable = ref(false);
const polling = ref(false);
const refresh = ref(0);

watch([() => props.progress, refresh], ([progress], _, onCleanup) => {
  const controller = new AbortController();
  let timer: number | undefined;
  onCleanup(() => {
    controller.abort();
    window.clearTimeout(timer);
  });
  stats.value = undefined;
  unavailable.value = false;
  polling.value = true;

  async function read(remaining: number) {
    try {
      const result = await props.api.stats(progress.courseCode, controller.signal);
      if (controller.signal.aborted) return;
      stats.value = result;
      if (result.state === 'PENDING' && remaining > 0) {
        timer = window.setTimeout(() => read(remaining - 1), 2000);
        return;
      }
    } catch (error) {
      if (controller.signal.aborted) return;
      if (error instanceof Error && error.message === '会话已失效') return emit('expired');
      unavailable.value = true;
    }
    polling.value = false;
  }

  void read(3);
}, { immediate: true });
</script>

<template>
  <div class="stats-line" role="status">
    <span v-if="unavailable">暂时无法读取统计</span>
    <span v-else-if="stats?.state === 'READY'">已完成课节时长 {{ stats.completedMinutes }} 分钟</span>
    <span v-else-if="stats?.state === 'FAILED'">统计失败 {{ stats.attempts }} 次，已停止重试</span>
    <span v-else>{{ polling ? '正在统计课节时长' : '统计尚未完成' }}</span>
    <button v-if="!polling && (unavailable || stats?.state !== 'READY')" type="button"
      class="text-button" title="刷新统计" aria-label="刷新统计" @click="refresh++">
      <RotateCw :size="16" />
    </button>
  </div>
</template>
