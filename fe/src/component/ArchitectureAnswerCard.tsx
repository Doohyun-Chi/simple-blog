import type { DecisionIssue } from '../model/Decision.ts'
import {
  authorNameOf, rowStatusOf, waitingLabelOf, waitingSinceOf,
} from '../model/decisionRules.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import { ArchitectureAuthor } from './ArchitectureAuthor.tsx'
import { ArchitectureStatus } from './ArchitectureStatus.tsx'
import { ArchitectureThread } from './ArchitectureThread.tsx'

interface ArchitectureAnswerCardProps {
  issue: DecisionIssue
}

/** An issue a person has to answer: its question, how long it has waited, and its whole thread. */
export function ArchitectureAnswerCard({ issue }: ArchitectureAnswerCardProps) {
  const { now } = useDecisionScreen()
  const status = rowStatusOf(issue)
  return (
    <article className="architecture-answer" id={`issue-${issue.id}`} tabIndex={-1}>
      <header className="architecture-answer-head">
        <span className="architecture-issue-number">#{issue.number}</span>
        <h3 className="architecture-question">{issue.question}</h3>
        {status !== null && <ArchitectureStatus {...status} />}
        <span className="architecture-waiting">{waitingLabelOf(waitingSinceOf(issue), now)}</span>
      </header>
      <p className="architecture-raised">
        <ArchitectureAuthor kind={issue.authorKind} name={authorNameOf(issue.authorKind, issue.author, issue.agentName)} />
      </p>
      <ArchitectureThread issue={issue} inAnswers />
    </article>
  )
}
