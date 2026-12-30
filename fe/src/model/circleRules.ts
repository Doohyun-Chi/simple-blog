import { type Circle, CirclePermission, CircleRole } from './Circle.ts'

/** Whether the requester is a Captain of the circle, the only role that changes the circle and its members. */
export function isCaptain(circle: Circle): boolean {
  return circle.myRole === CircleRole.CAPTAIN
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
