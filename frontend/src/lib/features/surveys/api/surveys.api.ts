import { api, apiBlob, ApiError } from '$lib/core/api';
import { query } from '$lib/core/api/query';
import type { Poll, PollInput, PollPage, PollSummary } from '$lib/core/api/contracts';

export const surveysApi = {
    own: () => api<PollSummary[]>('/poll'),
    assigned: (page = 1, pageSize = 25) => api<PollPage>(`/poll/respondent${query({ page, pageSize })}`),
    overview: (authors?: number[], page = 1, pageSize = 25) => api<PollPage>(`/poll/global${query({ id: authors, page, pageSize })}`),
    get: (id: number) => api<Poll>(`/poll/${id}`),
    create: (value: PollInput) => api('/poll', { method: 'POST', body: JSON.stringify(value) }),
    changeClosingDate: (id: number, to: string) => api(`/poll/${id}`, { method: 'PATCH', body: JSON.stringify({ to }) }),
    remove: (id: number) => api(`/poll/${id}`, { method: 'DELETE' }),
    pdf: (id: number) => apiBlob(`/poll/pdf/${id}`)
};

/** The global admin overview has its own read-only path; mutations and results belong to the author. */
export async function getOwnedSurvey(id: number): Promise<Poll> {
    if (!Number.isSafeInteger(id) || id < 1) throw new ApiError(400, 'Invalid poll ID');
    const own = await surveysApi.own();
    if (!own.some(poll => poll.id === id)) throw new ApiError(403, 'This survey does not belong to the current author');
    return surveysApi.get(id);
}
