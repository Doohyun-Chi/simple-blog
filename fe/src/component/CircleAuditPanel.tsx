import { Button, Text } from 'design-system'
import { auditTargetOf } from '../model/circleAuditTarget.ts'
import { actorTextOf } from './circleAuditLabels.ts'
import { useCircleAudit } from '../model/useCircleAudit.ts'
import { CircleAuditFilter } from './CircleAuditFilter.tsx'
import { CircleAuditHead, CircleAuditRow } from './CircleAuditRow.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './CircleAuditPanel.css'

interface CircleAuditPanelProps {
  slug: string
}

type CircleAudit = ReturnType<typeof useCircleAudit>

/** The message that stands in for the rows, or null when the rows show: the range, the loading, the failure, the empty log. */
function auditMessageOf(audit: CircleAudit): string | null {
  if (!audit.rangeValid) {
    return '기간의 시작 날짜가 끝 날짜보다 늦습니다.'
  }
  if (audit.phase === 'loading') {
    return '불러오는 중…'
  }
  if (audit.phase === 'failed') {
    return '활동 로그를 불러오지 못했습니다.'
  }
  return audit.logs.length === 0 ? '기록이 없습니다.' : null
}

/** The rows shown so far, with the next page's button while the server has more. */
function CircleAuditList({ audit }: { audit: CircleAudit }) {
  return (
    <>
      <ul className="circle-audit-list">
        <CircleAuditHead />
        {audit.logs.map((log) => (
          <CircleAuditRow key={log.id} log={log} target={auditTargetOf(log, audit.names)} actor={actorTextOf(log, audit.names)} />
        ))}
      </ul>
      {audit.full && (
        <Button variant="secondary" disabled={audit.more === 'loading'} onClick={() => void audit.loadMore()}>
          {audit.more === 'loading' ? '불러오는 중…' : '50건 더 보기'}
        </Button>
      )}
    </>
  )
}

/** The audit log of the circle, for its Captain: the filter, the rows, and the next page. Rows are never edited here. */
export function CircleAuditPanel({ slug }: CircleAuditPanelProps) {
  const audit = useCircleAudit(slug)
  const message = auditMessageOf(audit)
  return (
    <section className="circle-audit-panel" aria-label="활동 로그">
      <Text variant="heading">활동 로그</Text>
      <CircleAuditFilter filter={audit.filter} onChange={audit.setFilter} />
      {message !== null && <StatusMessage>{message}</StatusMessage>}
      {message === null && <CircleAuditList audit={audit} />}
      {audit.more === 'failed' && <StatusMessage>다음 기록을 불러오지 못했습니다.</StatusMessage>}
    </section>
  )
}
