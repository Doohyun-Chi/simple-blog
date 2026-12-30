import { useState } from 'react'
import { Button, confirm, Text } from 'design-system'
import {
  type CircleMember, type CircleMemberUpdate, type CirclePermission, CirclePermissionGroup, CircleRole,
} from '../model/Circle.ts'
import { extrasOutsideGroup, GRANTABLE_PERMISSIONS, isCheckedFor, isHeldByGroup } from '../model/circleRules.ts'
import type { CircleChange } from '../model/useCircleMembers.ts'
import './CircleMemberRow.css'

const REMOVE_QUESTION = '이 멤버를 써클에서 추방할까요? 이 멤버가 이 써클의 글에 가진 편집 권한도 사라집니다.'

interface CircleMemberRowProps {
  member: CircleMember
  /** Whether the requester is a Captain: then the role, the group and the extra permissions are editable. */
  captain: boolean
  /** Whether the requester may remove members (REMOVE). */
  canRemove: boolean
  onChange: (update: CircleMemberUpdate) => Promise<CircleChange>
  onRemove: () => Promise<CircleChange>
}

/** The draft a row starts from: the values the server holds for the member. */
function draftOf(member: CircleMember): CircleMemberUpdate {
  return { role: member.role, permissionGroup: member.permissionGroup, permissions: member.permissions }
}

/** Whether the save control shows: only to a Captain, who edits the member. */
function showsSaveOf(captain: boolean): boolean {
  return captain
}

/** Whether the remove control shows: any REMOVE holder, Captain rows included; the server refuses only the last Captain. */
function showsRemoveOf(canRemove: boolean): boolean {
  return canRemove
}

/** Whether the email is shown: only to a Captain, and only when the server sent one. */
function showsEmailOf(member: CircleMember, captain: boolean): boolean {
  return captain && member.email !== undefined
}

/** What a member has, written as one line for a Crew member's view. */
function summaryOf(member: CircleMember): string {
  const extras = member.permissions.length === 0 ? '없음' : member.permissions.join(', ')
  return `${member.role} · ${member.permissionGroup} · 추가 권한: ${extras}`
}

/** The row of a member. A Captain edits the role, the group and the extra permissions here, and saves them. */
export function CircleMemberRow({ member, captain, canRemove, onChange, onRemove }: CircleMemberRowProps) {
  const [draft, setDraft] = useState<CircleMemberUpdate>(() => draftOf(member))
  const [failure, setFailure] = useState<string | null>(null)

  async function save() {
    const result = await onChange({ ...draft, permissions: extrasOutsideGroup(draft.permissionGroup, draft.permissions) })
    setFailure(result.ok ? null : result.message)
  }

  async function remove() {
    if (await confirm(REMOVE_QUESTION, { danger: true })) {
      const result = await onRemove()
      setFailure(result.ok ? null : result.message)
    }
  }

  return (
    <li className="circle-member-row">
      <div className="circle-member-identity">
        <Text variant="label">{member.nick ?? '닉네임 없음'}</Text>
        {showsEmailOf(member, captain) && <Text variant="small">{member.email}</Text>}
      </div>
      {captain ? <CaptainControls draft={draft} onDraft={setDraft} /> : <Text variant="small">{summaryOf(member)}</Text>}
      <div className="circle-member-actions">
        {showsSaveOf(captain) && <Button onClick={() => void save()}>저장</Button>}
        {showsRemoveOf(canRemove) && <Button variant="danger" onClick={() => void remove()}>추방</Button>}
      </div>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
    </li>
  )
}

interface CaptainControlsProps {
  draft: CircleMemberUpdate
  onDraft: (draft: CircleMemberUpdate) => void
}

/** The role, the group and the extra permissions of a member, as a Captain edits them. A Captain always has the group ALL. */
function CaptainControls({ draft, onDraft }: CaptainControlsProps) {
  return (
    <div className="circle-member-controls">
      <select aria-label="역할" value={draft.role} onChange={(event) => onDraft(roleDraft(draft, event.target.value))}>
        <option value={CircleRole.CREW}>Crew</option>
        <option value={CircleRole.CAPTAIN}>Captain</option>
      </select>
      <select aria-label="권한 그룹" value={draft.permissionGroup} disabled={isCaptainDraft(draft)}
        onChange={(event) => onDraft({ ...draft, permissionGroup: event.target.value as CirclePermissionGroup })}>
        {Object.values(CirclePermissionGroup).map((group) => <option key={group} value={group}>{group}</option>)}
      </select>
      <div className="circle-member-extras">
        {GRANTABLE_PERMISSIONS.map((permission) => (
          <label key={permission}>
            <input type="checkbox" checked={isCheckedFor(draft.permissionGroup, draft.permissions, permission)}
              disabled={isHeldByGroup(draft.permissionGroup, permission)}
              onChange={(event) => onDraft({ ...draft, permissions: extrasWith(draft.permissions, permission, event.target.checked) })} />
            {permission}
          </label>
        ))}
      </div>
    </div>
  )
}

/** Whether the draft makes a Captain, whose group is fixed to ALL. */
function isCaptainDraft(draft: CircleMemberUpdate): boolean {
  return draft.role === CircleRole.CAPTAIN
}

/** The draft after the role changed: a Captain takes the group ALL, as the server requires. */
function roleDraft(draft: CircleMemberUpdate, role: string): CircleMemberUpdate {
  return role === CircleRole.CAPTAIN
    ? { ...draft, role: CircleRole.CAPTAIN, permissionGroup: CirclePermissionGroup.ALL }
    : { ...draft, role: CircleRole.CREW }
}

/** The extra permissions with one permission added or removed. */
function extrasWith(current: CirclePermission[], permission: CirclePermission, on: boolean): CirclePermission[] {
  const rest = current.filter((item) => item !== permission)
  return on ? [...rest, permission] : rest
}
