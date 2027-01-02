import { useState } from 'react'

/** Toggles one issue in a set of expanded issues. */
function toggledOf(expanded: ReadonlySet<number>, issueId: number): ReadonlySet<number> {
  const next = new Set(expanded)
  if (next.has(issueId)) {
    next.delete(issueId)
  } else {
    next.add(issueId)
  }
  return next
}

/** The cards the reader has open; they stay open across refreshes, and the focused issue starts open. */
export function useExpandedIssues(focusedIssue: number | null) {
  const [expanded, updateExpanded] = useState<ReadonlySet<number>>(() => new Set(focusedIssue === null ? [] : [focusedIssue]))
  const toggle = (issueId: number) => updateExpanded((prev) => toggledOf(prev, issueId))
  return { expanded, updateExpanded, toggle }
}
