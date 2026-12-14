import { api } from '$lib/core/api';
import type { StudentList, StudentListInput, StudentListSummary } from '$lib/core/api/contracts';

/** Student lists of the signed-in teacher or administrator (backend route /student_list). */
export const groupsApi = {
  list: () => api<StudentListSummary[]>('/student_list'),
  get: (id: number) => api<StudentList>(`/student_list/${id}`),
  create: (value: StudentListInput) =>
    api('/student_list', { method: 'POST', body: JSON.stringify(value) }),
  update: (id: number, value: StudentListInput) =>
    api(`/student_list/${id}`, { method: 'PUT', body: JSON.stringify(value) }),
  remove: (id: number) => api(`/student_list/${id}`, { method: 'DELETE' })
};
