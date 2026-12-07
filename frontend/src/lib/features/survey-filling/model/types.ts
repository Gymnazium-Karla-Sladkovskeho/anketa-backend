import type { Question } from '$lib/core/api/contracts';

export type FillingQuestion = Question;
export type FillingSurvey = { id: number; name: string; questions: FillingQuestion[] };
