import { useState } from 'react'
import { CircleGeneralPanel } from '../component/CircleGeneralPanel.tsx'
import { CircleAuditPanel } from '../component/CircleAuditPanel.tsx'
import { CircleMemberPanel } from '../component/CircleMemberPanel.tsx'
import { CirclePostPanel } from '../component/CirclePostPanel.tsx'
import { CircleMainPanel } from '../component/CircleMainPanel.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { type Circle, CircleTab } from '../model/Circle.ts'
import type { HomeTab } from '../model/HomeTab.ts'
import { showCircle } from '../model/circleApi.ts'
import { isCaptain } from '../model/circleRules.ts'
import { circleTabPathOf } from '../model/route.ts'
import { clearSelectedCircleOnNotFound } from '../model/selectedCircle.ts'
import { rememberCircleName } from '../model/selectedCircleName.ts'
import { useRemote } from '../model/useRemote.ts'
import './CirclePage.css'

interface CirclePageProps {
  slug: string
  tab: CircleTab
  /** The list the main page shows first, as the URL says: the highlights, or the recent posts. */
  mainTab: HomeTab
}

interface CircleTabItem {
  tab: CircleTab
  label: string
}

/** The tabs every member sees, in the order they show. */
const CIRCLE_TABS: CircleTabItem[] = [
  { tab: CircleTab.GENERAL, label: '일반' },
  { tab: CircleTab.MEMBERS, label: '멤버십' },
  { tab: CircleTab.POSTS, label: '글' },
]

/** The tab only a Captain sees: the audit log of the circle. */
const AUDIT_TAB: CircleTabItem = { tab: CircleTab.AUDIT, label: '감사 로그' }

/** The tabs a viewer sees: the audit log is drawn for a Captain only. */
function tabsOf(circle: Circle): CircleTabItem[] {
  return isCaptain(circle) ? [...CIRCLE_TABS, AUDIT_TAB] : CIRCLE_TABS
}

/** The tab links of one circle. The current one is marked. */
function CircleTabs({ slug, tab, tabs }: { slug: string; tab: CircleTab; tabs: CircleTabItem[] }) {
  return (
    <nav className="circle-tabs" aria-label="써클 탭">
      {tabs.map((item) => (
        <a key={item.tab} href={circleTabPathOf(slug, item.tab)} aria-current={tab === item.tab ? 'page' : undefined}>{item.label}</a>
      ))}
    </nav>
  )
}

/** The body of the current tab: the general information, the membership, or the posts listed in the circle. */
function CircleTabBody({ slug, tab, circle, mainTab, onSaved }: {
  slug: string
  tab: CircleTab
  circle: Circle
  mainTab: HomeTab
  onSaved: (saved: Circle) => void
}) {
  switch (tab) {
    case CircleTab.MEMBERS:
      return <CircleMemberPanel circle={circle} />
    case CircleTab.POSTS:
      return <CirclePostPanel slug={slug} circle={circle} />
    case CircleTab.AUDIT:
      return <CircleAuditPanel slug={slug} />
    case CircleTab.GENERAL:
      return <CircleGeneralPanel circle={circle} onSaved={onSaved} />
    case CircleTab.MAIN:
      return <CircleMainPanel slug={slug} circle={circle} mainTab={mainTab} />
  }
}

/** The screen of one circle: its main page, or one tab of its settings, and the 탈퇴 control of the requester. */
export function CirclePage({ slug, tab, mainTab }: CirclePageProps) {
  const loaded = useRemote(`circle:${slug}`, (signal) => showCircle(slug, signal).catch((error: unknown) => {
    clearSelectedCircleOnNotFound(error)
    throw error
  }))
  const [saved, setSaved] = useState<Circle | null>(null)
  // A name changed in the general settings is what the header shows from now on (#150).
  const renamed = (next: Circle) => {
    rememberCircleName(next.slug, next.name)
    setSaved(next)
  }
  if (loaded.state === 'loading') {
    return <StatusMessage>불러오는 중…</StatusMessage>
  }
  if (loaded.state === 'failed') {
    return <StatusMessage>써클을 찾을 수 없거나 불러오지 못했습니다.</StatusMessage>
  }
  const circle = saved ?? loaded.value
  // A member who is not a Captain and opens the audit log's address sees the general tab instead.
  const shown = tab === CircleTab.AUDIT && !isCaptain(circle) ? CircleTab.GENERAL : tab
  return (
    <section className="circle-page" aria-label="써클">
      {shown !== CircleTab.MAIN && <CircleTabs slug={slug} tab={shown} tabs={tabsOf(circle)} />}
      <CircleTabBody slug={slug} tab={shown} circle={circle} mainTab={mainTab} onSaved={renamed} />
    </section>
  )
}
