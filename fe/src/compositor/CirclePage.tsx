import { useState } from 'react'
import { CircleGeneralForm } from '../component/CircleGeneralForm.tsx'
import { CircleLeaveButton } from '../component/CircleLeaveButton.tsx'
import { CircleMemberPanel } from '../component/CircleMemberPanel.tsx'
import { CirclePostPanel } from '../component/CirclePostPanel.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { type Circle, CircleTab } from '../model/Circle.ts'
import { showCircle } from '../model/circleApi.ts'
import { circleTabPathOf } from '../model/route.ts'
import { showsUnlinkControl } from '../model/circleRules.ts'
import { useRemote } from '../model/useRemote.ts'
import './CirclePage.css'

interface CirclePageProps {
  slug: string
  tab: CircleTab
}

/** The tabs of a circle, in the order they show. */
const CIRCLE_TABS: { tab: CircleTab; label: string }[] = [
  { tab: CircleTab.GENERAL, label: '일반' },
  { tab: CircleTab.MEMBERS, label: '멤버십' },
  { tab: CircleTab.POSTS, label: '글' },
]

/** The tab links of one circle. The current one is marked. */
function CircleTabs({ slug, tab }: { slug: string; tab: CircleTab }) {
  return (
    <nav className="circle-tabs" aria-label="써클 탭">
      {CIRCLE_TABS.map((item) => (
        <a key={item.tab} href={circleTabPathOf(slug, item.tab)} aria-current={tab === item.tab ? 'page' : undefined}>{item.label}</a>
      ))}
    </nav>
  )
}

/** The body of the current tab: the general information, the membership, or the posts listed in the circle. */
function CircleTabBody({ slug, tab, circle, onSaved }: { slug: string; tab: CircleTab; circle: Circle; onSaved: (saved: Circle) => void }) {
  switch (tab) {
    case CircleTab.MEMBERS:
      return <CircleMemberPanel circle={circle} />
    case CircleTab.POSTS:
      return <CirclePostPanel slug={slug} canUnlink={showsUnlinkControl(circle)} />
    case CircleTab.GENERAL:
      return <CircleGeneralForm circle={circle} onSaved={onSaved} />
  }
}

/** The screen of one circle: its tab, and the 탈퇴 control of the requester. */
export function CirclePage({ slug, tab }: CirclePageProps) {
  const loaded = useRemote(`circle:${slug}`, (signal) => showCircle(slug, signal))
  const [saved, setSaved] = useState<Circle | null>(null)
  if (loaded.state === 'loading') {
    return <StatusMessage>불러오는 중…</StatusMessage>
  }
  if (loaded.state === 'failed') {
    return <StatusMessage>써클을 찾을 수 없거나 불러오지 못했습니다.</StatusMessage>
  }
  const circle = saved ?? loaded.value
  return (
    <section className="circle-page" aria-label="써클">
      <CircleTabs slug={slug} tab={tab} />
      <CircleTabBody slug={slug} tab={tab} circle={circle} onSaved={setSaved} />
      <CircleLeaveButton slug={slug} />
    </section>
  )
}
