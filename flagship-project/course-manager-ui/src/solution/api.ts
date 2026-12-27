import type { CompletionNotice, Course, CourseApi, CoursePage, Detail, LessonAnswer, LessonExplanation, Progress, ProgressStats, Session } from '../contracts';

const origin = import.meta.env?.COURSE_API_ORIGIN ?? '';
const courses = '/api/courses';
const course = (code: string) => `${courses}/${encodeURIComponent(code)}`;

async function request(path: string, init: RequestInit = {}, allowConflict = false) {
  const timeout = AbortSignal.timeout(path === explanationPath ? 32000 : 5000);
  const signal = init.signal ? AbortSignal.any([init.signal, timeout]) : timeout;
  const response = await fetch(origin + path, {
    ...init, signal, credentials: origin ? 'include' : 'same-origin',
    headers: { Accept: 'application/json', ...init.headers }
  });
  if (!response.ok && !(allowConflict && response.status === 409)) {
    await response.body?.cancel();
    if (response.status === 401 || response.status === 403) {
      throw new Error(path === '/api/login' && response.status === 401 ? '账号或密码不正确' : '会话已失效');
    }
    if (response.status === 404) throw new Error('找不到课程或课节');
    if (response.status === 400) throw new Error('学习状态更新未被接受');
    throw new Error('课程服务暂不可用');
  }
  return response;
}

async function read<T>(path: string, signal: AbortSignal): Promise<T> {
  const response = await request(path, { signal, cache: 'no-store' });
  return response.json();
}

const explanationPath = `${courses}/catalog/explanations`;

export const api: CourseApi = {
  async explain(question, csrf, signal) {
    const response = await request(explanationPath, {
      method: 'POST', signal, body: question.trim(),
      headers: { 'Content-Type': 'text/plain;charset=UTF-8', 'X-CSRF-TOKEN': csrf }
    });
    return response.json() as Promise<LessonExplanation>;
  },
  answer(question, signal) {
    const params = new URLSearchParams({ q: question.trim() });
    return read<LessonAnswer>(`${courses}/catalog/answers?${params}`, signal);
  },
  async session() {
    const response = await request('/api/session', { cache: 'no-store' });
    return response.json() as Promise<Session>;
  },
  async login(username, password, csrf) {
    await request('/api/login', {
      method: 'POST', headers: { 'X-CSRF-TOKEN': csrf }, body: new URLSearchParams({ username, password })
    });
  },
  async logout(csrf) {
    await request('/api/logout', { method: 'POST', headers: { 'X-CSRF-TOKEN': csrf } });
  },
  page(page, size, signal, keyword = '', descending = false) {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (keyword) params.set('q', keyword);
    if (descending) params.set('order', 'DESC');
    return read<CoursePage>(`${courses}/catalog/pages?${params}`, signal);
  },
  list: signal => read<Course[]>(courses, signal),
  detail: (code, signal) => read<Detail>(course(code), signal),
  notices: signal => read<CompletionNotice[]>(`${courses}/catalog/notices`, signal),
  stats: (code, signal) => read<ProgressStats>(`${course(code)}/stats`, signal),
  async retryStats(code, revision, csrf, signal) {
    const params = new URLSearchParams({ revision });
    const response = await request(`${course(code)}/stats/retry?${params}`, {
      method: 'POST', headers: { 'X-CSRF-TOKEN': csrf }, signal
    }, true);
    await response.body?.cancel();
    // Both acceptance and a stale revision require a fresh read, never another POST.
    if (response.status !== 202 && response.status !== 409) throw new Error('统计重试未确认');
  },
  progress: (code, signal) => read<Progress>(`${course(code)}/progress`, signal),
  async setCompletion(code, lesson, completed, csrf) {
    const response = await request(`${course(code)}/lessons/${encodeURIComponent(lesson)}/progress`, {
      method: 'PUT',
      headers: { 'X-CSRF-TOKEN': csrf, 'Content-Type': 'application/json' },
      body: JSON.stringify({ completed })
    });
    if (response.status !== 204) {
      await response.body?.cancel();
      throw new Error('学习状态更新未被确认');
    }
  }
};
