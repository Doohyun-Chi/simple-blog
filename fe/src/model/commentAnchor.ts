import type { CommentThread } from './Comment.ts'

/** The key of a comment link (`.../comment/{key}`), or null for an address that is not one. */
export function anchorKeyOf(href: string | null): string | null {
  const match = /\/comment\/([A-Za-z0-9_-]+)$/.exec(href ?? '')
  return match === null ? null : match[1]
}

/** The thread whose root comment was made on the text of this comment link. */
export function threadOfKey(threads: CommentThread[], key: string | null): CommentThread | undefined {
  return key === null ? undefined : threads.find((thread) => anchorKeyOf(thread.comment.anchorUrl) === key)
}

function linksOf(body: HTMLElement): HTMLAnchorElement[] {
  return Array.from(body.querySelectorAll<HTMLAnchorElement>('a[href*="/comment/"]'))
}

/** Highlights every comment link of the body, and marks the link of the selected thread. */
export function markLinks(body: HTMLElement, threads: CommentThread[], selected: number | null) {
  const selectedKey = anchorKeyOf(threads.find((thread) => thread.comment.id === selected)?.comment.anchorUrl ?? null)
  linksOf(body).forEach((link) => {
    link.classList.add('comment-highlight')
    link.classList.toggle('is-selected', selectedKey !== null && anchorKeyOf(link.getAttribute('href')) === selectedKey)
  })
}

/** Scrolls to the text of a thread's comment link in the body and focuses it; a whole-post comment has no text to go to. */
export function focusHighlight(body: HTMLElement | null, thread: CommentThread) {
  const key = anchorKeyOf(thread.comment.anchorUrl)
  const link = linksOf(body ?? document.body).find((candidate) => anchorKeyOf(candidate.getAttribute('href')) === key)
  link?.scrollIntoView({ block: 'center' })
  link?.focus()
}
