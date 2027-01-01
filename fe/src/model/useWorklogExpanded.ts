import { useCallback, useState } from 'react'
import type { WorklogSummary } from './worklog.ts'
import { initialExpandedOf } from './worklogView.ts'

const NONE: ReadonlySet<number> = new Set<number>()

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

/**
 * Which worklogs of the list are open. The first list with a worklog fixes the starting choice (the open one, or else the most recent);
 * a later list read keeps it, so a worklog that appears does not fold the one the reader has open. A toggle is the reader's own choice.
 */
export function useWorklogExpanded(worklogs: WorklogSummary[]): { expanded: ReadonlySet<number>; toggle: (worklogId: number) => void } {
  const [starting, updateStarting] = useState<ReadonlySet<number> | null>(null)
  const [chosen, updateChosen] = useState<ReadonlySet<number> | null>(null)
  // The starting choice is made once, the first time the list has a worklog to choose from.
  if (starting === null && worklogs.length > 0) {
    updateStarting(initialExpandedOf(worklogs))
  }
  const base = starting ?? NONE
  const toggle = useCallback((worklogId: number) => {
    updateChosen((prev) => toggledSet(prev ?? base, worklogId))
  }, [base])
  return { expanded: chosen ?? base, toggle }
}
