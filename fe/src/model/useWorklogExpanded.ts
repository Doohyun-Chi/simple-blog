import { useCallback, useState } from 'react'
import type { WorklogSummary } from './worklog.ts'
import { initialExpandedOf } from './worklogView.ts'

/** Toggles one id in a set of expanded ids. */
function toggledSet(expanded: ReadonlySet<number>, worklogId: number): ReadonlySet<number> {
  const next = new Set(expanded)
  if (next.has(worklogId)) {
    next.delete(worklogId)
  } else {
    next.add(worklogId)
  }
  return next
}

/** Which worklogs of the list are open: the reader's choice, or until a choice is made the open (or most recent) one. */
export function useWorklogExpanded(worklogs: WorklogSummary[]): { expanded: ReadonlySet<number>; toggle: (worklogId: number) => void } {
  const [chosen, updateChosen] = useState<ReadonlySet<number> | null>(null)
  const expanded = chosen ?? initialExpandedOf(worklogs)
  const toggle = useCallback((worklogId: number) => {
    updateChosen((prev) => toggledSet(prev ?? initialExpandedOf(worklogs), worklogId))
  }, [worklogs])
  return { expanded, toggle }
}
