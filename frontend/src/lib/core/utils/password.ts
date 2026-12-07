/** Matches AuthRoutes.kt in the supplied backend copy, using UTF-16 code units. */
export function passwordIssue(password: string): 'short' | 'simple' | null {
    if (password.length < 7) return 'short';

    for (let index = 0; index < password.length - 1; index++) {
        if (Math.abs(password.charCodeAt(index) - password.charCodeAt(index + 1)) > 1) {
            return null;
        }
    }

    return 'simple';
}
