/** A member's role in a circle, as be/apispec.yaml gives it. */
export const CircleRole = { CAPTAIN: 'CAPTAIN', CREW: 'CREW' } as const
export type CircleRole = (typeof CircleRole)[keyof typeof CircleRole]

/** A permission group defined by the system. */
export const CirclePermissionGroup = { ALL: 'ALL', EDITOR: 'EDITOR', READER: 'READER' } as const
export type CirclePermissionGroup = (typeof CirclePermissionGroup)[keyof typeof CirclePermissionGroup]

/** One permission of a circle. SHARE is listed, but no screen of this stage grants or uses it. */
export const CirclePermission = {
  VIEW: 'VIEW',
  COMMENT: 'COMMENT',
  EDIT: 'EDIT',
  PUBLISH: 'PUBLISH',
  INVITE: 'INVITE',
  ADD: 'ADD',
  REMOVE: 'REMOVE',
  SHARE: 'SHARE',
} as const
export type CirclePermission = (typeof CirclePermission)[keyof typeof CirclePermission]

/** The tabs of one circle: the general information, the membership and the posts listed in it. */
export const CircleTab = { MAIN: 'main', GENERAL: 'general', MEMBERS: 'members', POSTS: 'posts', AUDIT: 'audit' } as const
export type CircleTab = (typeof CircleTab)[keyof typeof CircleTab]

/** A circle with the requester's own membership, as be/apispec.yaml gives it. `createdDate` is KST. */
export interface Circle {
  id: number
  slug: string
  name: string
  desc: string | null
  allowCoedit: boolean
  createdDate: string
  myRole: CircleRole
  myPermissionGroup: CirclePermissionGroup
  myPermissions: CirclePermission[]
}

export interface CircleList {
  circles: Circle[]
}

export interface CircleInput {
  slug: string
  name: string
  desc: string | null
  allowCoedit: boolean
}

export interface CircleUpdate {
  name: string
  desc: string | null
  allowCoedit: boolean
}

/** A member of a circle. `email` is present only when the requester is a Captain. */
export interface CircleMember {
  userId: number
  nick: string | null
  role: CircleRole
  permissionGroup: CirclePermissionGroup
  permissions: CirclePermission[]
  joinedDate: string
  email?: string
}

export interface CircleMemberList {
  members: CircleMember[]
}

export interface CircleMemberInput {
  userId: number
  permissionGroup?: CirclePermissionGroup
  permissions?: CirclePermission[]
}

export interface CircleMemberUpdate {
  role: CircleRole
  permissionGroup: CirclePermissionGroup
  permissions: CirclePermission[]
}

/** A user who can be added to a circle: the id and the nick name only. */
export interface CircleMemberCandidate {
  userId: number
  nickname: string
}

export interface CircleMemberCandidateList {
  candidates: CircleMemberCandidate[]
}

/** The lengths the circle forms accept, as be/apispec.yaml states them. */
export const CIRCLE_NAME_MAX_LENGTH = 128
export const CIRCLE_DESC_MAX_LENGTH = 1024
export const CIRCLE_QUERY_MIN_LENGTH = 2
export const CIRCLE_QUERY_MAX_LENGTH = 60

/** The most addresses one invitation request may hold, counted before duplicates are removed (the spec). */
export const CIRCLE_INVITE_MAX = 20

/** An invitation sent: the invited address and when it expires, in KST. */
export interface CircleInvitation {
  email: string
  expiresDate: string
}

export interface CircleInvitationList {
  invitations: CircleInvitation[]
}
