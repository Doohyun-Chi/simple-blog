import type { PostSummary } from './Post.ts'
import { type Circle, CirclePermission, CirclePermissionGroup, CircleRole } from './Circle.ts'

/** Whether the requester is a Captain of the circle, the only role that changes the circle and its members. */
export function isCaptain(circle: Circle): boolean {
  return circle.myRole === CircleRole.CAPTAIN
}

/** Whether the write-in-circle control shows: a member who may publish to the circle (PUBLISH) can start a post there. */
export function showsWriteInCircle(circle: Circle): boolean {
  return hasPermission(circle, CirclePermission.PUBLISH)
}

/** Whether the requester has the permission, through the group or as an extra one (the server's effective list). */
export function hasPermission(circle: Circle, permission: CirclePermission): boolean {
  return circle.myPermissions.includes(permission)
}

/** The invitation-by-search box shows for a member who may add users (ADD). */
export function showsAddBox(circle: Circle): boolean {
  return hasPermission(circle, CirclePermission.ADD)
}

/** The removal control of other members shows for a member who may remove (REMOVE). */
export function showsRemoveControl(circle: Circle): boolean {
  return hasPermission(circle, CirclePermission.REMOVE)
}

/** Only a Captain sees and changes the general settings and the role or permission of a member. */
export function showsCaptainControls(circle: Circle): boolean {
  return isCaptain(circle)
}

/**
 * The extra permissions a Captain may check on a member. SHARE is left out: the server refuses it, since no endpoint of this stage
 * grants or checks it.
 */
export const GRANTABLE_PERMISSIONS: CirclePermission[] = [
  CirclePermission.VIEW,
  CirclePermission.COMMENT,
  CirclePermission.EDIT,
  CirclePermission.PUBLISH,
  CirclePermission.INVITE,
  CirclePermission.ADD,
  CirclePermission.REMOVE,
]

/**
 * The permissions each group gives, as the spec states them (SHARE included, though no checkbox shows it). A group's permissions are
 * fixed: the checkboxes for them are checked and cannot be changed.
 */
const GROUP_PERMISSIONS: Record<CirclePermissionGroup, CirclePermission[]> = {
  [CirclePermissionGroup.ALL]: Object.values(CirclePermission),
  [CirclePermissionGroup.EDITOR]: [
    CirclePermission.PUBLISH, CirclePermission.EDIT, CirclePermission.COMMENT, CirclePermission.VIEW, CirclePermission.SHARE,
  ],
  [CirclePermissionGroup.READER]: [CirclePermission.COMMENT, CirclePermission.VIEW, CirclePermission.SHARE],
}

/** Whether the group gives the permission, so its checkbox is fixed on. */
export function isHeldByGroup(group: CirclePermissionGroup, permission: CirclePermission): boolean {
  return GROUP_PERMISSIONS[group].includes(permission)
}

/** Whether a checkbox shows checked: held by the group, or chosen as an extra permission. */
export function isCheckedFor(group: CirclePermissionGroup, extras: CirclePermission[], permission: CirclePermission): boolean {
  return isHeldByGroup(group, permission) || extras.includes(permission)
}

/** The extra permissions to save: the chosen ones only, without any the group already gives. */
export function extrasOutsideGroup(group: CirclePermissionGroup, extras: CirclePermission[]): CirclePermission[] {
  return extras.filter((permission) => !isHeldByGroup(group, permission))
}

/** The invitation box shows for a member who may invite (INVITE). */
export function showsInviteBox(circle: Circle): boolean {
  return hasPermission(circle, CirclePermission.INVITE)
}

/** The addresses typed in the invitation box: split at commas, trimmed, with the empty entries dropped. */
export function emailsTyped(text: string): string[] {
  return text.split(',').map((item) => item.trim()).filter((item) => item !== '')
}

/** An expiry time shown as 'YYYY-MM-DD HH:mm' (the server gives KST without a zone). */
export function expiryTextOf(expiresDate: string): string {
  return expiresDate.replace('T', ' ').slice(0, 16)
}

/** The unlink control of a post in a circle shows for its author (canEdit) and for a member who may publish (PUBLISH). */
export function showsUnlinkControl(circle: Circle, post: PostSummary): boolean {
  return post.canEdit === true || hasPermission(circle, CirclePermission.PUBLISH)
}
