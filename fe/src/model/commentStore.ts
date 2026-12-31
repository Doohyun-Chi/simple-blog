import { useSyncExternalStore } from 'react'

/** The post the visitor reads with comments: its slug, the version of the body shown, and whether the visitor may resolve any thread. */
export interface Reading {
  slug: string
  version: number
  canResolve: boolean
}

/**
 * A comment being written on a text the visitor picked in the body. The id tells one draft from the next; the range is where the
 * text was when the visitor picked it, kept so the text stays marked while the comment is written.
 */
export interface Draft {
  id: number
  anchorText: string
  range: Range | null
}

let selected: number | null = null
let draft: Draft | null = null
let reading: Reading | null = null
let revision = 0
let bodyRevision = 0
let draftCount = 0
let picks = 0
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

/** Selects the thread (its root comment's id) shown in the right column, or none; it also closes a draft. */
export function selectThread(threadId: number | null) {
  if (threadId !== null) {
    picks += 1
  } else if (selected === null && draft === null) {
    return
  }
  selected = threadId
  draft = null
  publish()
}

/** Counts every pick of a thread or a text, even of the thread already selected, so each pick can show the right column again. */
export function useSelectionPicks(): number {
  return useSyncExternalStore(subscribe, () => picks)
}

export function useSelectedThread(): number | null {
  return useSyncExternalStore(subscribe, () => selected)
}

/** Opens a comment on the picked text in the right column; it closes the selected thread. */
export function openDraft(anchorText: string, range: Range | null) {
  draftCount += 1
  picks += 1
  selected = null
  draft = { id: draftCount, anchorText, range }
  publish()
}

export function useDraft(): Draft | null {
  return useSyncExternalStore(subscribe, () => draft)
}

/** Marks the post as read with comments; the reader ends it with `stopReading`. The version is set by `setReadingVersion`. */
export function startReading(slug: string, canResolve: boolean) {
  reading = { slug, version: 0, canResolve }
  publish()
}

/** Ends the reading and clears the selection and the draft, so the right column shows the recent posts again. */
export function stopReading() {
  reading = null
  selected = null
  draft = null
  publish()
}

export function useReading(): Reading | null {
  return useSyncExternalStore(subscribe, () => reading)
}

/** Keeps the body version in step with a saved comment, which the backend answers with the post's version. */
export function setReadingVersion(version: number) {
  if (reading !== null) {
    reading = { ...reading, version }
    publish()
  }
}

/** Tells every shown thread list to load again, after a comment, a reply or a resolve. */
export function notifyCommentsChanged() {
  revision += 1
  publish()
}

export function useCommentsRevision(): number {
  return useSyncExternalStore(subscribe, () => revision)
}

/** Tells the reader to read the body again, after a comment is saved: the body shows the new comment link. */
export function notifyBodyChanged() {
  bodyRevision += 1
  publish()
}

export function useBodyRevision(): number {
  return useSyncExternalStore(subscribe, () => bodyRevision)
}
