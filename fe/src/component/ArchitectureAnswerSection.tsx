import type { DecisionIssue } from '../model/Decision.ts'
import { ArchitectureAnswerCard } from './ArchitectureAnswerCard.tsx'

interface ArchitectureAnswerSectionProps {
  issues: DecisionIssue[]
}

/** The issues the person has to answer, at the top of the screen: approvals first, each in the order it has waited. */
export function ArchitectureAnswerSection({ issues }: ArchitectureAnswerSectionProps) {
  return (
    <section className="architecture-section" aria-labelledby="architecture-answer-title">
      <h2 id="architecture-answer-title" className="architecture-section-title">
        답할 것 <span className="architecture-count">{issues.length}</span>
      </h2>
      {issues.length === 0 ? (
        <p className="architecture-empty">지금 답할 것이 없습니다.</p>
      ) : (
        <ol className="architecture-answer-list">
          {issues.map((issue) => (
            <li key={issue.id}>
              <ArchitectureAnswerCard issue={issue} />
            </li>
          ))}
        </ol>
      )}
    </section>
  )
}
