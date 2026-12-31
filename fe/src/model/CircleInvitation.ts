/** Mirrors `CircleInvitationState` in be/apispec.yaml: what the requester may do with the invitation. */
export const CircleInvitationState = { OPEN: 'open', WRONG_ACCOUNT: 'wrongAccount', MEMBER: 'member' } as const
export type CircleInvitationState = (typeof CircleInvitationState)[keyof typeof CircleInvitationState]

/** Mirrors `CircleInvitationView` in be/apispec.yaml. The invited address is never part of it. */
export interface CircleInvitationView {
  circleName: string
  /** Absent when the circle has no description. */
  circleDescription?: string
  inviterNick: string
  /** When the invitation expires, in KST, as `2027-01-30T09:45:11`. */
  expiresDate: string
  viewerState: CircleInvitationState
  /** The circle's slug; present only when the requester is a member. */
  circleSlug?: string
}

/** The expiry as the page shows it, such as `2027년 1월 30일 09:45`; the text as given when it has another form. */
export function expiryTextOf(expiresDate: string): string {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(expiresDate)
  if (match === null) {
    return expiresDate
  }
  const [, year, month, day, hour, minute] = match
  return `${year}년 ${Number(month)}월 ${Number(day)}일 ${hour}:${minute}`
}
