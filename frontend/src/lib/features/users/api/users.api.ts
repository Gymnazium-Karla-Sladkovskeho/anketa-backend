import { api } from '$lib/core/api';
import { query } from '$lib/core/api/query';
import type {
  GeneratedCredentials,
  SchoolClass,
  Student,
  StudentCreateInput,
  StudentInput,
  Teacher,
  TeacherCreateInput,
  TeacherInput,
  TeacherPage
} from '$lib/core/api/contracts';

export const usersApi = {
  allTeachers: async (): Promise<Teacher[]> => {
    const result: Teacher[] = [];
    for (let page = 1; ; page++) {
      const response = await usersApi.teachers(page, 100);
      result.push(...response.payload);
      if (page >= response.total_pages) return result;
    }
  },
  classes: () => api<SchoolClass[]>('/class'),
  students: (classes: string[]) => api<Student[]>(`/student${query({ classes })}`),
  /** All classes and their students. */
  directory: async (): Promise<{ classes: string[]; students: Student[] }> => {
    const classes = [...new Set((await usersApi.classes()).map((item) => item.name))].sort((a, b) =>
      a.localeCompare(b, 'cs', { numeric: true })
    );
    return { classes, students: classes.length ? await usersApi.students(classes) : [] };
  },
  student: (id: number) => api<Student>(`/student/${id}`),
  createStudent: (value: StudentCreateInput) =>
    api<GeneratedCredentials>('/student', { method: 'POST', body: JSON.stringify(value) }),
  updateStudent: (id: number, value: StudentInput) =>
    api(`/student/${id}`, { method: 'PUT', body: JSON.stringify(value) }),
  teachers: (page = 1, pageSize = 25) => api<TeacherPage>(`/teacher${query({ page, pageSize })}`),
  teacher: (id: number) => api<Teacher>(`/teacher/${id}`),
  createTeacher: (value: TeacherCreateInput) =>
    api<GeneratedCredentials>('/teacher', { method: 'POST', body: JSON.stringify(value) }),
  updateTeacher: (id: number, value: TeacherInput & { active: boolean }) =>
    api(`/teacher/${id}`, { method: 'PUT', body: JSON.stringify(value) }),
  remove: (type: 'student' | 'teacher', id: number) => api(`/${type}/${id}`, { method: 'DELETE' }),
  resetPassword: (id: number) =>
    api<GeneratedCredentials>(`/auth/password/${id}`, { method: 'POST' })
};
