import { Select, TextInput } from 'design-system'
import type { AuditAction, AuditLogFilter } from '../model/CircleAudit.ts'
import { AUDIT_ACTION_LABELS, AUDIT_ACTIONS } from './circleAuditLabels.ts'
import './CircleAuditFilter.css'

interface CircleAuditFilterProps {
  filter: AuditLogFilter
  onChange: (change: Partial<AuditLogFilter>) => void
}

/** The period (KST start and end) and the action the log is filtered by. An empty date is an open end. */
export function CircleAuditFilter({ filter, onChange }: CircleAuditFilterProps) {
  return (
    <form className="circle-audit-filter" aria-label="감사 로그 필터" onSubmit={(event) => event.preventDefault()}>
      <label>
        <span>기간 시작 (KST)</span>
        <TextInput type="date" value={filter.from ?? ''} onChange={(event) => onChange({ from: event.target.value || null })} />
      </label>
      <label>
        <span>기간 끝 (KST)</span>
        <TextInput type="date" value={filter.to ?? ''} onChange={(event) => onChange({ to: event.target.value || null })} />
      </label>
      <label>
        <span>동작</span>
        <Select value={filter.action ?? ''} onChange={(event) => onChange({ action: (event.target.value || null) as AuditAction | null })}>
          <option value="">전체</option>
          {AUDIT_ACTIONS.map((action) => <option key={action} value={action}>{AUDIT_ACTION_LABELS[action]}</option>)}
        </Select>
      </label>
    </form>
  )
}
