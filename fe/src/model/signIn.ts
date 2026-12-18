import { googleLoginUrl, returnPathOf } from './identityApi.ts'

/** Starts the Google sign-in from the page shown; the backend sends the browser back to that page once signed in. */
export function startSignIn(): void {
  window.location.assign(googleLoginUrl(returnPathOf(window.location)))
}
