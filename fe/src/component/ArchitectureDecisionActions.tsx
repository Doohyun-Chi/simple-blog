import { Button } from 'design-system'
import type { DecisionIssue, DecisionRecord } from '../model/Decision.ts'
import { DecisionStatus } from '../model/Decision.ts'
import { CONTENT_MAX } from '../model/decisionRules.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import type { DecisionWrites } from '../model/useDecisionWrites.ts'
import { ArchitectureFormSlot, type FormSpec } from './ArchitectureFormSlot.tsx'

interface ArchitectureDecisionActionsProps {
  issue: DecisionIssue
  decision: DecisionRecord
}

/** The actions on the decision in force: approve it while it waits for a person, and revoke it, with an optional new one. */
export function ArchitectureDecisionActions({ issue, decision }: ArchitectureDecisionActionsProps) {
  const { writes } = useDecisionScreen()
  const waiting = decision.status === DecisionStatus.PENDING
  return (
    <div className="architecture-decision-actions">
      {waiting && (
        <Button variant="primary" size="sm" disabled={writes.busy(`approve:${decision.id}`)}
          onClick={() => void writes.approve(issue, decision)}>
          승인
        </Button>
      )}
      <ArchitectureFormSlot draftKey={`revoke:${decision.id}`} openLabel="되돌리기" issue={issue}
        form={revokeFormOf(issue, decision, writes)} />
    </div>
  )
}

/** The revoke form: the text of a new decision is optional, and the note says what an empty one does. */
function revokeFormOf(issue: DecisionIssue, decision: DecisionRecord, writes: DecisionWrites): FormSpec {
  const applied = decision.status === DecisionStatus.APPLIED
  const note = applied
    ? '이미 반영된 결정이면 실행한 내용도 되돌리거나 다시 작업해야 합니다. 비워 두면 에이전트가 다른 안을 제안합니다.'
    : '비워 두면 에이전트가 다른 안을 제안합니다.'
  return {
    label: '새 결정 (선택)',
    note,
    emptyText: null,
    maxLength: CONTENT_MAX,
    decisionBound: true,
    danger: true,
    submitLabel: (text) => (text.trim() === '' ? '되돌리기' : '되돌리고 새 결정 등록'),
    onSubmit: (text) => writes.revoke(issue, decision, text.trim() === '' ? null : text.trim()),
  }
}
