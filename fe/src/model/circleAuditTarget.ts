import { type AuditAction, AuditAction as Action, type AuditLog } from './CircleAudit.ts'

/** The names the target column shows: a member's nick name by user id, and a post's title by post id. */
export interface AuditNames {
  members: ReadonlyMap<number, string>
  posts: ReadonlyMap<number, string>
}

/** The actions whose target is a member (the target id is the user id). */
const MEMBER_TARGET_ACTIONS: ReadonlySet<AuditAction> = new Set([
  Action.MEMBER_JOIN, Action.MEMBER_REMOVE, Action.ROLE_CHANGE, Action.PERMISSION_CHANGE,
])

/**
 * The target of a row as a name: the post's title when the row is about a post, else the member's nick name for a membership
 * change. Empty when the name is not known (a post no longer listed, a member who has left), as the design says.
 */
export function auditTargetOf(log: AuditLog, names: AuditNames): string {
  if (log.postId !== null) {
    return names.posts.get(log.postId) ?? ''
  }
  if (log.targetId !== null && MEMBER_TARGET_ACTIONS.has(log.action)) {
    return names.members.get(log.targetId) ?? ''
  }
  return ''
}
