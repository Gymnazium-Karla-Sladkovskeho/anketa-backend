import type { Student } from '$lib/core/api/contracts';

/** Retain existing group members even if they are absent from the current class directory. */
export function mergeStudents(directory: Student[], members: Student[]): Student[] {
  const students = new Map<number, Student>();
  for (const student of members) students.set(student.id, student);
  for (const student of directory)
    students.set(student.id, { ...students.get(student.id), ...student });
  return [...students.values()].sort(
    (a, b) =>
      a.lastname.localeCompare(b.lastname, 'cs') ||
      a.name.localeCompare(b.name, 'cs') ||
      a.id - b.id
  );
}

function searchText(value: string): string {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLocaleLowerCase()
    .trim();
}

export function filterStudents(students: Student[], query: string, className: string): Student[] {
  const words = searchText(query).split(/\s+/).filter(Boolean);
  return students.filter((student) => {
    if (className && student.class !== className) return false;
    const haystack = searchText(
      `${student.name} ${student.lastname} ${student.username ?? ''} ${student.class ?? ''}`
    );
    return words.every((word) => haystack.includes(word));
  });
}
