import type { LessonSource } from './contracts';

export function citationLink(source: LessonSource): string | undefined {
  if (!Number.isSafeInteger(source.line) || source.line < 1
    || !/^docs\/zh-CN\/guide\/01-getting-started\/0[1-8]-[a-z0-9-]+\.md$/.test(source.path)) {
    return undefined;
  }
  return `https://github.com/zhzhlit/java-from-zero-to-mastery/blob/main/${source.path}#L${source.line}`;
}
