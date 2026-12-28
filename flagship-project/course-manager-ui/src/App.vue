<script setup lang="ts">
import { ArrowDownAZ, ArrowUpZA, Search, X, BookOpen, Check, ChevronRight, CircleAlert, Clock3, Coffee, ListChecks, LoaderCircle, LogOut, RotateCw }
  from 'lucide-vue-next';
import { computed, onMounted, onUnmounted, ref } from 'vue';
import CompletionNotices from './CompletionNotices.vue';
import LessonAssistant from './LessonAssistant.vue';
import StatsLine from './StatsLine.vue';
import type { Course, CourseApi, Detail, Progress, Session } from './contracts';

const { api, session } = defineProps<{ api: CourseApi; session: Session }>();
const emit = defineEmits<{ logout: []; expired: [] }>();
const catalog = ref<Course[]>([]);
const draft = ref('');
const keyword = ref('');
const descending = ref(false);
const pageSize = ref(10);
const currentPage = ref(0);
const total = ref(0);
const moreError = ref(false);
const activeCode = ref('');
const detail = ref<Detail>();
const progress = ref<Progress>();
const listPending = ref(true);
const coursePending = ref(false);
const saving = ref('');
const listError = ref('');
const courseError = ref('');
const updateError = ref('');
const completed = computed(() => new Set(progress.value?.completedLessonIds));
const duration = computed(() => detail.value?.lessons.reduce((total, lesson) => total + lesson.durationMinutes, 0));
let catalogRequest: AbortController | undefined;
let detailsRequest: AbortController | undefined;

const address = (code: string) => `#/courses/${encodeURIComponent(code)}`;
const levels: Record<string, string> = { BASICS: 'Java 基础', CORE: 'Java 核心' };
const levelName = (level: string) => levels[level] ?? level;

function routeCode() {
  const match = location.hash.match(/^#\/courses\/([^/]+)$/);
  if (!match?.[1]) return '';
  try { return decodeURIComponent(match[1]).toUpperCase(); } catch { return ''; }
}

async function loadCourse(code: string, retain = false) {
  detailsRequest?.abort();
  const request = new AbortController();
  detailsRequest = request;
  activeCode.value = code;
  if (!retain) {
    detail.value = undefined;
    progress.value = undefined;
  }
  courseError.value = '';
  updateError.value = '';
  coursePending.value = true;
  try {
    const [nextDetail, nextProgress] = await Promise.all([
      api.detail(code, request.signal), api.progress(code, request.signal)
    ]);
    if (request.signal.aborted) return;
    detail.value = nextDetail;
    progress.value = nextProgress;
  } catch (error) {
    if (request.signal.aborted) return;
    if (error instanceof Error && error.message === '会话已失效') return emit('expired');
    const message = error instanceof Error && error.message === '找不到课程或课节'
      ? '找不到这门课程' : '暂时无法读取课程与学习进度';
    if (retain) updateError.value = '暂时无法确认学习进度，请刷新重试';
    else courseError.value = message;
  } finally {
    if (!request.signal.aborted) coursePending.value = false;
  }
}

function syncRoute() {
  const fromUrl = routeCode();
  if (!fromUrl && catalog.value.length === 0) return;
  const code = fromUrl || catalog.value[0].code;
  if (!fromUrl) history.replaceState(null, '', address(code));
  if (activeCode.value !== code || (!detail.value && !coursePending.value)) void loadCourse(code);
}

function search(value: string) {
  draft.value = keyword.value = value.trim();
  void loadCatalog();
}

async function loadCatalog(page = 1) {
  catalogRequest?.abort();
  const request = new AbortController();
  catalogRequest = request;
  listPending.value = true;
  listError.value = '';
  moreError.value = false;
  try {
    const result = await api.page(page, pageSize.value, request.signal, keyword.value, descending.value);
    if (request.signal.aborted) return;
    currentPage.value = result.page;
    total.value = result.total;
    catalog.value = page === 1 ? result.items : [...catalog.value, ...result.items];
    syncRoute();
  } catch {
    if (request.signal.aborted) return;
    if (page > 1) moreError.value = true;
    else listError.value = '暂时无法连接课程服务';
  } finally {
    if (!request.signal.aborted) listPending.value = false;
  }
}

async function toggle(id: string) {
  if (saving.value || coursePending.value || updateError.value || !progress.value) return;
  const code = activeCode.value;
  const next = !completed.value.has(id);
  saving.value = id;
  updateError.value = '';
  try {
    await api.setCompletion(code, id, next, session.csrf);
    if (activeCode.value === code) await loadCourse(code, true);
  } catch (error) {
    if (error instanceof Error && error.message === '会话已失效') return emit('expired');
    if (activeCode.value === code) updateError.value = '暂时无法确认学习进度，请刷新重试';
  } finally {
    saving.value = '';
  }
}

onMounted(() => {
  window.addEventListener('hashchange', syncRoute);
  void loadCatalog();
});
onUnmounted(() => {
  window.removeEventListener('hashchange', syncRoute);
  catalogRequest?.abort();
  detailsRequest?.abort();
});
</script>

<template>
  <div class="workspace">
    <header class="topbar">
      <div class="brand">
        <span class="brand-icon"><Coffee :size="21" aria-hidden="true" /></span>
        <span>Java Mastery</span>
      </div>
      <button v-if="session.username" class="text-button signout" :disabled="!!saving" @click="emit('logout')">
        {{ session.username }} · 退出 <LogOut :size="16" aria-hidden="true" />
      </button>
      <span v-if="!session.username" class="top-separator" aria-hidden="true"></span>
      <span v-if="!session.username" class="workspace-name">学习工作台</span>
    </header>

    <div class="workspace-body">
      <nav class="catalog" aria-label="课程目录">
        <div class="catalog-heading">
          <h2><BookOpen :size="17" aria-hidden="true" /> 我的课程</h2>
          <span v-if="catalog.length" class="count">{{ String(total).padStart(2, '0') }}</span>
        </div>
        <form role="search" class="catalog-search" @submit.prevent="search(draft)">
          <input v-model="draft" maxlength="100" aria-label="搜索课程" placeholder="课程名或编号" />
          <button v-if="draft || keyword" type="button" title="清空搜索" aria-label="清空搜索" @click="search('')">
            <X :size="16" />
          </button>
          <button type="submit" title="搜索" aria-label="搜索"><Search :size="17" /></button>
          <button type="button" :title="descending ? '按编号升序' : '按编号降序'"
            :aria-label="descending ? '按编号升序' : '按编号降序'"
            @click="descending = !descending; search(draft)">
            <ArrowUpZA v-if="descending" :size="18" /><ArrowDownAZ v-else :size="18" />
          </button>
        </form>
        <ul v-if="catalog.length" class="course-links">
          <li v-for="course in catalog" :key="course.code">
            <a :href="address(course.code)" :aria-current="course.code === activeCode ? 'page' : undefined">
              <span class="course-icon"><BookOpen :size="17" aria-hidden="true" /></span>
              <span class="course-name">
                <strong>{{ course.title }}</strong>
                <small>{{ course.code }}</small>
              </span>
              <ChevronRight :size="15" class="chevron" aria-hidden="true" />
            </a>
          </li>
        </ul>
        <p v-else-if="listPending" class="catalog-state">课程加载中</p>
        <p v-else-if="!listError" class="catalog-state" role="status">{{ keyword ? '没有匹配的课程' : '暂无课程' }}</p>
        <div v-if="catalog.length" class="catalog-pages">
          <label>每页
            <select v-model.number="pageSize" :disabled="listPending" @change="loadCatalog()">
              <option v-for="size in [1, 10, 20, 50]" :key="size" :value="size">{{ size }}</option>
            </select>
          </label>
          <button v-if="!listError && currentPage * pageSize < total" type="button" class="text-button"
            :disabled="listPending" @click="loadCatalog(currentPage + 1)">
            <RotateCw v-if="moreError" :size="14" aria-hidden="true" />
            {{ listPending ? '加载中' : moreError ? '重试下一页' : '加载更多' }}
          </button>
        </div>
        <CompletionNotices :api="api" @expired="emit('expired')" />
      </nav>

      <main class="main" id="main-content">
        <div class="course-tools">
          <div class="trail">我的课程 <ChevronRight :size="14" aria-hidden="true" /> <span>课程详情</span></div>
          <LessonAssistant :api="api" :csrf="session.username ? session.csrf : undefined" @expired="emit('expired')" />
        </div>

        <div v-if="listError || courseError" class="notice" role="alert">
          <CircleAlert :size="21" aria-hidden="true" />
          <div>
            <h1>{{ listError || courseError }}</h1>
            <button class="text-button" type="button" @click="listError ? loadCatalog() : loadCourse(activeCode)">
              <RotateCw :size="15" aria-hidden="true" /> 重试
            </button>
          </div>
        </div>
        <p v-else-if="!detail && (listPending || coursePending)" class="notice" role="status">
          <LoaderCircle class="spinner" :size="19" aria-hidden="true" /> 正在读取课程
        </p>
        <p v-else-if="!detail" class="notice" role="status">暂无可学习课程</p>

        <template v-else>
          <header class="course-header">
            <div>
              <p class="course-level">{{ levelName(detail.level) }} <span aria-hidden="true">/</span> {{ detail.code }}</p>
              <h1>{{ detail.title }}</h1>
              <div class="course-meta">
                <span><BookOpen :size="16" aria-hidden="true" /> {{ detail.lessons.length }} 节课</span>
                <span><Clock3 :size="16" aria-hidden="true" /> {{ duration }} 分钟</span>
              </div>
            </div>
            <div class="course-art" aria-hidden="true">
              <img src="/course-structure.jpg" alt="" width="600" height="400">
            </div>
          </header>

          <section v-if="progress" aria-labelledby="progress-title" class="progress-section">
            <div class="progress-top">
              <div>
                <h2 id="progress-title"><ListChecks :size="18" aria-hidden="true" /> 学习进度</h2>
                <p>{{ completed.size }} / {{ progress.totalLessons }} 节已完成</p>
              </div>
              <output aria-live="polite">{{ progress.completionPercent }}<span>%</span></output>
            </div>
            <progress :value="progress.completionPercent" max="100" aria-labelledby="progress-title"></progress>
            <StatsLine :api="api" :progress="progress" :csrf="session.csrf" @expired="emit('expired')" />
          </section>

          <section aria-labelledby="lesson-title" class="lesson-section">
            <div class="lesson-heading">
              <h2 id="lesson-title">课节目录</h2>
              <span>{{ detail.lessons.length }} 节</span>
            </div>
            <div v-if="updateError" class="update-error" role="alert">
              <span><CircleAlert :size="16" aria-hidden="true" /> {{ updateError }}</span>
              <button class="text-button" type="button" @click="loadCourse(activeCode, true)">
                <RotateCw :size="14" aria-hidden="true" /> 刷新进度
              </button>
            </div>
            <ol v-if="detail.lessons.length" class="lessons">
              <li v-for="(lesson, index) in detail.lessons" :key="lesson.id">
                <span class="lesson-number">{{ String(index + 1).padStart(2, '0') }}</span>
                <div class="lesson-name">
                  <strong>{{ lesson.title }}</strong>
                  <span><Clock3 :size="14" aria-hidden="true" /> {{ lesson.durationMinutes }} 分钟</span>
                </div>
                <button type="button" class="lesson-toggle" :class="{ done: completed.has(lesson.id) }"
                  :aria-label="`${lesson.title}：${completed.has(lesson.id) ? '已完成' : '未完成'}`"
                  :aria-pressed="completed.has(lesson.id)" :disabled="Boolean(saving || coursePending || updateError)"
                  @click="toggle(lesson.id)">
                  <LoaderCircle v-if="saving === lesson.id" :size="17" class="spinner" aria-hidden="true" />
                  <Check v-else-if="completed.has(lesson.id)" :size="17" aria-hidden="true" />
                  <span v-else class="toggle-dot" aria-hidden="true"></span>
                  <span>{{ completed.has(lesson.id) ? '已完成' : '未完成' }}</span>
                </button>
              </li>
            </ol>
            <p v-else class="catalog-state">暂无课节</p>
          </section>
        </template>
      </main>
    </div>
  </div>
</template>
