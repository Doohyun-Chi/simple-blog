import { useCallback, useState } from 'react'

function withNotice(notices: Record<number, string>, issueId: number, text: string | null): Record<number, string> {
  const next = { ...notices }
  if (text === null) {
    delete next[issueId]
  } else {
    next[issueId] = text
  }
  return next
}

/** The line each issue shows about its last approval that did not go through, by issue id. */
export function useWriteNotices() {
  const [notices, updateNotices] = useState<Record<number, string>>({})
  const setNotice = useCallback((issueId: number, text: string | null) => {
    updateNotices((prev) => withNotice(prev, issueId, text))
  }, [])
  return { noticeOf: (issueId: number): string | null => notices[issueId] ?? null, setNotice }
}
