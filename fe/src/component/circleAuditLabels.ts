import { AuditActorKind, AuditAction, AuditChannel, type AuditLog } from '../model/CircleAudit.ts'
import type { AuditNames } from '../model/circleAuditTarget.ts'

/** The Korean names of the actions, shown in the action column and the action filter. */
export const AUDIT_ACTION_LABELS: Record<AuditAction, string> = {
  [AuditAction.CIRCLE_CREATE]: '써클 생성',
  [AuditAction.CIRCLE_UPDATE]: '써클 이름·설명 변경',
  [AuditAction.CIRCLE_COEDIT_DEFAULT]: '써클 기본 공동 편집 변경',
  [AuditAction.MEMBER_INVITE]: '멤버 초대',
  [AuditAction.MEMBER_JOIN]: '멤버 참여',
  [AuditAction.MEMBER_REMOVE]: '멤버 제거',
  [AuditAction.ROLE_CHANGE]: '역할 변경',
  [AuditAction.PERMISSION_CHANGE]: '권한 변경',
  [AuditAction.POST_LINK]: '글 연결',
  [AuditAction.POST_UNLINK]: '글 연결 해제',
  [AuditAction.POST_CREATE]: '글 작성',
  [AuditAction.POST_UPDATE]: '글 수정',
  [AuditAction.POST_PUBLISH]: '글 게시',
  [AuditAction.POST_UNPUBLISH]: '글 게시 취소',
  [AuditAction.POST_MOVE]: '글 이동',
  [AuditAction.POST_COPY]: '글 복사',
  [AuditAction.POST_DELETE]: '글 삭제',
  [AuditAction.POST_READ]: '글 조회',
  [AuditAction.COEDIT_CHANGE]: '글 공동 편집 변경',
  [AuditAction.COMMENT_CREATE]: '댓글 작성',
  [AuditAction.COMMENT_REPLY]: '댓글 답글',
  [AuditAction.COMMENT_RESOLVE]: '댓글 해결 상태 변경',
}

/** The actions in the order the filter lists them. */
export const AUDIT_ACTIONS = Object.values(AuditAction)

/** Who acted, as the actor column shows it. */
export const AUDIT_ACTOR_LABELS: Record<AuditActorKind, string> = {
  [AuditActorKind.USER]: '사용자',
  [AuditActorKind.AGENT]: '에이전트',
}

/** How the action was made, as the channel column shows it. */
export const AUDIT_CHANNEL_LABELS: Record<AuditChannel, string> = {
  [AuditChannel.WEB]: '웹',
  [AuditChannel.MCP]: 'MCP',
}

/**
 * The 누가 text of a row: the member's nick name, else 사용자 or 에이전트. An agent also shows the last six characters of its MCP key.
 */
export function actorTextOf(log: AuditLog, names: AuditNames): string {
  const nick = names.members.get(log.actorId)
  if (log.actorKind === AuditActorKind.USER) {
    return nick ?? AUDIT_ACTOR_LABELS[AuditActorKind.USER]
  }
  if (log.keyTail === null) {
    return nick ?? AUDIT_ACTOR_LABELS[AuditActorKind.AGENT]
  }
  return `${nick ?? AUDIT_ACTOR_LABELS[AuditActorKind.AGENT]} (키 …${log.keyTail})`
}
