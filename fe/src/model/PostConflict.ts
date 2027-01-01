import { type IntegrationType } from './integration.ts'
import { type PostBody, PostSource } from './Post.ts'

/** Mirrors `PostConflict` in be/apispec.yaml: the latest post, answered with the 409 of a save that carried an out of date version. */
export interface PostConflict {
  version: number
  title: string
  content: string
  hashTags: string
  modified: string
  modifiedSource: PostSource | null
  /** The integrations of the latest post; absent when the requester may not change the body, as in PostBody. */
  integrations?: IntegrationType[]
}

/** Mirrors `PostVersion` in be/apispec.yaml, the answer of `GET /public/api/v1/post/{slug}/version`. */
export interface PostVersion {
  version: number
  modified: string
  modifiedSource: PostSource | null
}

/** A save the backend refused because the post changed since the editor read it. Carries the latest post. */
export class ConflictError extends Error {
  readonly latest: PostConflict

  constructor(latest: PostConflict) {
    super(`The post was saved since version ${latest.version} was read`)
    this.name = 'ConflictError'
    this.latest = latest
  }
}

/** Whether a 409 body is the latest post of a version conflict; the other 409, a taken slug, has no body. */
export function isPostConflict(body: unknown): body is PostConflict {
  return typeof body === 'object' && body !== null && 'version' in body && 'content' in body
}

/** The post as it is now, read with `GET /public/api/v1/post/{slug}`, in the form a conflict answers. */
export function conflictOfBody(body: PostBody): PostConflict {
  const { version, title, content, hashTags, modified, modifiedSource, integrations } = body
  return { version, title, content, hashTags, modified, modifiedSource, integrations }
}

/** A local `yyyy-MM-ddTHH:mm:ss` time as the dialog shows it: `yyyy-MM-dd HH:mm`. */
export function shownTimeOf(localDateTime: string): string {
  return localDateTime.slice(0, 'yyyy-MM-ddTHH:mm'.length).replace('T', ' ')
}

/** Who made the last save, as the notice says it: the editor or the agent; nothing when it was not recorded. */
export function sourceLabelOf(source: PostSource | null): string {
  switch (source) {
    case PostSource.EDITOR:
      return '편집기'
    case PostSource.MCP:
      return '에이전트(MCP)'
    case null:
      return '알 수 없는 곳'
  }
}
