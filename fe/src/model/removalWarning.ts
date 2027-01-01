import type { IntegrationActivity } from './Decision.ts'

/** One kind of open work that a removal leaves behind, with how many of it there are. */
export interface RemovalPart {
  label: string
  count: number
}

/** The items joined as Korean text: commas between all but the last two, and `와` before the last. */
export function joinPartsOf(items: readonly string[]): string {
  if (items.length <= 1) {
    return items[0] ?? ''
  }
  return `${items.slice(0, -1).join(', ')}와 ${items[items.length - 1]}`
}

/**
 * The question before a removal, or null when no open work waits. Parts with a zero count are left out, the rest keep their order,
 * and the sentence is the same for any number of parts: `{name}에 {items}가 있습니다.`
 */
export function removalWarningOf(name: string, parts: readonly RemovalPart[]): string | null {
  const items = parts.filter((part) => part.count > 0).map((part) => `${part.label} ${part.count}개`)
  if (items.length === 0) {
    return null
  }
  return `${name}에 ${joinPartsOf(items)}가 있습니다. 연결을 해제하면 에이전트가 더 기록할 수 없습니다. `
    + '이미 쌓인 기록은 지워지지 않습니다. 해제할까요?'
}

/** The open work of an integration's activity, in the order the warning lists it: waiting decisions, unapplied ones, open worklogs. */
export function removalPartsOf(activity: IntegrationActivity): RemovalPart[] {
  return [
    { label: '승인을 기다리는 결정', count: activity.pendingDecisions },
    { label: '아직 반영하지 않은 결정', count: activity.unappliedDecisions },
    { label: '진행 중인 작업', count: activity.openWorklogs },
  ]
}
