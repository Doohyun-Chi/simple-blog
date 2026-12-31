import { ApiError, apiUrl, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import type { CircleInvitationView } from './CircleInvitation.ts'
import type {
  Circle, CircleInput, CircleInvitationList, CircleList, CircleMemberCandidateList, CircleMemberInput, CircleMemberList, CircleMember,
  CircleMemberUpdate, CircleUpdate,
} from './Circle.ts'

const CIRCLES_PATH = '/public/api/v1/circles'

/** The URL path of a circle, with its slug encoded. */
export function circlePath(slug: string): string {
  return `${CIRCLES_PATH}/${encodeURIComponent(slug)}`
}

/** Calls `GET /public/api/v1/circles` (listOfCircles): the circles the signed-in user belongs to. */
export function listOfCircles(signal?: AbortSignal): Promise<CircleList> {
  return requestJson<CircleList>(CIRCLES_PATH, { signal, credentials: 'include' })
}

/** Calls `POST /public/api/v1/circles` (createCircle); the creator becomes its first Captain. */
export function createCircle(input: CircleInput): Promise<Circle> {
  return requestJson<Circle>(CIRCLES_PATH, jsonRequest('POST', input))
}

/** Calls `GET /public/api/v1/circles/{slug}` (showCircle). */
export function showCircle(slug: string, signal?: AbortSignal): Promise<Circle> {
  return requestJson<Circle>(circlePath(slug), { signal, credentials: 'include' })
}

/** Calls `PUT /public/api/v1/circles/{slug}` (updateCircle): the name, description and co-editing default; a Captain only. */
export function updateCircle(slug: string, update: CircleUpdate): Promise<Circle> {
  return requestJson<Circle>(circlePath(slug), jsonRequest('PUT', update))
}

/** Calls `GET /public/api/v1/circles/{slug}/members` (listOfCircleMembers). */
export function listOfCircleMembers(slug: string, signal?: AbortSignal): Promise<CircleMemberList> {
  return requestJson<CircleMemberList>(`${circlePath(slug)}/members`, { signal, credentials: 'include' })
}

/** Calls `GET /public/api/v1/circles/{slug}/member-candidates?q=` (listOfMemberCandidates): users to add, for ADD holders. */
export function listOfMemberCandidates(slug: string, query: string, signal?: AbortSignal): Promise<CircleMemberCandidateList> {
  const params = new URLSearchParams({ q: query })
  return requestJson<CircleMemberCandidateList>(`${circlePath(slug)}/member-candidates?${params}`, { signal, credentials: 'include' })
}

/** Calls `POST /public/api/v1/circles/{slug}/members` (addCircleMember): adds an existing user as Crew. */
export function addCircleMember(slug: string, input: CircleMemberInput): Promise<CircleMember> {
  return requestJson<CircleMember>(`${circlePath(slug)}/members`, jsonRequest('POST', input))
}

/** Calls `PUT /public/api/v1/circles/{slug}/members/{userId}` (updateCircleMember); the answer holds the values as stored. */
export function updateCircleMember(slug: string, userId: number, update: CircleMemberUpdate): Promise<CircleMember> {
  return requestJson<CircleMember>(`${circlePath(slug)}/members/${userId}`, jsonRequest('PUT', update))
}

/** Calls `DELETE /public/api/v1/circles/{slug}/members/{userId}` (removeCircleMember): removes a member, with REMOVE. */
export function removeCircleMember(slug: string, userId: number): Promise<void> {
  return deleteMember(`${circlePath(slug)}/members/${userId}`)
}

/** Calls `DELETE /public/api/v1/circles/{slug}/members/me` (leaveCircle): the requester leaves the circle. */
export function leaveCircle(slug: string): Promise<void> {
  return deleteMember(`${circlePath(slug)}/members/me`)
}

/** Sends one DELETE of a membership; the answer is 204 with no body, and a failure is thrown as an ApiError. */
async function deleteMember(path: string): Promise<void> {
  const response = await fetch(apiUrl(path), { method: 'DELETE', headers: csrfHeaders(), credentials: 'include' })
  if (!response.ok) {
    throw new ApiError(`DELETE ${path} failed: ${response.status}`, response.status)
  }
}

/** The message a screen shows for a failed circle call, by its HTTP status. */
export function circleFailureOf(error: unknown): string {
  if (!(error instanceof ApiError)) {
    return '요청을 처리하지 못했습니다.'
  }
  switch (error.status) {
    case 400:
      return '입력을 확인해 주세요.'
    case 403:
      return '이 작업을 할 권한이 없습니다.'
    case 404:
      return '써클을 찾을 수 없습니다.'
    case 409:
      return '현재 써클 상태와 맞지 않습니다. 마지막 Captain이거나 이미 멤버인지 확인해 주세요.'
    default:
      return '요청을 처리하지 못했습니다.'
  }
}

/** A write rides on the session cookie, and the backend wants the CSRF token it published echoed in a header. */
function jsonRequest(method: string, body: object): RequestInit {
  const headers = { 'Content-Type': 'application/json', ...csrfHeaders() }
  return { method, headers, body: JSON.stringify(body), credentials: 'include' }
}

/** Accepts a circle invitation with its token: the signed-in user joins as CREW with EDITOR, and the circle is the answer. */
/** Calls `GET /public/api/v1/circle-invitations/{token}` (showCircleInvitation): the invitation and the requester's state; no session needed. */
export function showCircleInvitation(token: string, signal?: AbortSignal): Promise<CircleInvitationView> {
  return requestJson<CircleInvitationView>(`/public/api/v1/circle-invitations/${encodeURIComponent(token)}`, {
    signal,
    credentials: 'include',
  })
}

export function acceptCircleInvitation(token: string): Promise<Circle> {
  return requestJson<Circle>(`/public/api/v1/circle-invitations/${encodeURIComponent(token)}/membership`, {
    method: 'POST',
    headers: csrfHeaders(),
    credentials: 'include',
  })
}

/** The message of a failed acceptance: the statuses the spec gives an invitation, as the visitor should read them. */
export function invitationFailureOf(error: unknown): string {
  if (!(error instanceof ApiError)) {
    return '요청을 처리하지 못했습니다.'
  }
  switch (error.status) {
    case 403:
      return '이 초대는 다른 계정의 이메일로 보내졌습니다. 초대받은 주소로 로그인해 주세요.'
    case 404:
      return '초대 링크를 찾을 수 없습니다.'
    case 409:
      return '이미 이 써클의 멤버입니다.'
    case 410:
      return '만료되었거나 이미 사용된 초대입니다.'
    default:
      return '요청을 처리하지 못했습니다.'
  }
}

/** Sends the invitation mails to the addresses, for a requester with INVITE. A 503 means the mail failed; the same request can be sent again. */
export function sendCircleInvitations(slug: string, emails: string[]): Promise<CircleInvitationList> {
  return requestJson<CircleInvitationList>(`${circlePath(slug)}/invitations`, jsonRequest('POST', { emails }))
}
