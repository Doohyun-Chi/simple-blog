import { Button } from 'design-system'
import { IconArrowUp } from '@tabler/icons-react'
import { IconChevronDown, IconChevronRight } from '@tabler/icons-react'
import type { DecisionIssue } from '../model/Decision.ts'
import { kstDateTimeOf, rowStatusOf, rowSummaryOf } from '../model/decisionRules.ts'
import { ArchitectureStatus } from './ArchitectureStatus.tsx'
import { ArchitectureThread } from './ArchitectureThread.tsx'

interface ArchitectureIssueRowProps {
  issue: DecisionIssue
  expanded: boolean
  /** Whether the issue is in the answer section above; its thread is shown there, so this row only points to it. */
  answering: boolean
  onToggle: (issueId: number) => void
}

/** Moves to the card of the issue above, and focuses it. */
function showAnswerCard(issueId: number): void {
  const card = document.getElementById(`issue-${issueId}`)
  card?.scrollIntoView({ block: 'center' })
  card?.focus({ preventScroll: true })
}

interface RowHeadProps {
  issue: DecisionIssue
  open: boolean
  answering: boolean
  onToggle: (issueId: number) => void
}

/** The toggle of a row: the number, question, status and time; it is disabled while the issue is in the answer section. */
function RowHead({ issue, open, answering, onToggle }: RowHeadProps) {
  const status = rowStatusOf(issue)
  return (
    <button type="button" id={`row-${issue.id}`} className="architecture-row-head" aria-expanded={open}
      aria-controls={`thread-${issue.id}`} disabled={answering} onClick={() => onToggle(issue.id)}>
      {open ? <IconChevronDown size="1em" aria-hidden="true" /> : <IconChevronRight size="1em" aria-hidden="true" />}
      <span className="architecture-issue-number">#{issue.number}</span>
      <span className="architecture-row-question">{issue.question}</span>
      <span className="architecture-row-meta">
        {status !== null && <ArchitectureStatus {...status} />}
        <time dateTime={issue.createdDate}>{kstDateTimeOf(issue.createdDate)}</time>
      </span>
    </button>
  )
}

interface RowSummaryProps {
  issue: DecisionIssue
  open: boolean
  answering: boolean
}

/** The line under the question: the latest decision while the row is closed, or the link up to the answer card. */
function RowSummary({ issue, open, answering }: RowSummaryProps) {
  const summary = rowSummaryOf(issue, open)
  return (
    <div className="architecture-row-summary">
      {answering ? (
        <Button variant="link" size="sm" icon={IconArrowUp} onClick={() => showAnswerCard(issue.id)}>위에서 답하기</Button>
      ) : (
        summary !== null && <span className="architecture-row-latest">{summary}</span>
      )}
    </div>
  )
}

/** One issue of the full list: the number, question, status and time; a click opens its thread in place. */
export function ArchitectureIssueRow({ issue, expanded, answering, onToggle }: ArchitectureIssueRowProps) {
  const open = expanded && !answering
  return (
    <li className="architecture-row">
      <RowHead issue={issue} open={open} answering={answering} onToggle={onToggle} />
      <RowSummary issue={issue} open={open} answering={answering} />
      {open && (
        <div id={`thread-${issue.id}`} className="architecture-row-thread">
          <ArchitectureThread issue={issue} inAnswers={false} />
        </div>
      )}
    </li>
  )
}
