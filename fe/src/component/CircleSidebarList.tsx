import { IconUsers } from '@tabler/icons-react'
import { Icon, Select } from 'design-system'
import { type Circle, type CircleList } from '../model/Circle.ts'
import { circlePathOf } from '../model/routePath.ts'
import type { Remote } from '../model/useRemote.ts'
import './CircleSidebarList.css'

/** The value of the entry for the main screen, which has no circle. */
const MAIN_VALUE = ''
const MAIN_LABEL = '메인'
const MAIN_PATH = '/'

interface CircleSidebarListProps {
  /** The slug of the selected circle, or null on the main screen: the combo then shows 메인. */
  selected: string | null
  /** The circles the visitor belongs to, loaded by the main page. */
  circles: Remote<CircleList | null>
}

/** The address a choice of the combo goes to: the main screen for 메인, else the main page of the circle. */
function pathOfChoice(value: string): string {
  return value === MAIN_VALUE ? MAIN_PATH : circlePathOf(value)
}

/** The circles the signed-in user belongs to, as a combo above the recent posts; nothing shows when there is no circle. */
export function CircleSidebarList({ selected, circles }: CircleSidebarListProps) {
  if (circles.state !== 'loaded' || circles.value === null || circles.value.circles.length === 0) {
    return null
  }
  return (
    <div className="circle-sidebar">
      <Icon className="circle-sidebar-icon" icon={IconUsers} size="1.25em" />
      <Select aria-label="내 써클" className="circle-sidebar-select" value={selected ?? MAIN_VALUE}
        onChange={(event) => window.location.assign(pathOfChoice(event.target.value))}>
        <option value={MAIN_VALUE}>{MAIN_LABEL}</option>
        {circles.value.circles.map((circle: Circle) => (
          <option key={circle.slug} value={circle.slug}>{circle.name}</option>
        ))}
      </Select>
    </div>
  )
}
