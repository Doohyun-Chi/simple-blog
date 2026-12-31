import { useSyncExternalStore } from 'react'

/** The name of the selected circle as it was last known, kept per tab with its slug (#150). */
const STORAGE_KEY = 'selected-circle-name'

const listeners = new Set<() => void>()

/** The value kept in memory when sessionStorage cannot be used, so the name still lasts this page. */
let heldWithoutStorage: string | null = null

interface KnownName {
  slug: string
  name: string
}

function readRaw(): string | null {
  try {
    return window.sessionStorage.getItem(STORAGE_KEY)
  } catch {
    return heldWithoutStorage
  }
}

function writeRaw(raw: string) {
  try {
    window.sessionStorage.setItem(STORAGE_KEY, raw)
  } catch {
    heldWithoutStorage = raw
  }
  listeners.forEach((listener) => listener())
}

function subscribe(listener: () => void): () => void {
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
  }
}

function knownOf(raw: string | null): KnownName | null {
  if (raw === null) {
    return null
  }
  try {
    return JSON.parse(raw) as KnownName
  } catch {
    return null
  }
}

/** Keeps the name of a circle with its slug for this tab, so the header can show it on the next page at once. */
export function rememberCircleName(slug: string, name: string) {
  const known = knownOf(readRaw())
  if (known?.slug !== slug || known.name !== name) {
    writeRaw(JSON.stringify({ slug, name }))
  }
}

/** The name the header shows for the selected circle, or null while it is not known for that circle. */
export function useKnownCircleName(slug: string | null): string | null {
  const raw = useSyncExternalStore(subscribe, readRaw, () => null)
  const known = knownOf(raw)
  return slug !== null && known?.slug === slug ? known.name : null
}
