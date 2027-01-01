import { type Dispatch, type SetStateAction, useCallback, useEffect, useRef, useState } from 'react'
import { ArchitectureAnswerSection } from '../component/ArchitectureAnswerSection.tsx'
import { ArchitectureIssueSection } from '../component/ArchitectureIssueSection.tsx'
import { ArchitectureRefreshBar } from '../component/ArchitectureRefreshBar.tsx'
import { ArchitectureTabs } from '../component/ArchitectureTabs.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { ArchitectureTab, type DecisionIssue } from '../model/Decision.ts'
import { postBody } from '../model/postApi.ts'
import { answerKindOf, handoffIdsOf } from '../model/decisionRules.ts'
import { saveInterval, savedIntervalOf } from '../model/decisionRefresh.ts'
import { DecisionScreenContext } from '../model/decisionScreen.ts'
import { useLeaveGuard } from '../model/useLeaveGuard.ts'
import { useNow } from '../model/useNow.ts'
import { type DecisionBoard, BoardStatus, useDecisionIssues } from '../model/useDecisionIssues.ts'
import { useDecisionDrafts } from '../model/useDecisionDrafts.ts'
import { useAnswerCards } from '../model/useAnswerCards.ts'
import { useDecisionWrites } from '../model/useDecisionWrites.ts'
import { useRemote } from '../model/useRemote.ts'
import { useWorklogList } from '../model/useWorklogList.ts'
import { initialExpandedOf } from '../model/worklogView.ts'
import { WorklogTab } from '../component/WorklogTab.tsx'
import './ArchitecturePage.css'

/** How often the waiting times are counted again, in milliseconds. */
const NOW_EVERY_MS = 30000

interface ArchitecturePageProps {
  slug: string
  tab: ArchitectureTab
}

/** The ADR screen of a post with the ARCHITECTURE integration. A post that the reader may not see shows the same not-found text. */
export function ArchitecturePage({ slug, tab }: ArchitecturePageProps) {
  const post = useRemote(`architecture-post:${slug}`, (signal) => postBody(slug, signal))
  if (post.state === 'failed') {
    return <StatusMessage>글을 찾을 수 없습니다.</StatusMessage>
  }
  if (post.state === 'loading') {
    return <StatusMessage>불러오는 중…</StatusMessage>
  }
  return <ArchitectureScreen key={slug} slug={slug} title={post.value.title} tab={tab} />
}

/** The ids of a key made by `answerKey`, where an empty key holds none. */
function idsOf(key: string): number[] {
  return key === '' ? [] : key.split(',').map(Number)
}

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

/** What a tab's board shows of its check: the state and when it was checked. */
type BoardView = Pick<DecisionBoard, 'status' | 'checkedAt' | 'failed'>

/** The text a status line shows in place of the issues, or null when the issues can show. */
function statusTextOf(board: BoardView): string | null {
  if (board.checkedAt !== null) {
    return null
  }
  if (board.status === BoardStatus.SIGNED_OUT) {
    return '로그인이 만료되었습니다.'
  }
  return board.failed ? '새로고침하지 못했습니다.' : '불러오는 중…'
}

/** Opens the issues this reader handled that left the answer section, and focuses the first, so the reader stays on it. */
function handOffTo(issueIds: number[], updateExpanded: Dispatch<SetStateAction<ReadonlySet<number>>>): void {
  updateExpanded((prev) => new Set([...prev, ...issueIds]))
  window.requestAnimationFrame(() => document.getElementById(`row-${issueIds[0]}`)?.focus())
}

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

interface ArchitectureScreenProps {
  slug: string
  title: string
  tab: ArchitectureTab
}

/** The screen itself: its board, the open forms, the writes, and the title of the browser tab. */
function ArchitectureScreen({ slug, title, tab }: ArchitectureScreenProps) {
  const [intervalMs, updateIntervalMs] = useState(savedIntervalOf)
  const handled = useRef(new Set<number>())
  // A write marks its issue only when the issue was in the answer section before the write.
  const markHandled = useCallback((issue: DecisionIssue) => {
    if (answerKindOf(issue) !== null) {
      handled.current.add(issue.id)
    }
  }, [])
  const board = useDecisionIssues(slug, intervalMs)
  const drafts = useDecisionDrafts()
  const writes = useDecisionWrites({ slug, merge: board.merge, expire: board.expire, handled: markHandled })
  const now = useNow(NOW_EVERY_MS)
  const [focusedIssue] = useState(issueIdOfLocation)
  const [expanded, updateExpanded] = useState<ReadonlySet<number>>(() => new Set(focusedIssue === null ? [] : [focusedIssue]))
  const scrolled = useRef(false)
  const worklogBoard = useWorklogList(slug, intervalMs)
  const [worklogToggles, updateWorklogExpanded] = useState<ReadonlySet<number> | null>(null)
  const worklogExpanded = worklogToggles ?? initialExpandedOf(worklogBoard.worklogs)
  const toggleWorklog = (worklogId: number) => updateWorklogExpanded((prev) => toggledOf(prev ?? worklogExpanded, worklogId))
  const bar = tab === ArchitectureTab.WORKLOG ? worklogBoard : board
  const { answering, cards } = useAnswerCards(board.issues, drafts.openIssueIds)
  const cardKey = cards.map((issue) => issue.id).join(',')
  const previousKey = useRef(cardKey)
  const originalTitle = useRef(document.title)

  useLeaveGuard(drafts.isDirty)
  useEffect(() => () => {
    document.title = originalTitle.current
  }, [])
  useEffect(() => {
    const count = answering.length > 0 ? `(${answering.length}) ` : ''
    document.title = `${count}${tab === ArchitectureTab.WORKLOG ? 'Worklog' : 'ADR'} · ${title}`
  }, [answering.length, tab, title])
  useEffect(() => {
    if (!scrolled.current && focusedIssue !== null && board.checkedAt !== null) {
      scrolled.current = true
      window.requestAnimationFrame(() => showIssue(focusedIssue))
    }
  }, [focusedIssue, board.checkedAt])
  useEffect(() => {
    const current = new Set(idsOf(cardKey))
    const left = idsOf(previousKey.current).filter((issueId) => !current.has(issueId))
    previousKey.current = cardKey
    const opened = handoffIdsOf(left, handled.current)
    opened.forEach((issueId) => handled.current.delete(issueId))
    if (opened.length > 0) {
      handOffTo(opened, updateExpanded)
    }
  }, [cardKey])

  if (board.status === BoardStatus.NOT_FOUND) {
    return <StatusMessage>글을 찾을 수 없습니다.</StatusMessage>
  }
  const changeInterval = (value: number) => {
    saveInterval(value)
    updateIntervalMs(value)
  }
  const statusText = statusTextOf(bar)
  const cardIds = new Set(cards.map((issue) => issue.id))
  return (
    <DecisionScreenContext.Provider value={{ slug, now, drafts, writes }}>
      <article className="architecture-page">
        <h1 className="architecture-title">{title}</h1>
        <div className="architecture-tab-row">
          <ArchitectureTabs slug={slug} tab={tab} />
          <ArchitectureRefreshBar checkedAt={bar.checkedAt} failed={bar.failed} signedOut={bar.status === BoardStatus.SIGNED_OUT}
            intervalMs={intervalMs} onChangeInterval={changeInterval} onRefresh={bar.refresh} />
        </div>
        {statusText !== null && <StatusMessage>{statusText}</StatusMessage>}
        {statusText === null && tab === ArchitectureTab.WORKLOG && (
          <WorklogTab slug={slug} worklogs={worklogBoard.worklogs} expanded={worklogExpanded} onToggle={toggleWorklog} />
        )}
        {statusText === null && tab === ArchitectureTab.ADR && (
          <>
            <ArchitectureAnswerSection issues={cards} count={answering.length} />
            <ArchitectureIssueSection issues={board.issues} expanded={expanded} answeringIds={cardIds}
              onToggle={(issueId) => updateExpanded((prev) => toggledOf(prev, issueId))} />
          </>
        )}
      </article>
    </DecisionScreenContext.Provider>
  )
}
