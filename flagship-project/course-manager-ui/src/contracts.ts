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

export interface CourseApi {
  list(signal: AbortSignal): Promise<Course[]>;
  detail(code: string, signal: AbortSignal): Promise<Detail>;
  progress(code: string, signal: AbortSignal): Promise<Progress>;
  setCompletion(code: string, lesson: string, completed: boolean): Promise<void>;
}
