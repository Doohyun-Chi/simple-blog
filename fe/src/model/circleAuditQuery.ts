import type { AuditLogFilter } from './CircleAudit.ts'

/**
 * The query string of the audit log, the spec's parameters: from, to and action only when set, and limit and offset.
 */
export function auditQueryOf(filter: AuditLogFilter, limit: number, offset: number): URLSearchParams {
  const params = new URLSearchParams({ limit: String(limit), offset: String(offset) })
  if (filter.from !== null) {
    params.set('from', filter.from)
  }
  if (filter.to !== null) {
    params.set('to', filter.to)
  }
  if (filter.action !== null) {
    params.set('action', filter.action)
  }
  return params
}
