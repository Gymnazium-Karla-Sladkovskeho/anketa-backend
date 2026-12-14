import type { Student } from '$lib/core/api/contracts';
import { matchesSearch } from '$lib/core/utils';

/** Directory students plus current group members that the class directory does not return. */
export function mergeStudents(directory: Student[], members: Student[]): Student[] {
  const students = new Map<number, Student>();
  for (const student of members) students.set(student.id, student);
  for (const student of directory) {
    students.set(student.id, { ...students.get(student.id), ...student });
  }
  return [...students.values()].sort(
    (a, b) =>
      a.lastname.localeCompare(b.lastname, 'cs') ||
      a.name.localeCompare(b.name, 'cs') ||
      a.id - b.id
  );
}

export function filterStudents(students: Student[], query: string, className: string): Student[] {
  return students.filter(
    (student) =>
      (!className || student.class === className) &&
      matchesSearch(
        `${student.name} ${student.lastname} ${student.username ?? ''} ${student.class ?? ''}`,
        query
      )
  );
}
