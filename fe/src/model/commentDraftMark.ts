const DRAFT_HIGHLIGHT = 'comment-draft'

/**
 * Marks the text of the comment being written, so it stays visible in the body while the visitor types. The CSS Custom Highlight
 * API marks the range without changing the page's markup; where the API is missing, nothing is marked.
 */
export function markDraftText(range: Range | null) {
  if (range !== null && typeof CSS !== 'undefined' && 'highlights' in CSS) {
    CSS.highlights.set(DRAFT_HIGHLIGHT, new Highlight(range))
  }
}

export function unmarkDraftText() {
  if (typeof CSS !== 'undefined' && 'highlights' in CSS) {
    CSS.highlights.delete(DRAFT_HIGHLIGHT)
  }
}
