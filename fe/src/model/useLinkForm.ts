import { useState } from 'react'
import type { PostSummary } from './Post.ts'
import { externalUrlOf, type LinkedPost, linkedPostOf, LinkTarget, linkTargetOf, postLinkUrl } from './postLink.ts'

export interface LinkForm {
  target: LinkTarget
  /** The text the link shows. */
  text: string
  /** The post chosen for an internal link. */
  post: LinkedPost | null
  /** The URL typed for an external link. */
  typedUrl: string
  /** The URL the link gets, from the chosen post or the typed URL; '' when there is none yet. */
  url: string
  canSave: boolean
  choose: (target: LinkTarget) => void
  editText: (text: string) => void
  editUrl: (url: string) => void
  /** Picks a post to link to. A link without text yet takes the post's title. */
  pick: (post: PostSummary) => void
}

/** The state of the link dialog, started from the link being edited: its URL and text, empty for a new link. */
export function useLinkForm(initialUrl: string, initialText: string): LinkForm {
  const [target, updateTarget] = useState(linkTargetOf(initialUrl))
  const [text, updateText] = useState(initialText)
  const [post, updatePost] = useState(linkedPostOf(initialUrl))
  const [typedUrl, updateTypedUrl] = useState(linkTargetOf(initialUrl) === LinkTarget.EXTERNAL ? initialUrl : '')
  const url = target === LinkTarget.INTERNAL ? (post === null ? '' : postLinkUrl(post.slug)) : externalUrlOf(typedUrl)

  function pick(summary: PostSummary) {
    updatePost({ slug: summary.slug, title: summary.title })
    updateText((current) => (current.trim() === '' ? summary.title : current))
  }

  return { target, text, post, typedUrl, url, canSave: url !== '', choose: updateTarget, editText: updateText, editUrl: updateTypedUrl, pick }
}
