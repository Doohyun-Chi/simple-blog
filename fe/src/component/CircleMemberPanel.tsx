import { Text } from 'design-system'
import { type Circle, type CircleMember } from '../model/Circle.ts'
import { showsAddBox, showsCaptainControls, showsInviteBox, showsRemoveControl } from '../model/circleRules.ts'
import { useCircleMembers } from '../model/useCircleMembers.ts'
import { CircleMemberAddBox } from './CircleMemberAddBox.tsx'
import { CircleMemberRow } from './CircleMemberRow.tsx'
import { CircleInviteBox } from './CircleInviteBox.tsx'
import { StatusMessage } from './StatusMessage.tsx'
import './CircleMemberPanel.css'

interface CircleMemberPanelProps {
  circle: Circle
}

/** Changes when the server values change, so a row starts its draft again from them. */
function memberKeyOf(member: CircleMember): string {
  return [member.userId, member.role, member.permissionGroup, member.permissions.join(',')].join(':')
}

/** The members of a circle: each member's nick name, role, group and extra permissions, then the add box for ADD holders. */
export function CircleMemberPanel({ circle }: CircleMemberPanelProps) {
  const { members, add, change, remove } = useCircleMembers(circle.slug)
  return (
    <section className="circle-member-panel" aria-label="멤버십">
      <Text variant="heading">멤버십</Text>
      {members.state === 'loading' && <StatusMessage>불러오는 중…</StatusMessage>}
      {members.state === 'failed' && <StatusMessage>멤버 목록을 불러오지 못했습니다.</StatusMessage>}
      {members.state === 'loaded' && (
        <ul className="circle-member-list">
          {members.value.members.map((member) => (
            <CircleMemberRow key={memberKeyOf(member)} member={member} captain={showsCaptainControls(circle)}
              canRemove={showsRemoveControl(circle)} onChange={(update) => change(member.userId, update)}
              onRemove={() => remove(member.userId)} />
          ))}
        </ul>
      )}
      {showsAddBox(circle) && <CircleMemberAddBox slug={circle.slug} onAdd={(userId) => add({ userId })} />}
      {showsInviteBox(circle) && <CircleInviteBox slug={circle.slug} />}
    </section>
  )
}
