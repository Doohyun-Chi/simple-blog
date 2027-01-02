import { ArchitectureTab } from './Decision.ts'
import { useWorklogExpanded } from './useWorklogExpanded.ts'
import { useWorklogList } from './useWorklogList.ts'

/** The worklog list of the Worklog tab and which of its rows are open. The list is read only while the tab is shown. */
export function useWorklogTab(slug: string, intervalMs: number, tab: ArchitectureTab) {
  const worklogBoard = useWorklogList(slug, intervalMs, tab === ArchitectureTab.WORKLOG)
  const worklogRows = useWorklogExpanded(worklogBoard.worklogs)
  return { worklogBoard, worklogRows }
}
