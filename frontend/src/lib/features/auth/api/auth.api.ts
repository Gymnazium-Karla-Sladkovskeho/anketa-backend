import { api, clearAccessToken, setAccessToken } from '$lib/core/api';
import type { CurrentUserResponse, LoginRequest, TokenResponse } from '$lib/core/api/contracts';
import type { Credentials, Role, User } from '../model/types';

function normalizeRole(role: string): Role {
  switch (role) {
    case 'ROLE_STUDENT':
      return 'student';
    case 'ROLE_TEACHER':
      return 'teacher';
    case 'ROLE_ADMIN':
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
    const profile = await api<CurrentUserResponse>('/auth/me');
    return {
      username: credentials.login,
      name: `${profile.name} ${profile.lastname}`.trim(),
      role: normalizeRole(profile.role)
    };
  } catch (error) {
    clearAccessToken();
    throw error;
  }
}

export async function changePassword(password: string): Promise<void> {
  await api('/auth/password', { method: 'PATCH', body: JSON.stringify({ password }) });
}
