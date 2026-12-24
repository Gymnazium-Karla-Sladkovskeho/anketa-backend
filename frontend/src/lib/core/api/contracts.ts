/**
 * Backend DTOs, checked against the Kotlin source where the route exists and against
 * documentation/dev/swagger.json (a draft) where it does not. See docs/api/README.md.
 */
export type LoginRequest = { username: string; password: string };
export type TokenResponse = { access_token: string; token_type: string; expires_in: number };
export type CurrentUserResponse = { name: string; lastname: string; role: string };
export type GeneratedCredentials = { username: string; password: string };
export type TeacherInput = { name: string; lastname: string };
export type TeacherCreateInput = TeacherInput & { username: string };
export type Teacher = TeacherInput & { id: number; active: boolean; username: string };
// Kotlin requires a class for both writes and a username only when creating a student.
export type StudentInput = TeacherInput & { class: string };
export type StudentCreateInput = StudentInput & { username: string };
export type Student = TeacherInput & { id: number; class: string; username: string };
export type SchoolClass = { name: string };
// One type for POST and PUT: Kotlin also accepts a missing name, but the editor always requires one.
export type StudentListInput = { name: string; students: number[] };
export type StudentList = { id: number; name: string | null; students: Student[] };
export type StudentListSummary = { id: number; name: string };
// Follow the discriminator mapping; the CLOSE/NUMERIC enums are typos in the supplied spec.
export type Question =
  | { type: 'OPEN'; name: string; mandatory: boolean }
  | { type: 'CLOSE'; name: string; mandatory: boolean; choices: { name: string }[] }
  | { type: 'NUMERIC'; name: string; mandatory: boolean };
export type TemplateInput = { name: string; questions: Question[] };
export type Template = TemplateInput & { id: number };
export type TemplateSummary = Pick<Template, 'id' | 'name'>;
export type PollInput = { name: string; from: string; to: string; questions?: Question[] };
export type PollSummary = Omit<PollInput, 'questions'> & { id: number; teacher: Teacher };
export type Poll = PollSummary & { questions?: Question[] };
// The backend serialises every JSON body in snake_case, pages included.
export type Page<T> = {
  page: number;
  total_pages: number;
  page_size: number;
  payload: T[];
};
export type TeacherPage = Page<Teacher>;
export type PollPage = Page<PollSummary>;
// Response submission DTO intentionally omitted: poll_resp_cr is contradictory and lacks anonymity.
