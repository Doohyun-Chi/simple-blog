import { Select } from 'design-system'
import { IconPlus } from '@tabler/icons-react'
import { useState } from 'react'
import type { DecisionIssue } from '../model/Decision.ts'
import { ListOrder, orderedIssuesOf, QUESTION_MAX, type ListOrder as Order } from '../model/decisionRules.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import type { DecisionWrites } from '../model/useDecisionWrites.ts'
import { ArchitectureFormOpener, ArchitectureFormSlot, type FormSpec } from './ArchitectureFormSlot.tsx'
import { ArchitectureIssueRow } from './ArchitectureIssueRow.tsx'

interface ArchitectureIssueSectionProps {
  issues: DecisionIssue[]
  expanded: ReadonlySet<number>
  answeringIds: ReadonlySet<number>
  onToggle: (issueId: number) => void
}

/** The form that raises a question, sent through the writes of the screen. */
function raiseFormOf(writes: DecisionWrites): FormSpec {
  return {
    label: '질문',
    emptyText: '질문을 써 주세요.',
    maxLength: QUESTION_MAX,
    decisionBound: false,
    submitLabel: () => '이슈 올리기',
    onSubmit: (text) => writes.raise(text.trim()),
  }
}

interface ListHeadProps {
  count: number
  order: Order
  onOrder: (order: Order) => void
}

/** The title with the count, the means to raise a question, and the order of the list. */
function ArchitectureListHead({ count, order, onOrder }: ListHeadProps) {
  return (
    <div className="architecture-section-head">
      <h2 id="architecture-list-title" className="architecture-section-title">
        전체 이슈 <span className="architecture-count">{count}</span>
      </h2>
      <div className="architecture-list-tools">
        <ArchitectureFormOpener draftKey="question" openLabel="이슈 올리기" issue={null} variant="link" icon={IconPlus} />
        <Select size="sm" aria-label="정렬" value={order} onChange={(event) => onOrder(event.target.value as Order)}>
          <option value={ListOrder.NEWEST}>최신순</option>
          <option value={ListOrder.OLDEST}>오래된순</option>
        </Select>
      </div>
    </div>
  )
}

interface ListProps {
  shown: DecisionIssue[]
  expanded: ReadonlySet<number>
  answeringIds: ReadonlySet<number>
  onToggle: (issueId: number) => void
}

/** The rows of the list, or the text that there are no issues yet. */
function ArchitectureIssueList({ shown, expanded, answeringIds, onToggle }: ListProps) {
  if (shown.length === 0) {
    return (
      <p className="architecture-empty">
        아직 이슈가 없습니다. 에이전트가 질문이나 결정을 등록하면 여기에 나타납니다.
      </p>
    )
  }
  return (
    <ul className="architecture-rows">
      {shown.map((issue) => (
        <ArchitectureIssueRow key={issue.id} issue={issue} expanded={expanded.has(issue.id)}
          answering={answeringIds.has(issue.id)} onToggle={onToggle} />
      ))}
    </ul>
  )
}

/** The full list of issues with the order and the means to raise a new one. */
export function ArchitectureIssueSection({ issues, expanded, answeringIds, onToggle }: ArchitectureIssueSectionProps) {
  const { writes } = useDecisionScreen()
  const [order, updateOrder] = useState<Order>(ListOrder.NEWEST)
  const shown = orderedIssuesOf(issues, order)
  const raise = raiseFormOf(writes)
  return (
    <section className="architecture-section" aria-labelledby="architecture-list-title">
      <ArchitectureListHead count={issues.length} order={order} onOrder={updateOrder} />
      <div className="architecture-raise">
        <ArchitectureFormSlot draftKey="question" issue={null} form={raise} />
      </div>
      <ArchitectureIssueList shown={shown} expanded={expanded} answeringIds={answeringIds} onToggle={onToggle} />
    </section>
  )
}
