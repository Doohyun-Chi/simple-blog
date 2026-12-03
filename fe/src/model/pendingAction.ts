import { googleLoginUrl, returnPathOf } from './identityApi.ts'

/** What a visitor pressed before signing in: the like or the bookmark of a post, to be done again once they are signed in. */
export const PendingKind = { LIKE: 'like', BOOKMARK: 'bookmark' } as const
export type PendingKind = (typeof PendingKind)[keyof typeof PendingKind]

export interface PendingAction {
  kind: PendingKind
  /** The slug of the post as readers see it. */
  slug: string
}

const STORAGE_KEY = 'simple-blog:pending-action'
/** How long a pressed action waits for the sign-in to end, per fe/DESIGN.md. */
const PENDING_MILLIS = 10 * 60 * 1000

interface StoredAction extends PendingAction {
  at: number
}

function isPendingKind(value: unknown): value is PendingKind {
  return Object.values(PendingKind).includes(value as PendingKind)
}

/** Forgets the action that waits for a sign-in. */
export function forgetPendingAction() {
  sessionStorage.removeItem(STORAGE_KEY)
}

/** The action that waits for a sign-in, taken out of the storage so it is done once; null when there is none or it is too old. */
export function takePendingAction(now: number = Date.now()): PendingAction | null {
  const text = sessionStorage.getItem(STORAGE_KEY)
  forgetPendingAction()
  const stored = text === null ? null : (JSON.parse(text) as Partial<StoredAction>)
  const fresh = stored?.at !== undefined && now - stored.at < PENDING_MILLIS
  return fresh && isPendingKind(stored.kind) && typeof stored.slug === 'string' ? { kind: stored.kind, slug: stored.slug } : null
}

/** Keeps the action of a visitor who is not signed in and sends them to sign in, coming back to the page they are on. */
export function signInThenRedo(action: PendingAction) {
  const stored: StoredAction = { ...action, at: Date.now() }
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(stored))
  window.location.assign(googleLoginUrl(returnPathOf(window.location)))
}
