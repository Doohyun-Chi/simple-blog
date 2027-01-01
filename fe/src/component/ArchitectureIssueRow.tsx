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
  card?.focus()
}

/** One issue of the full list: the number, question, status and time; a click opens its thread in place. */
export function ArchitectureIssueRow({ issue, expanded, answering, onToggle }: ArchitectureIssueRowProps) {
  const status = rowStatusOf(issue)
  const open = expanded && !answering
  const summary = rowSummaryOf(issue, open)
  return (
    <li className="architecture-row">
      <div className="architecture-row-head">
        <button type="button" id={`row-${issue.id}`} className="architecture-row-toggle" aria-expanded={open}
          aria-controls={`thread-${issue.id}`} disabled={answering} onClick={() => onToggle(issue.id)}>
          {open ? <IconChevronDown size="1em" aria-hidden="true" /> : <IconChevronRight size="1em" aria-hidden="true" />}
          <span className="architecture-issue-number">#{issue.number}</span>
          <span className="architecture-row-question">{issue.question}</span>
        </button>
        <span className="architecture-row-meta">
          {status !== null && <ArchitectureStatus {...status} />}
          <time dateTime={issue.createdDate}>{kstDateTimeOf(issue.createdDate)}</time>
        </span>
      </div>
      <div className="architecture-row-summary">
        {answering ? (
          <Button variant="link" size="sm" icon={IconArrowUp} onClick={() => showAnswerCard(issue.id)}>위에서 답하기</Button>
        ) : (
          summary !== null && <span>{summary}</span>
        )}
      </div>
      {open && (
        <div id={`thread-${issue.id}`} className="architecture-row-thread">
          <ArchitectureThread issue={issue} inAnswers={false} />
        </div>
      )}
    </li>
  )
}
