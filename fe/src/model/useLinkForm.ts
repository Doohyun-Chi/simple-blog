import { useState } from 'react'
import type { PostSummary } from './Post.ts'
import {
  externalUrlOf,
  headingLinkUrl,
  headingOfLink,
  type LinkedPost,
  linkedPostOf,
  LinkTarget,
  linkTargetOf,
  postLinkUrl,
} from './postLink.ts'

export interface LinkForm {
  target: LinkTarget
  /** The text the link shows. */
  text: string
  /** The post chosen for an internal link. */
  post: LinkedPost | null
  /** The text of the heading chosen for a link within the body; null before one is chosen. */
  heading: string | null
  /** The URL typed for an external link. */
  typedUrl: string
  /** The URL the link gets, from the chosen post or the typed URL; '' when there is none yet. */
  url: string
  canSave: boolean
  choose: (target: LinkTarget) => void
  editText: (text: string) => void
  editUrl: (url: string) => void
  /** Picks a heading of the body to link to. A link without text yet takes the heading's text. */
  pickHeading: (heading: string) => void
  /** Picks a post to link to. A link without text yet takes the post's title. */
  pick: (post: PostSummary) => void
}

/** The URL the link gets for the kind of link chosen; '' while nothing is chosen for it. */
function urlOf(target: LinkTarget, chosen: { post: LinkedPost | null; heading: string | null; typedUrl: string }): string {
  if (target === LinkTarget.HEADING) {
    return chosen.heading === null ? '' : headingLinkUrl(chosen.heading)
  }
  if (target === LinkTarget.INTERNAL) {
    return chosen.post === null ? '' : postLinkUrl(chosen.post.slug)
  }
  return externalUrlOf(chosen.typedUrl)
}

/** The state of the link dialog, started from the link being edited: its URL and text, empty for a new link. */
export function useLinkForm(initialUrl: string, initialText: string): LinkForm {
  const [target, updateTarget] = useState(linkTargetOf(initialUrl))
  const [text, updateText] = useState(initialText)
  const [post, updatePost] = useState(linkedPostOf(initialUrl))
  const [typedUrl, updateTypedUrl] = useState(linkTargetOf(initialUrl) === LinkTarget.EXTERNAL ? initialUrl : '')
  const [heading, updateHeading] = useState(headingOfLink(initialUrl))
  const url = urlOf(target, { post, heading, typedUrl })

  function pick(summary: PostSummary) {
    updatePost({ slug: summary.slug, title: summary.title })
    updateText((current) => (current.trim() === '' ? summary.title : current))
  }

  function pickHeading(picked: string) {
    updateHeading(picked)
    updateText((current) => (current.trim() === '' ? picked : current))
  }

  return { target, text, post, heading, typedUrl, url, pickHeading, canSave: url !== '', choose: updateTarget, editText: updateText, editUrl: updateTypedUrl, pick }
}
