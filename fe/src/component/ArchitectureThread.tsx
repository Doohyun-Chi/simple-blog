import type { DecisionIssue } from '../model/Decision.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import { ArchitectureDecisionItem } from './ArchitectureDecisionItem.tsx'
import { ArchitectureSynced } from './ArchitectureSynced.tsx'
import { ArchitectureThreadActions } from './ArchitectureThreadActions.tsx'
import './ArchitectureThread.css'

interface ArchitectureThreadProps {
  issue: DecisionIssue
  /** Whether the thread is shown in the answer section. */
  inAnswers: boolean
}

/** The thread of an issue: its decisions and opinions in the order they were made, then the actions at its end. */
export function ArchitectureThread({ issue, inAnswers }: ArchitectureThreadProps) {
  const { writes } = useDecisionScreen()
  const notice = writes.noticeOf(issue.id)
  return (
    <div className="architecture-thread">
      {notice !== null && <p className="architecture-notice" role="alert">{notice}</p>}
      <ol className="architecture-decisions">
        {issue.decisions.map((decision) => (
          <li key={decision.id}>
            <ArchitectureDecisionItem issue={issue} decision={decision} />
          </li>
        ))}
      </ol>
      {issue.synced !== null && <ArchitectureSynced issue={issue} synced={issue.synced} />}
      <ArchitectureThreadActions issue={issue} inAnswers={inAnswers} />
    </div>
  )
}
