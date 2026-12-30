import { useState } from 'react'
import { useBodyRevision } from './commentStore.ts'
import type { PostBody } from './Post.ts'
import { postBody } from './postApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/**
 * Loads the body of the post or page with this slug, as readers see it. It loads again when a comment is saved, and while it does
 * the body loaded before stays on screen, so the reader keeps its selection and draft.
 */
export function usePostBody(slug: string): Remote<PostBody> {
  const revision = useBodyRevision()
  const [held, updateHeld] = useState<{ slug: string; body: PostBody } | null>(null)
  const remote = useRemote(`${slug}:${revision}`, (signal) => postBody(slug, signal).then((body) => {
    updateHeld({ slug, body })
    return body
  }))
  if (remote.state === 'loading' && held?.slug === slug) {
    return { state: 'loaded', value: held.body }
  }
  return remote
}
