import type { CourseApi } from '../contracts';

export const api: CourseApi = {
  async explain() { throw new Error('尚未接入模型讲解'); },
  async answer() { throw new Error('尚未接入课程原文检索'); },
  async session() { throw new Error('尚未接入会话'); },
  async login() { throw new Error('尚未接入登录'); },
  async logout() { throw new Error('尚未接入退出'); },
  async page() { throw new Error('尚未接入课程分页与搜索'); },
  async list() { throw new Error('尚未接入课程列表'); },
  async detail() { throw new Error('尚未接入课程详情'); },
  async notices() { throw new Error('尚未接入结课通知'); },
  async stats() { throw new Error('尚未接入学习统计'); },
  async retryStats() { throw new Error('尚未接入统计重试'); },
  async progress() { throw new Error('尚未接入学习进度'); },
  async setCompletion() { throw new Error('尚未接入状态更新'); }
};
