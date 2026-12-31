import type { AuditLog } from '../model/CircleAudit.ts'
import { AUDIT_ACTION_LABELS, AUDIT_CHANNEL_LABELS } from './circleAuditLabels.ts'
import './CircleAuditRow.css'

interface CircleAuditRowProps {
  log: AuditLog
  /** The target as a name, empty when it is not known. */
  target: string
  /** Who acted, as the 누가 column shows it. */
  actor: string
}

/** One row of the audit log: when, who, how, what, and the target. The time is KST, as the server gives it. */
export function CircleAuditRow({ log, target, actor }: CircleAuditRowProps) {
  return (
    <li className="circle-audit-row">
      <time dateTime={log.createdDate}>{log.createdDate.replace('T', ' ')}</time>
      <span>{actor}</span>
      <span>{AUDIT_CHANNEL_LABELS[log.channel]}</span>
      <span>{AUDIT_ACTION_LABELS[log.action]}</span>
      <span>{target}</span>
    </li>
  )
}

/** The column headings of the audit table, in the order the rows show them. */
export function CircleAuditHead() {
  return (
    <li className="circle-audit-row circle-audit-head" aria-hidden="true">
      <span>시각 (KST)</span>
      <span>누가</span>
      <span>어떻게</span>
      <span>무엇</span>
      <span>대상</span>
    </li>
  )
}
