import { requireAuthenticated } from '$lib/features/auth';

export const load = () => {
  requireAuthenticated();
};
