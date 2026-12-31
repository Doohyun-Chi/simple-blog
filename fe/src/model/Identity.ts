/** Mirrors `Identity` in be/apispec.yaml: who is signed in. */
export interface Identity {
  email: string
}

/** Why a sign-in just ended without a session: the `login` query the backend redirects with (see be/apispec.yaml). */
export type LoginFailure = 'failed' | 'unauthorized'

/** Where the visitor stands: still being checked, not signed in (maybe after a failed sign-in), or signed in. */
export type SessionState =
  | { status: 'loading' }
  | { status: 'anonymous'; failure: LoginFailure | null }
  | { status: 'signedIn'; email: string }

/** Whether the visitor is signed in, or null while the session is still being checked, so no action is taken on a guess. */
export function signedInOf(session: SessionState): boolean | null {
  return session.status === 'loading' ? null : session.status === 'signedIn'
}
