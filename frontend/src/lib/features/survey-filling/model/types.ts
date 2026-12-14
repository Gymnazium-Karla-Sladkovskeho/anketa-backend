import type { Question } from '$lib/core/api/contracts';

export type FillingSurvey = { id: number; name: string; questions: Question[] };
