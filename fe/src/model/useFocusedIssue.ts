import { useEffect, useRef, useState } from 'react'

/** The issue the address names with `?issue={id}`, or null when it names none. */
function issueIdOfLocation(): number | null {
  const value = new URLSearchParams(window.location.search).get('issue')
  return value === null || !/^\d+$/.test(value) ? null : Number(value)
}

/** Brings an issue into view: its card when it is in the answer section, otherwise its row. */
function showIssue(issueId: number): void {
  const target = document.getElementById(`issue-${issueId}`) ?? document.getElementById(`row-${issueId}`)
  target?.scrollIntoView({ block: 'center' })
}

/**
 * The issue the screen was opened for, or null. It is brought into view once, when the board is first checked, so that the reader
 * lands on it.
 */
export function useFocusedIssue(checkedAt: Date | null): number | null {
  const [focused] = useState(issueIdOfLocation)
  const scrolled = useRef(false)
  useEffect(() => {
    if (!scrolled.current && focused !== null && checkedAt !== null) {
      scrolled.current = true
      window.requestAnimationFrame(() => showIssue(focused))
    }
  }, [focused, checkedAt])
  return focused
}
