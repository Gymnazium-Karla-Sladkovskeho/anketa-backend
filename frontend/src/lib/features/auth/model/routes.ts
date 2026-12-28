import type { Role } from './types';

const homes: Record<Role, string> = {
  student: '/fill',
  teacher: '/surveys',
  admin: '/surveys'
};

export const homeFor = (role: Role) => homes[role];
