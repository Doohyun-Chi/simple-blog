import { alert } from 'design-system'
import { ArchitectureAnswerSection } from '../component/ArchitectureAnswerSection.tsx'
import { ArchitectureIssueSection } from '../component/ArchitectureIssueSection.tsx'
import { ArchitectureRefreshBar } from '../component/ArchitectureRefreshBar.tsx'
import { ArchitectureTabs } from '../component/ArchitectureTabs.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { WorklogTab } from '../component/WorklogTab.tsx'
import { type DecisionIssue, ArchitectureTab } from '../model/Decision.ts'
import { postBody } from '../model/postApi.ts'
import { BoardStatus } from '../model/boardStatus.ts'
import { DecisionScreenContext } from '../model/decisionScreen.ts'
import { type DecisionBoard } from '../model/useDecisionIssues.ts'
import { useAdrBoardState } from '../model/useAdrBoardState.ts'
import { useAnswerCards } from '../model/useAnswerCards.ts'
import { useAnswerHandoff } from '../model/useAnswerHandoff.ts'
import { useArchitectureTitle } from '../model/useArchitectureTitle.ts'
import { useLeaveGuard } from '../model/useLeaveGuard.ts'
import { useRefreshInterval } from '../model/useRefreshInterval.ts'
import { useRemote } from '../model/useRemote.ts'
import { useWorklogTab } from '../model/useWorklogTab.ts'
import type { WorklogBoard } from '../model/useWorklogList.ts'
import { useWorklogExpanded } from '../model/useWorklogExpanded.ts'
import './ArchitecturePage.css'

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

/** The alert after the reader's own issues left the answer section. */
const HANDOFF_TEXT = '처리한 이슈를 전체 이슈로 옮겼습니다.'

function showHandoffNotice(): Promise<void> {
  return alert(HANDOFF_TEXT, { autoCloseMs: 3000 })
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

interface ArchitectureScreenProps {
  slug: string
  title: string
  tab: ArchitectureTab
}

/**
 * The hooks of the screen, in their order: the refresh interval, the ADR board, the Worklog tab, the cards, the leave guard, the title
 * and the handoff.
 */
function ArchitectureScreen({ slug, title, tab }: ArchitectureScreenProps) {
  const { intervalMs, changeInterval } = useRefreshInterval()
  const adr = useAdrBoardState(slug, intervalMs, showHandoffNotice)
  const worklog = useWorklogTab(slug, intervalMs, tab)
  const { answering, cards } = useAnswerCards(adr.board.issues, adr.drafts.openIssueIds)
  useLeaveGuard(adr.drafts.isDirty)
  useArchitectureTitle(title, tab, answering.length)
  useAnswerHandoff({ cardIds: cards.map((issue) => issue.id), openIds: adr.drafts.openIssueIds, handled: adr.handled,
    updateExpanded: adr.expanded.updateExpanded, onHandedOff: adr.announceHandoff })
  return (
    <DecisionScreenContext.Provider value={{ slug, now: adr.now, drafts: adr.drafts, writes: adr.writes }}>
      <ArchitectureLayout slug={slug} title={title} tab={tab} intervalMs={intervalMs} onChangeInterval={changeInterval}
        board={adr.board} worklog={worklog} answering={answering} cards={cards} expanded={adr.expanded.expanded}
        onToggle={adr.expanded.toggle} />
    </DecisionScreenContext.Provider>
  )
}

interface ArchitectureLayoutProps {
  slug: string
  title: string
  tab: ArchitectureTab
  intervalMs: number
  onChangeInterval: (value: number) => void
  board: DecisionBoard
  worklog: { worklogBoard: WorklogBoard; worklogRows: ReturnType<typeof useWorklogExpanded> }
  answering: DecisionIssue[]
  cards: DecisionIssue[]
  expanded: ReadonlySet<number>
  onToggle: (issueId: number) => void
}

/** The page of one screen: a post that is not found shows only the not-found text; otherwise the title, the tabs and the body. */
function ArchitectureLayout({
  slug, title, tab, intervalMs, onChangeInterval, board, worklog, answering, cards, expanded, onToggle,
}: ArchitectureLayoutProps) {
  if (board.status === BoardStatus.NOT_FOUND) {
    return <StatusMessage>글을 찾을 수 없습니다.</StatusMessage>
  }
  const bar = tab === ArchitectureTab.WORKLOG ? worklog.worklogBoard : board
  return (
    <article className="architecture-page">
      <ArchitectureHeader slug={slug} title={title} tab={tab} bar={bar} intervalMs={intervalMs} onChangeInterval={onChangeInterval} />
      <ArchitectureBody slug={slug} tab={tab} statusText={statusTextOf(bar)} worklog={worklog} answering={answering.length}
        cards={cards} issues={board.issues} expanded={expanded} onToggle={onToggle} />
    </article>
  )
}

interface ArchitectureHeaderProps {
  slug: string
  title: string
  tab: ArchitectureTab
  bar: BoardView & { refresh: () => void }
  intervalMs: number
  onChangeInterval: (value: number) => void
}

/** The title, the tabs, and the refresh bar of the tab that is shown. */
function ArchitectureHeader({ slug, title, tab, bar, intervalMs, onChangeInterval }: ArchitectureHeaderProps) {
  return (
    <>
      <h1 className="architecture-title">{title}</h1>
      <div className="architecture-tab-row">
        <ArchitectureTabs slug={slug} tab={tab} />
        <ArchitectureRefreshBar checkedAt={bar.checkedAt} failed={bar.failed} signedOut={bar.status === BoardStatus.SIGNED_OUT}
          intervalMs={intervalMs} onChangeInterval={onChangeInterval} onRefresh={bar.refresh} />
      </div>
    </>
  )
}

interface ArchitectureBodyProps {
  slug: string
  tab: ArchitectureTab
  statusText: string | null
  worklog: { worklogBoard: WorklogBoard; worklogRows: ReturnType<typeof useWorklogExpanded> }
  answering: number
  cards: DecisionIssue[]
  issues: DecisionIssue[]
  expanded: ReadonlySet<number>
  onToggle: (issueId: number) => void
}

/** The status line in place of the content, or the content of the tab: the Worklog list, or the answers and the full list of issues. */
function ArchitectureBody({ slug, tab, statusText, worklog, answering, cards, issues, expanded, onToggle }: ArchitectureBodyProps) {
  if (statusText !== null) {
    return <StatusMessage>{statusText}</StatusMessage>
  }
  if (tab === ArchitectureTab.WORKLOG) {
    return (
      <WorklogTab slug={slug} worklogs={worklog.worklogBoard.worklogs} checkedAt={worklog.worklogBoard.checkedAt}
        expanded={worklog.worklogRows.expanded} onToggle={worklog.worklogRows.toggle} onListChanged={worklog.worklogBoard.refresh} />
    )
  }
  return (
    <>
      <ArchitectureAnswerSection issues={cards} count={answering} />
      <ArchitectureIssueSection issues={issues} expanded={expanded} answeringIds={new Set(cards.map((issue) => issue.id))}
        onToggle={onToggle} />
    </>
  )
}
