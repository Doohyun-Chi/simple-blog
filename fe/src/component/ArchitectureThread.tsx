import type { DecisionIssue } from '../model/Decision.ts'
import { CONTENT_MAX, decideFormShownOf, liveDecisionOf } from '../model/decisionRules.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import type { DecisionWrites } from '../model/useDecisionWrites.ts'
import { ArchitectureDecisionItem } from './ArchitectureDecisionItem.tsx'
import { ArchitectureFormOpener, ArchitectureFormSlot, type FormSpec } from './ArchitectureFormSlot.tsx'
import { ArchitectureSynced } from './ArchitectureSynced.tsx'
import './ArchitectureThread.css'

interface ArchitectureThreadProps {
  issue: DecisionIssue
}

/** The thread of an issue: its decisions and opinions in the order they were made, then the means to decide and to comment. */
export function ArchitectureThread({ issue }: ArchitectureThreadProps) {
  const { drafts, writes } = useDecisionScreen()
  const live = liveDecisionOf(issue)
  const notice = writes.noticeOf(issue.id)
  const deciding = drafts.draftOf(`decide:${issue.id}`) !== null
  return (
    <div className="architecture-thread">
      {notice !== null && <p className="architecture-notice" role="alert">{notice}</p>}
      <ol className="architecture-decisions">
        {issue.decisions.map((decision) => (
          <li key={decision.id}>
            <ArchitectureDecisionItem issue={issue} decision={decision} live={decision.id === live?.id} />
          </li>
        ))}
      </ol>
      {issue.synced !== null && <ArchitectureSynced issue={issue} synced={issue.synced} />}
      <div className="architecture-thread-actions">
        {decideFormShownOf(live !== null, deciding) && (
          <ArchitectureFormOpener draftKey={`decide:${issue.id}`} openLabel="결정하기" issue={issue} />
        )}
        <ArchitectureFormSlot draftKey={`decide:${issue.id}`} issue={issue} form={decideFormOf(issue, writes)} />
        <ArchitectureFormOpener draftKey={`opinion:${issue.id}`} openLabel="의견 남기기" issue={issue} />
        <ArchitectureFormSlot draftKey={`opinion:${issue.id}`} issue={issue} form={opinionFormOf(issue, writes)} />
      </div>
    </div>
  )
}

function decideFormOf(issue: DecisionIssue, writes: DecisionWrites): FormSpec {
  return {
    label: '결정 내용',
    emptyText: '결정 내용을 써 주세요.',
    maxLength: CONTENT_MAX,
    decisionBound: true,
    submitLabel: () => '결정하기',
    onSubmit: (text) => writes.decide(issue, text.trim()),
  }
}

function opinionFormOf(issue: DecisionIssue, writes: DecisionWrites): FormSpec {
  return {
    label: '의견',
    note: '의견은 상태를 바꾸지 않습니다.',
    emptyText: '의견을 써 주세요.',
    maxLength: CONTENT_MAX,
    decisionBound: false,
    submitLabel: () => '의견 남기기',
    onSubmit: (text) => writes.opine(issue, text.trim()),
  }
}
