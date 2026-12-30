import { type Circle, CircleTab } from '../model/Circle.ts'
import { listOfCircles } from '../model/circleApi.ts'
import { circleTabPathOf } from '../model/route.ts'
import { useRemote } from '../model/useRemote.ts'
import './CircleSidebarList.css'

/** The main screen's entry, first in the list; it is marked when no circle is selected. */
const MAIN_PATH = '/'
const MAIN_LABEL = '전체'

interface CircleSidebarListProps {
  /** The slug of the circle whose posts are shown, or null on the main screen. */
  selected: string | null
}

/** One entry of the list: a link, marked as the current page when it is the selected one. */
function CircleSidebarLink({ href, label, current }: { href: string; label: string; current: boolean }) {
  return (
    <li>
      <a className="circle-sidebar-link" href={href} aria-current={current ? 'page' : undefined}>{label}</a>
    </li>
  )
}

/** The circles the signed-in user belongs to, above the recent posts; nothing shows when there is no circle. */
export function CircleSidebarList({ selected }: CircleSidebarListProps) {
  const circles = useRemote('sidebar-circles', (signal) => listOfCircles(signal))
  if (circles.state !== 'loaded' || circles.value.circles.length === 0) {
    return null
  }
  return (
    <nav className="circle-sidebar" aria-label="내 써클">
      <ul className="circle-sidebar-list">
        <CircleSidebarLink href={MAIN_PATH} label={MAIN_LABEL} current={selected === null} />
        {circles.value.circles.map((circle: Circle) => (
          <CircleSidebarLink key={circle.slug} href={circleTabPathOf(circle.slug, CircleTab.POSTS)} label={circle.name}
            current={selected === circle.slug} />
        ))}
      </ul>
    </nav>
  )
}
