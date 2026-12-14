import type { CourseApi } from '../contracts';

export const api: CourseApi = {
  async page() { throw new Error('尚未接入课程分页'); },
  async list() { throw new Error('尚未接入课程列表'); },
  async detail() { throw new Error('尚未接入课程详情'); },
  async progress() { throw new Error('尚未接入学习进度'); },
  async setCompletion() { throw new Error('尚未接入状态更新'); }
};
