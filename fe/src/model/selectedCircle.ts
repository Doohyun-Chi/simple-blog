import { useEffect, useRef, useSyncExternalStore } from 'react'
import { ApiError } from './apiClient.ts'
import type { CircleList } from './Circle.ts'
import type { SessionState } from './Identity.ts'
import { isEditorRoute } from './contentLayout.ts'
import type { Route } from './route.ts'
import { circlePathOf } from './routePath.ts'
import { rememberCircleName } from './selectedCircleName.ts'
import type { Remote } from './useRemote.ts'

/** The selected circle of this browser tab (#149). Read and written only here. */
const STORAGE_KEY = 'selected-circle'

const listeners = new Set<() => void>()

/** The slug of a circle this page found gone (its page answered 404, or it is not listed): it is no selection on this page. */
let gone: string | null = null

/** The selection kept in memory when sessionStorage cannot be used, so it still lasts this page. */
let heldWithoutStorage: string | null = null

function readStored(): string | null {
  try {
    return window.sessionStorage.getItem(STORAGE_KEY)
  } catch {
    return heldWithoutStorage
  }
}

function writeStored(slug: string | null) {
  try {
    if (slug === null) {
      window.sessionStorage.removeItem(STORAGE_KEY)
    } else {
      window.sessionStorage.setItem(STORAGE_KEY, slug)
    }
  } catch {
    heldWithoutStorage = slug
  }
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

/** Clears the selection: after a logout, a circle that is gone or that the visitor left, or when the circle is not found. */
export function clearSelectedCircle() {
  writeStored(null)
}

/** Forgets a circle the page found gone; its name must not stay on the header or lead 새글 there. */
export function forgetCircle(slug: string) {
  gone = slug
  writeStored(null)
}

/** Forgets the circle when the error is the 404 of its page; any other error keeps it. */
export function forgetCircleOnNotFound(slug: string, error: unknown) {
  if (error instanceof ApiError && error.status === 404) {
    forgetCircle(slug)
  }
}

/** The selection as the tab last kept it, for an action that leaves the screen, such as leaving a new post. */
export function storedSelectedCircle(): string | null {
  return readStored()
}

/** The front page of the selected circle, else home: where the site name and leaving a new post go. */
export function homePathOf(slug: string | null): string {
  return slug === null ? '/' : circlePathOf(slug)
}

/**
 * Keeps the selection to the circles the visitor is in: a selected circle that is gone or left is cleared, and the name of a
 * listed circle is kept for the header (#150). Nothing changes while the list loads or when there is none.
 */
export function useListedSelection(circles: Remote<CircleList | null>, selected: string | null) {
  const listed = circles.state === 'loaded' ? circles.value : null
  const found = listed?.circles.find((circle) => circle.slug === selected)
  useEffect(() => {
    if (listed === null || selected === null) {
      return
    }
    if (found === undefined) {
      forgetCircle(selected)
    } else {
      rememberCircleName(found.slug, found.name)
    }
  }, [listed, selected, found])
}

/**
 * The circle selected after a route (#149): a circle's screens select their circle, the front page clears the selection,
 * and every other route keeps the one it had.
 */
export function selectionAfter(route: Route, current: string | null): string | null {
  if (route.kind === 'circle') {
    return route.slug
  }
  return route.kind === 'home' ? null : current
}

/**
 * The selection a screen shows. An anonymous visitor has none outside the editor, which keeps its draft and its circle through
 * a sign-in again.
 */
export function selectionOf(route: Route, session: SessionState, stored: string | null): string | null {
  if (session.status === 'anonymous' && !isEditorRoute(route)) {
    return null
  }
  return selectionAfter(route, stored)
}

/**
 * The selected circle of the screen, decided from the route and the session during render, so the combo and the header do not
 * flash the main screen. The tab keeps what the screen shows, and a page restored from the back-forward cache sets it again.
 */
export function useSelectedCircle(route: Route, session: SessionState): string | null {
  const stored = useSyncExternalStore(subscribe, readStored, () => null)
  const goneSlug = useSyncExternalStore(subscribe, () => gone, () => null)
  const shown = selectionOf(route, session, stored)
  const selected = shown !== null && shown === goneSlug ? null : shown
  const latest = useRef(selected)
  useEffect(() => {
    latest.current = selected
    writeStored(selected)
  }, [selected])
  useEffect(() => {
    function restore(event: PageTransitionEvent) {
      if (event.persisted) {
        writeStored(latest.current)
      }
    }
    window.addEventListener('pageshow', restore)
    return () => window.removeEventListener('pageshow', restore)
  }, [])
  return selected
}
