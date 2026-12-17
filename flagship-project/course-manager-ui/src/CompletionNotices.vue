<script setup lang="ts">
import { Bell, ChevronDown, RotateCw } from 'lucide-vue-next';
import { ref, watch } from 'vue';
import type { CompletionNotice, CourseApi } from './contracts';

const props = defineProps<{ api: CourseApi }>();
const emit = defineEmits<{ expired: [] }>();
const expanded = ref(false);
const refresh = ref(0);
const notices = ref<CompletionNotice[]>();
const failed = ref(false);
const date = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short' });

watch([expanded, refresh], async ([open], _, onCleanup) => {
  notices.value = undefined;
  failed.value = false;
  if (!open) return;
  const controller = new AbortController();
  onCleanup(() => controller.abort());
  try {
    const result = await props.api.notices(controller.signal);
    if (!controller.signal.aborted) notices.value = result;
  } catch (error) {
    if (controller.signal.aborted) return;
    if (error instanceof Error && error.message === '会话已失效') return emit('expired');
    failed.value = true;
  }
});
</script>

<template>
  <section class="notices" aria-label="结课通知">
    <div class="actions">
      <button type="button" class="text-button" :aria-expanded="expanded" aria-controls="notices"
        @click="expanded = !expanded">
        <Bell :size="16" aria-hidden="true" /> 结课通知
        <ChevronDown :size="15" :class="{ expanded }" aria-hidden="true" />
      </button>
      <button v-if="expanded" class="text-button" type="button" title="刷新结课通知" aria-label="刷新结课通知"
        :disabled="!failed && !notices" @click="refresh++"><RotateCw :size="16" /></button>
    </div>
    <div v-show="expanded" id="notices" aria-live="polite">
      <p v-if="failed">暂时无法读取结课通知</p>
      <p v-else-if="!notices">正在读取通知</p>
      <p v-else-if="!notices.length">暂无结课通知</p>
      <ul v-else>
        <li v-for="item in notices" :key="item.courseCode">
          {{ item.courseCode }} 已结课
          <time :datetime="item.notifiedAt">{{ date.format(new Date(item.notifiedAt)) }}</time>
        </li>
      </ul>
    </div>
  </section>
</template>

<style scoped>
.notices { border-top: 1px solid var(--line); margin-top: 16px; padding: 8px; font-size: 14px; }
.actions { display: flex; justify-content: space-between; align-items: center; }
.expanded { transform: rotate(180deg); }
li, p { margin-top: 10px; overflow-wrap: anywhere; }
time { display: block; font-size: 13px; margin-top: 3px; }
time, p { color: var(--muted); }
</style>
