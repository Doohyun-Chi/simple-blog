import { requestJson } from './apiClient.ts'
import { circlePath } from './circleApi.ts'
import type { AuditLogFilter, AuditLogList } from './CircleAudit.ts'
import { auditQueryOf } from './circleAuditQuery.ts'

/** Calls `GET /public/api/v1/circles/{slug}/audit-logs` (listOfCircleAuditLogs) for one page of the log. */
export function listOfCircleAuditLogs(slug: string, filter: AuditLogFilter, limit: number, offset: number,
  signal?: AbortSignal): Promise<AuditLogList> {
  return requestJson<AuditLogList>(`${circlePath(slug)}/audit-logs?${auditQueryOf(filter, limit, offset)}`, {
    signal,
    credentials: 'include',
  })
}
