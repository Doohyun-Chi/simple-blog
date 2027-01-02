import { useEffect, useRef } from 'react'
import { ArchitectureTab } from './Decision.ts'

/** The document title: a count of the questions that wait, then the tab and the post. The title the page had comes back on leaving. */
export function useArchitectureTitle(title: string, tab: ArchitectureTab, answering: number): void {
  const originalTitle = useRef(document.title)
  useEffect(() => () => {
    document.title = originalTitle.current
  }, [])
  useEffect(() => {
    const count = answering > 0 ? `(${answering}) ` : ''
    document.title = `${count}${tab === ArchitectureTab.WORKLOG ? 'Worklog' : 'ADR'} · ${title}`
  }, [answering, tab, title])
}
