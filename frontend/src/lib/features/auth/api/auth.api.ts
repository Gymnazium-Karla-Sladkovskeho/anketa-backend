import { api, clearAccessToken, setAccessToken } from '$lib/core/api';
import type { CurrentUserResponse, LoginRequest, TokenResponse } from '$lib/core/api/contracts';
import type { Credentials, Role, User } from '../model/types';
import { session } from '../model/session.svelte';

function normalizeRole(role: string): Role {
  switch (role) {
    case 'ROLE_STUDENT':
    case 'student':
    case 'žák':
      return 'student';
    case 'ROLE_TEACHER':
    case 'teacher':
    case 'učitel':
      return 'teacher';
    case 'ROLE_ADMIN':
    case 'admin':
      return 'admin';
    default:
      throw new Error(`Unsupported user role: ${role}`);
  }
}

export async function login(credentials: Credentials): Promise<User> {
  clearAccessToken();
  try {
    const token = await api<TokenResponse>('/auth', {
      method: 'POST',
      body: JSON.stringify({
        username: credentials.login,
        password: credentials.password
      } satisfies LoginRequest)
    });
    if (
      !token.access_token ||
      token.token_type?.toLowerCase() !== 'bearer' ||
      !(token.expires_in > 0)
    ) {
      throw new Error('Invalid authentication response');
    }
    setAccessToken(token.access_token, token.expires_in);
    const profile = await api<CurrentUserResponse & { must_change_password?: boolean }>('/auth/me');
    const role = normalizeRole(profile.role);
    return {
      username: credentials.login,
      name: `${profile.name} ${profile.lastname}`.trim(),
      role,
      mustChangePassword: role === 'student' && profile.must_change_password === true
    };
  } catch (error) {
    clearAccessToken();
    throw error;
  }
}

export async function changePassword(password: string): Promise<void> {
  const user = session.user;
  await api('/auth/password', { method: 'PATCH', body: JSON.stringify({ password }) });
  if (user && session.user === user) user.mustChangePassword = false;
}
