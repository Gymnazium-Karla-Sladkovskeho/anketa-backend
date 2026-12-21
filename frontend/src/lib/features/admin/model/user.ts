import type { Student, Teacher } from '$lib/core/api/contracts';

export type User = Student | Teacher;
export type UserKind = 'student' | 'teacher';

export const fullName = (user: User) => `${user.name} ${user.lastname}`;
