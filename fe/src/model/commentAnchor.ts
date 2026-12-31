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

/**
 * The threads in the order their comment links come in the body, the first link first. A thread without a link in the body (a
 * comment on the whole post) goes last, in its own order.
 */
export function orderedByBody(threads: CommentThread[], body: HTMLElement | null): CommentThread[] {
  const keys = body === null ? [] : linksOf(body).map((link) => anchorKeyOf(link.getAttribute('href')))
  const positionOf = (thread: CommentThread) => {
    const index = keys.indexOf(anchorKeyOf(thread.comment.anchorUrl))
    return index === -1 ? keys.length : index
  }
  return [...threads].sort((first, second) => positionOf(first) - positionOf(second))
}

/**
 * Whether a picked range touches a comment link already in the post's content: inside a link, or crossing one of its edges. Such a
 * text is already commented on, so a new comment on it is refused by the backend.
 */
export function overlapsLink(range: Range | null): boolean {
  const content = document.querySelector<HTMLElement>('.post-article-content')
  return range !== null && content !== null && linksOf(content).some((link) => range.intersectsNode(link))
}

/** The places a comment icon never goes: headings, code, Mermaid diagrams and ordinary links (a comment link is still listed). */
const NO_COMMENT_SELECTOR =
  'h1,h2,h3,h4,h5,h6,pre,code,.mermaid-diagram,.mermaid-diagram-failed,a:not([href*="/comment/"])'

/** The blocks a comment's text must stay inside; a text across two of them gets no icon. */
const BLOCK_SELECTOR = 'p,li,blockquote,td,th,h1,h2,h3,h4,h5,h6,pre'

/** The block a node is in, or the content itself when it is in none. */
function blockOf(node: Node, content: Element): Element {
  const element = node instanceof Element ? node : node.parentElement
  return element?.closest(BLOCK_SELECTOR) ?? content
}

/**
 * Whether a picked range may carry a comment icon: its text is in one block, and it touches no heading, code, diagram or ordinary
 * link.
 */
export function commentableOf(range: Range, content: Element): boolean {
  if (!content.contains(range.commonAncestorContainer) || blockOf(range.startContainer, content) !== blockOf(range.endContainer, content)) {
    return false
  }
  return !Array.from(content.querySelectorAll(NO_COMMENT_SELECTOR)).some((element) => range.intersectsNode(element))
}

/** The text nodes under a node; a text node is its own only text. */
function textNodesOf(root: Node): Text[] {
  if (root.nodeType === Node.TEXT_NODE) {
    return [root as Text]
  }
  const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT)
  const nodes: Text[] = []
  for (let node = walker.nextNode(); node !== null; node = walker.nextNode()) {
    nodes.push(node as Text)
  }
  return nodes
}

/** The part of a text node the range selects, cut to its non-blank text; null when the selected part is blank. */
function selectedSpanOf(node: Text, range: Range): { node: Text; start: number; end: number } | null {
  const low = node === range.startContainer ? range.startOffset : 0
  const high = node === range.endContainer ? range.endOffset : node.length
  const slice = node.data.slice(low, high)
  if (slice.trim() === '') {
    return null
  }
  return { node, start: low + slice.length - slice.trimStart().length, end: low + slice.trimEnd().length }
}

/**
 * The selection's range from its first to its last non-blank text, so a triple click (which ends at the start of the next block) and
 * a blank at either end leave no trace. Null when nothing non-blank is selected.
 */
export function trimmedRangeOf(range: Range): Range | null {
  const spans = textNodesOf(range.commonAncestorContainer)
    .filter((node) => range.intersectsNode(node))
    .map((node) => selectedSpanOf(node, range))
    .filter((span) => span !== null)
  const first = spans[0]
  const last = spans[spans.length - 1]
  if (first === undefined || last === undefined) {
    return null
  }
  const trimmed = range.cloneRange()
  trimmed.setStart(first.node, first.start)
  trimmed.setEnd(last.node, last.end)
  return trimmed
}
