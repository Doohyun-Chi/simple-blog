/** The action of an audit row, the codes of be/apispec.yaml (AuditAction, architecture-for-circle #112, #117, #119, #120). */
export const AuditAction = {
  CIRCLE_CREATE: 'CIRCLE_CREATE',
  CIRCLE_UPDATE: 'CIRCLE_UPDATE',
  CIRCLE_COEDIT_DEFAULT: 'CIRCLE_COEDIT_DEFAULT',
  MEMBER_INVITE: 'MEMBER_INVITE',
  MEMBER_JOIN: 'MEMBER_JOIN',
  MEMBER_REMOVE: 'MEMBER_REMOVE',
  ROLE_CHANGE: 'ROLE_CHANGE',
  PERMISSION_CHANGE: 'PERMISSION_CHANGE',
  POST_LINK: 'POST_LINK',
  POST_UNLINK: 'POST_UNLINK',
  POST_CREATE: 'POST_CREATE',
  POST_UPDATE: 'POST_UPDATE',
  POST_PUBLISH: 'POST_PUBLISH',
  POST_UNPUBLISH: 'POST_UNPUBLISH',
  POST_MOVE: 'POST_MOVE',
  POST_COPY: 'POST_COPY',
  POST_DELETE: 'POST_DELETE',
  POST_READ: 'POST_READ',
  COEDIT_CHANGE: 'COEDIT_CHANGE',
  COMMENT_CREATE: 'COMMENT_CREATE',
  COMMENT_REPLY: 'COMMENT_REPLY',
  COMMENT_RESOLVE: 'COMMENT_RESOLVE',
} as const
export type AuditAction = (typeof AuditAction)[keyof typeof AuditAction]

/** Who acted: the signed-in user, or an agent acting with the MCP key of a user. */
export const AuditActorKind = { USER: 'USER', AGENT: 'AGENT' } as const
export type AuditActorKind = (typeof AuditActorKind)[keyof typeof AuditActorKind]

/** How the action was made. */
export const AuditChannel = { WEB: 'WEB', MCP: 'MCP' } as const
export type AuditChannel = (typeof AuditChannel)[keyof typeof AuditChannel]

/** One row of the audit log of a circle, as the spec's AuditLog gives it. */
export interface AuditLog {
  id: number
  circleId: number
  postId: number | null
  actorId: number
  actorKind: AuditActorKind
  keyTail: string | null
  channel: AuditChannel
  action: AuditAction
  targetId: number | null
  detail: string | null
  createdDate: string
}

export interface AuditLogList {
  logs: AuditLog[]
}

/** The filters of the list: KST dates, both inclusive, and one action; null keeps every row of that filter. */
export interface AuditLogFilter {
  from: string | null
  to: string | null
  action: AuditAction | null
}

/** The rows asked for per page; the list grows by the same count. */
export const AUDIT_PAGE = 50

/** How many days the list shows when it opens: the last 30 days, the day it opens included. */
export const AUDIT_RECENT_DAYS = 30
