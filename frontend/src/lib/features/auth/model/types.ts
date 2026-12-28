export type Role = 'student' | 'teacher' | 'admin';
export type User = { username: string; name: string; role: Role };
export type Credentials = { login: string; password: string };
