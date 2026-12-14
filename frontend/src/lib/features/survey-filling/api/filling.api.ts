import type { PollSummary } from '$lib/core/api/contracts';
import { surveysApi } from '$lib/features/surveys';
import type { FillingSurvey } from '../model/types';

/** All surveys assigned to the signed-in student, across every API page. */
export async function getAssignedSurveys(): Promise<PollSummary[]> {
  const polls: PollSummary[] = [];
  for (let page = 1; ; page++) {
    const result = await surveysApi.assigned(page);
    polls.push(...result.payload);
    if (page >= result.total_pages) return polls;
  }
}

export async function getFillingSurvey(id: number): Promise<FillingSurvey> {
  const poll = await surveysApi.get(id);
  return { id: poll.id, name: poll.name, questions: poll.questions ?? [] };
}
