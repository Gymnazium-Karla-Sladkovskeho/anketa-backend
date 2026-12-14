// Public API of the 'auth' feature. Other code imports only from here.
export { default as LoginPage } from './components/LoginPage.svelte';
export { default as ChangePasswordPage } from './components/ChangePasswordPage.svelte';
export { default as SessionExpiredDialog } from './components/SessionExpiredDialog.svelte';
export { session, logout, expireSession } from './model/session.svelte';
export { homeFor } from './model/routes';
export { requireRole, requireAuthenticated } from './guards';
export type { Role, User } from './model/types';

export { changePassword } from './api/auth.api';
