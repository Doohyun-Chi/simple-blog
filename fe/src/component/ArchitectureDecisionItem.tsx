import { IconTerminal2 } from '@tabler/icons-react'
import type { DecisionIssue, DecisionRecord } from '../model/Decision.ts'
import { DECISION_STATUS_LABEL, DecisionStatus } from '../model/Decision.ts'
import {
  authorNameOf, consoleCreatorOf, historyLineOf, historyOf, kstDateTimeOf,
} from '../model/decisionRules.ts'
import { ArchitectureAuthor } from './ArchitectureAuthor.tsx'
import { ArchitectureBasis } from './ArchitectureSectionLink.tsx'
import { ArchitectureDecisionActions } from './ArchitectureDecisionActions.tsx'
import { ArchitectureStatus } from './ArchitectureStatus.tsx'

interface ArchitectureDecisionItemProps {
  issue: DecisionIssue
  decision: DecisionRecord
  /** Whether this is the decision in force, which the person can approve or revoke. */
  live: boolean
}

/** One decision or opinion of a thread: its status, author, text, basis and history; a console answer sits in a dashed box. */
export function ArchitectureDecisionItem({ issue, decision, live }: ArchitectureDecisionItemProps) {
  const creator = consoleCreatorOf(issue, decision.id)
  const revoked = decision.status === DecisionStatus.REVOKED
  const status = DECISION_STATUS_LABEL[decision.status]
  const agent = decision.agentName ?? '에이전트'
  return (
    <div className="architecture-decision">
      <div className={creator === null ? undefined : 'architecture-console'}>
        {creator !== null && (
          <p className="architecture-console-label">
            <IconTerminal2 size="1em" aria-hidden="true" />
            콘솔 답변 · {agent}가 대신 기록
          </p>
        )}
        <header className="architecture-decision-head">
          <ArchitectureStatus {...status} />
          <ArchitectureAuthor kind={decision.authorKind} name={authorNameOf(decision.authorKind, decision.author, decision.agentName)} />
          <time dateTime={decision.createdDate}>{kstDateTimeOf(decision.createdDate)}</time>
        </header>
        <p className={revoked ? 'architecture-content architecture-struck' : 'architecture-content'}>{decision.content}</p>
        {decision.rationale !== null && <p className="architecture-rationale">{decision.rationale}</p>}
        {decision.contextAnchor !== null && <ArchitectureBasis anchor={decision.contextAnchor} version={decision.contextVersion} />}
        {historyOf(issue, decision.id).map((event) => (
          <p key={event.id} className="architecture-history">{historyLineOf(event)}</p>
        ))}
      </div>
      {live && <ArchitectureDecisionActions issue={issue} decision={decision} />}
    </div>
  )
}
