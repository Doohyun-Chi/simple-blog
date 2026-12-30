import { useSyncExternalStore } from 'react'

/** The post the visitor reads with comments on, and whether the visitor may resolve any thread of it. */
export interface Reading {
  slug: string
  canResolve: boolean
}

let selected: number | null = null
let reading: Reading | null = null
let revision = 0
const listeners = new Set<() => void>()

function publish() {
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

/** Selects the thread (its root comment's id) shown in the right column, or none. */
export function selectThread(threadId: number | null) {
  if (selected !== threadId) {
    selected = threadId
    publish()
  }
}

export function useSelectedThread(): number | null {
  return useSyncExternalStore(subscribe, () => selected)
}

/** Marks the post as read with comments; the reader ends it with `stopReading`. */
export function startReading(slug: string, canResolve: boolean) {
  reading = { slug, canResolve }
  publish()
}

/** Ends the reading and clears the selected thread, so the right column shows the recent posts again. */
export function stopReading() {
  reading = null
  selected = null
  publish()
}

export function useReading(): Reading | null {
  return useSyncExternalStore(subscribe, () => reading)
}

/** Tells every shown thread list to load again, after a comment, a reply or a resolve. */
export function notifyCommentsChanged() {
  revision += 1
  publish()
}

export function useCommentsRevision(): number {
  return useSyncExternalStore(subscribe, () => revision)
}
