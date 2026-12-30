import { useState } from 'react'
import { CircleGeneralForm } from '../component/CircleGeneralForm.tsx'
import { CircleLeaveButton } from '../component/CircleLeaveButton.tsx'
import { CircleMemberPanel } from '../component/CircleMemberPanel.tsx'
import { StatusMessage } from '../component/StatusMessage.tsx'
import { type Circle, CircleTab } from '../model/Circle.ts'
import { showCircle } from '../model/circleApi.ts'
import { circleTabPathOf } from '../model/route.ts'
import { useRemote } from '../model/useRemote.ts'
import './CirclePage.css'

interface CirclePageProps {
  slug: string
  tab: CircleTab
}

/** The tab links of one circle: 일반 and 멤버십. The current one is marked. */
function CircleTabs({ slug, tab }: { slug: string; tab: CircleTab }) {
  return (
    <nav className="circle-tabs" aria-label="써클 탭">
      <a href={circleTabPathOf(slug, CircleTab.GENERAL)} aria-current={tab === CircleTab.GENERAL ? 'page' : undefined}>일반</a>
      <a href={circleTabPathOf(slug, CircleTab.MEMBERS)} aria-current={tab === CircleTab.MEMBERS ? 'page' : undefined}>멤버십</a>
    </nav>
  )
}

/** The screen of one circle: its general information or its membership, and the 탈퇴 control of the requester. */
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
      {tab === CircleTab.MEMBERS
        ? <CircleMemberPanel circle={circle} />
        : <CircleGeneralForm circle={circle} onSaved={setSaved} />}
      <CircleLeaveButton slug={slug} />
    </section>
  )
}
