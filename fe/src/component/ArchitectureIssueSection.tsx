import { Select } from 'design-system'
import { IconPlus } from '@tabler/icons-react'
import { useState } from 'react'
import type { DecisionIssue } from '../model/Decision.ts'
import { ListOrder, orderedIssuesOf, QUESTION_MAX, type ListOrder as Order } from '../model/decisionRules.ts'
import { useDecisionScreen } from '../model/decisionScreen.ts'
import { ArchitectureFormOpener, ArchitectureFormSlot, type FormSpec } from './ArchitectureFormSlot.tsx'
import { ArchitectureIssueRow } from './ArchitectureIssueRow.tsx'

interface ArchitectureIssueSectionProps {
  issues: DecisionIssue[]
  expanded: ReadonlySet<number>
  answeringIds: ReadonlySet<number>
  onToggle: (issueId: number) => void
}

/** The full list of issues with the order and the means to raise a new one. */
export function ArchitectureIssueSection({ issues, expanded, answeringIds, onToggle }: ArchitectureIssueSectionProps) {
  const { writes } = useDecisionScreen()
  const [order, updateOrder] = useState<Order>(ListOrder.NEWEST)
  const shown = orderedIssuesOf(issues, order)
  const raise: FormSpec = {
    label: '질문',
    emptyText: '질문을 써 주세요.',
    maxLength: QUESTION_MAX,
    decisionBound: false,
    submitLabel: () => '이슈 올리기',
    onSubmit: (text) => writes.raise(text.trim()),
  }
  return (
    <section className="architecture-section" aria-labelledby="architecture-list-title">
      <div className="architecture-section-head">
        <h2 id="architecture-list-title" className="architecture-section-title">
          전체 이슈 <span className="architecture-count">{issues.length}</span>
        </h2>
        <div className="architecture-list-tools">
          <ArchitectureFormOpener draftKey="question" openLabel="이슈 올리기" issue={null} variant="link" icon={IconPlus} />
          <Select size="sm" aria-label="정렬" value={order} onChange={(event) => updateOrder(event.target.value as Order)}>
            <option value={ListOrder.NEWEST}>최신순</option>
            <option value={ListOrder.OLDEST}>오래된순</option>
          </Select>
        </div>
      </div>
      <div className="architecture-raise">
        <ArchitectureFormSlot draftKey="question" issue={null} form={raise} />
      </div>
      {shown.length === 0 ? (
        <p className="architecture-empty">
          아직 이슈가 없습니다. 에이전트가 질문이나 결정을 등록하면 여기에 나타납니다.
        </p>
      ) : (
        <ul className="architecture-rows">
          {shown.map((issue) => (
            <ArchitectureIssueRow key={issue.id} issue={issue} expanded={expanded.has(issue.id)}
              answering={answeringIds.has(issue.id)} onToggle={onToggle} />
          ))}
        </ul>
      )}
    </section>
  )
}
