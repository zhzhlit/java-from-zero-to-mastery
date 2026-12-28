export interface Course {
  code: string;
  title: string;
  level: string;
}

export interface Lesson {
  id: string;
  title: string;
  durationMinutes: number;
}

export interface Detail extends Course {
  lessons: Lesson[];
}

export interface Progress {
  courseCode: string;
  totalLessons: number;
  completedLessonIds: string[];
  completionPercent: number;
}

export type ProgressStats = { attempts: number } & (
  | { state: 'READY'; completedCount: number; completedMinutes: number }
  | { state: 'PENDING'; completedCount: null; completedMinutes: null }
  | { state: 'FAILED'; failedRevision: string; completedCount: null; completedMinutes: null }
);

export interface CoursePage {
  items: Course[];
  page: number;
  size: number;
  total: number;
}

export interface Session {
  enabled: boolean;
  username: string | null;
  csrf: string;
}

export interface CompletionNotice {
  courseCode: string;
  notifiedAt: string;
}

export interface LessonSource {
  lesson: string;
  section: string;
  path: string;
  line: number;
}

export type LessonAnswer = { text: string } & (
  | { found: true; source: LessonSource }
  | { found: false; source: null }
);

export type LessonExplanation = { evidence: LessonAnswer } & (
  | { status: 'GENERATED'; explanation: string }
  | { status: 'NOT_FOUND' | 'BUSY' | 'UNAVAILABLE' | 'DISABLED'; explanation: null }
);

export interface CourseApi {
  explain(question: string, csrf: string, signal: AbortSignal): Promise<LessonExplanation>;
  answer(question: string, signal: AbortSignal): Promise<LessonAnswer>;
  notices(signal: AbortSignal): Promise<CompletionNotice[]>;
  session(): Promise<Session>;
  login(username: string, password: string, csrf: string): Promise<void>;
  logout(csrf: string): Promise<void>;
  page(page: number, size: number, signal: AbortSignal, keyword?: string, descending?: boolean): Promise<CoursePage>;
  list(signal: AbortSignal): Promise<Course[]>;
  detail(code: string, signal: AbortSignal): Promise<Detail>;
  stats(code: string, signal: AbortSignal): Promise<ProgressStats>;
  retryStats(code: string, revision: string, csrf: string, signal: AbortSignal): Promise<void>;
  progress(code: string, signal: AbortSignal): Promise<Progress>;
  setCompletion(code: string, lesson: string, completed: boolean, csrf: string): Promise<void>;
}
