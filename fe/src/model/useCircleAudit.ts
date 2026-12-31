import { useEffect, useRef, useState } from 'react'
import { listOfCircleAuditLogs } from './circleAuditApi.ts'
import { AUDIT_PAGE, AUDIT_RECENT_DAYS, type AuditLog, type AuditLogFilter } from './CircleAudit.ts'
import { isRangeValid, recentRangeOf } from './circleAuditDates.ts'
import { listOfCircleMembers } from './circleApi.ts'
import { listOfCirclePosts } from './circlePostApi.ts'
import type { AuditNames } from './circleAuditTarget.ts'

/** Where the first page of the current filter stands. */
export type AuditPhase = 'loading' | 'failed' | 'ready'

/** Where the next page stands, once the first one is shown. */
export type AuditMorePhase = 'idle' | 'loading' | 'failed'

interface Feed {
  key: string
  logs: AuditLog[]
  full: boolean
  phase: AuditPhase
  more: AuditMorePhase
}

/** The number of the newest posts whose titles the target column can show. */
const NAME_POSTS = 100

const NO_NAMES: AuditNames = { members: new Map(), posts: new Map() }

/** The filter the list opens with: the last 30 KST days, every action. */
function openingFilter(): AuditLogFilter {
  const range = recentRangeOf(new Date(), AUDIT_RECENT_DAYS)
  return { from: range.from, to: range.to, action: null }
}

function keyOf(slug: string, filter: AuditLogFilter): string {
  return JSON.stringify([slug, filter])
}

/**
 * The audit log of a circle, a page at a time: the first page of the filter on opening and on every change of the filter, the
 * next one on `loadMore`. A range whose start is later than its end is not asked; `rangeValid` tells the screen.
 */
export function useCircleAudit(slug: string) {
  const [filter, setFilterState] = useState<AuditLogFilter>(openingFilter)
  const [feed, updateFeed] = useState<Feed | null>(null)
  const [names, setNames] = useState<{ key: string; value: AuditNames }>({ key: '', value: NO_NAMES })
  const loading = useRef(false)
  const key = keyOf(slug, filter)
  const rangeValid = isRangeValid(filter.from, filter.to)
  useEffect(() => {
    if (!rangeValid) {
      return
    }
    const controller = new AbortController()
    listOfCircleAuditLogs(slug, filter, AUDIT_PAGE, 0, controller.signal)
      .then((page) => updateFeed({ key, logs: page.logs, full: page.logs.length === AUDIT_PAGE, phase: 'ready', more: 'idle' }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          console.error(error)
          updateFeed({ key, logs: [], full: false, phase: 'failed', more: 'idle' })
        }
      })
    return () => controller.abort()
  }, [slug, filter, key, rangeValid])
  useEffect(() => {
    const controller = new AbortController()
    Promise.all([listOfCircleMembers(slug, controller.signal), listOfCirclePosts(slug, 0, NAME_POSTS, controller.signal)])
      .then(([members, posts]) => setNames({
        key: slug,
        value: {
          members: new Map(members.members.flatMap((member) => (member.nick ? [[member.userId, member.nick] as const] : []))),
          posts: new Map(posts.posts.map((post) => [post.id, post.title] as const)),
        },
      }))
      .catch((error: unknown) => {
        if (!controller.signal.aborted) {
          console.error(error)
        }
      })
    return () => controller.abort()
  }, [slug])
  const current: Feed = feed?.key === key ? feed : { key, logs: [], full: false, phase: 'loading', more: 'idle' }
  async function loadMore() {
    if (current.phase !== 'ready' || !current.full || loading.current) {
      return
    }
    loading.current = true
    updateFeed((now) => (now?.key === key ? { ...now, more: 'loading' } : now))
    try {
      const page = await listOfCircleAuditLogs(slug, filter, AUDIT_PAGE, current.logs.length)
      updateFeed((now) => (now?.key === key
        ? { ...now, logs: [...now.logs, ...page.logs], full: page.logs.length === AUDIT_PAGE, more: 'idle' }
        : now))
    } catch (error: unknown) {
      console.error(error)
      updateFeed((now) => (now?.key === key ? { ...now, more: 'failed' } : now))
    } finally {
      loading.current = false
    }
  }
  /** Changes the filter, which starts the list again from its first page. */
  function setFilter(change: Partial<AuditLogFilter>) {
    setFilterState((now) => ({ ...now, ...change }))
  }
  return {
    logs: current.logs,
    phase: current.phase,
    more: current.more,
    full: current.full,
    filter,
    rangeValid,
    names: names.key === slug ? names.value : NO_NAMES,
    setFilter,
    loadMore,
  }
}
