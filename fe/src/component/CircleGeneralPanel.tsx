import type { Circle } from '../model/Circle.ts'
import { showsAddBox, showsInviteBox } from '../model/circleRules.ts'
import { useCircleMembers } from '../model/useCircleMembers.ts'
import { CircleGeneralForm } from './CircleGeneralForm.tsx'
import { CircleInviteBox } from './CircleInviteBox.tsx'
import { CircleLeaveButton } from './CircleLeaveButton.tsx'
import { CircleMemberAddBox } from './CircleMemberAddBox.tsx'
import './CircleGeneralPanel.css'

interface CircleGeneralPanelProps {
  circle: Circle
  /** Called with the circle as the server saved it. */
  onSaved: (circle: Circle) => void
}

/**
 * The general tab: the circle's information, then the add box for ADD holders and the invite box for INVITE holders, and the
 * 탈퇴 control for every member.
 */
export function CircleGeneralPanel({ circle, onSaved }: CircleGeneralPanelProps) {
  const { add } = useCircleMembers(circle.slug)
  return (
    <div className="circle-general-panel">
      <CircleGeneralForm circle={circle} onSaved={onSaved} />
      {showsAddBox(circle) && <CircleMemberAddBox slug={circle.slug} onAdd={(userId) => add({ userId })} />}
      {showsInviteBox(circle) && <CircleInviteBox slug={circle.slug} />}
      <CircleLeaveButton slug={circle.slug} />
    </div>
  )
}
