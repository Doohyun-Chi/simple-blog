import { useEffect, useRef, useState } from 'react'
import type { PostVersion } from './PostConflict.ts'
import { postVersion } from './postApi.ts'
import type { PostVersionHandle } from './usePostVersion.ts'

const MILLIS_PER_MINUTE = 60_000

interface StaleCheckOptions {
  /** The slug of the post as saved, null while it is not saved yet and there is nothing to be stale. */
  slug: string | null
  version: PostVersionHandle
  /** Minutes without a key after which the editor is idle (`UserSetting.idleInterval`). */
  idleMinutes: number
}

/**
 * Finds out that the post was saved elsewhere while the editor sat idle. The editor is idle from when it opens, and again
 * after `idleMinutes` without a key; the first key after that asks `GET /post/{slug}/version` once, never again until the editor has
 * been idle anew. It never polls and never blocks typing. `stale` is the newer version when it differs from the one the editor
 * read; saving stays possible and is checked again by the backend.
 */
export function useStaleCheck({ slug, version, idleMinutes }: StaleCheckOptions) {
  const lastKey = useRef<number | null>(null)
  const [stale, updateStale] = useState<PostVersion | null>(null)
  useEffect(() => {
    lastKey.current = Date.now()
  }, [])
  async function check(savedSlug: string) {
    try {
      const latest = await postVersion(savedSlug)
      updateStale(latest.version === version.current() ? null : latest)
    } catch (error: unknown) {
      console.error(error)
    }
  }
  /** Call on every key typed in the editor. */
  function typed() {
    const now = Date.now()
    const idle = lastKey.current === null || now - lastKey.current >= idleMinutes * MILLIS_PER_MINUTE
    lastKey.current = now
    if (idle && slug !== null) {
      void check(slug)
    }
  }
  return { stale, typed, clear: () => updateStale(null) }
}
