import { alert, Button } from 'design-system'
import { IconArrowBackUp, IconCheck, IconMessage, IconPlus } from '@tabler/icons-react'
import type { DecisionIssue, DecisionRecord } from '../model/Decision.ts'
import { DecisionStatus } from '../model/Decision.ts'
import { CONTENT_MAX, handledElsewhereTextOf, liveDecisionOf } from '../model/decisionRules.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import { useApproveAction } from '../model/useApproveAction.ts'
import type { DecisionWrites } from '../model/useDecisionWrites.ts'
import { ArchitectureFormOpener, ArchitectureFormSlot, type FormSpec } from './ArchitectureFormSlot.tsx'

interface ArchitectureThreadActionsProps {
  issue: DecisionIssue
  /** Whether the thread is in the answer section: then 결정하기 is the one primary action. */
  inAnswers: boolean
}

interface ThreadActionLineProps {
  issue: DecisionIssue
  inAnswers: boolean
  approve: (decision: DecisionRecord) => Promise<void>
}

interface ApproveButtonProps {
  decision: DecisionRecord
  approve: (decision: DecisionRecord) => Promise<void>
}

/** The approval of a pending decision; it stays disabled while its approval is in flight. */
function ApproveButton({ decision, approve }: ApproveButtonProps) {
  const { writes } = useDecisionScreen()
  return (
    <Button variant="primary" size="sm" icon={IconCheck} disabled={writes.busy(`approve:${decision.id}`)}
      onClick={() => void approve(decision)}>
      승인
    </Button>
  )
}

/** The actions of a thread on one line: approve while a decision is pending, else decide; revoke; and leave an opinion. */
function ThreadActionLine({ issue, inAnswers, approve }: ThreadActionLineProps) {
  const live = liveDecisionOf(issue)
  return (
    <div className="architecture-thread-actions">
      {live !== null && live.status === DecisionStatus.PENDING && <ApproveButton decision={live} approve={approve} />}
      {live === null && (
        <ArchitectureFormOpener draftKey={`decide:${issue.id}`} openLabel="결정하기" issue={issue}
          variant={inAnswers ? 'primary' : 'link'} icon={IconPlus} />
      )}
      {live !== null && (
        <ArchitectureFormOpener draftKey={`revoke:${live.id}`} openLabel="결정 되돌리기" issue={issue}
          variant="link" icon={IconArrowBackUp} />
      )}
      <ArchitectureFormOpener draftKey={`opinion:${issue.id}`} openLabel="의견 남기기" issue={issue}
        variant="link" icon={IconMessage} />
    </div>
  )
}

/** The forms a thread opens below its actions: the revoke forms, the decide form and the opinion form. */
function ThreadForms({ issue }: { issue: DecisionIssue }) {
  const { drafts, writes } = useDecisionScreen()
  const revoking = issue.decisions.filter((decision) => drafts.draftOf(`revoke:${decision.id}`) !== null)
  return (
    <>
      {revoking.map((decision) => (
        <ArchitectureFormSlot key={decision.id} draftKey={`revoke:${decision.id}`} issue={issue}
          form={revokeFormOf(issue, decision, writes)} />
      ))}
      <ArchitectureFormSlot draftKey={`decide:${issue.id}`} issue={issue} form={decideFormOf(issue, writes)} />
      <ArchitectureFormSlot draftKey={`opinion:${issue.id}`} issue={issue} form={opinionFormOf(issue, writes)} />
    </>
  )
}

/**
 * The actions of a thread on one line, then the forms they open below it. A form renders while its draft is open, even when
 * its decision is no longer the one in force, so a change made elsewhere does not take the text away.
 */
export function ArchitectureThreadActions({ issue, inAnswers }: ArchitectureThreadActionsProps) {
  const { writes } = useDecisionScreen()
  // A refused approval is announced here: the folded line does not show it, and the text says what the other channel did.
  const approve = useApproveAction(writes, issue, (refused) => void alert(handledElsewhereTextOf(refused)))
  return (
    <>
      <ThreadActionLine issue={issue} inAnswers={inAnswers} approve={approve} />
      <ThreadForms issue={issue} />
    </>
  )
}

/** The revoke form: the text of a new decision is optional, and the note says what an empty one does. */
function revokeFormOf(issue: DecisionIssue, decision: DecisionRecord, writes: DecisionWrites): FormSpec {
  const applied = decision.status === DecisionStatus.APPLIED
  const note = applied
    ? '이미 반영된 결정이면 실행한 내용도 되돌리거나 다시 작업해야 합니다. '
      + '비워 두면 에이전트가 다른 안을 제안합니다.'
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
