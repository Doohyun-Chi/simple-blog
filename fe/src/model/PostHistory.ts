import type { PostBody, PostStatus } from './Post.ts'
import { type PostConflict, shownTimeOf } from './PostConflict.ts'

/** Mirrors `PostHistoryEntry` in be/apispec.yaml: a saved version of a post in its list. `saved` is a local `yyyy-MM-ddTHH:mm:ss` time. */
export interface PostHistoryEntry {
  version: number
  status: PostStatus
  saved: string
}

/** Mirrors `PostHistory` in be/apispec.yaml, the answer of `GET /public/api/v1/post/{slug}/history`: the highest version first. */
export interface PostHistory {
  versions: PostHistoryEntry[]
}

/** Mirrors `PostHistoryVersion` in be/apispec.yaml: the post as it was when that version was saved. */
export interface PostHistoryVersion {
  version: number
  status: PostStatus
  title: string
  slug: string
  hashTags: string
  content: string
  saved: string
}

/** The post as the reader shows a past version of it: the title, the body and the tags of that version, the rest of the post as it is. */
export function pastPostOf(post: PostBody, past: PostHistoryVersion): PostBody {
  const { title, content, hashTags, status } = past
  return { ...post, title, content, hashTags, status }
}

/** A past version in the form the conflict dialog compares with; it carries no source, as the history does not record who saved it. */
export function conflictOfVersion(past: PostHistoryVersion): PostConflict {
  const { version, title, content, hashTags, saved } = past
  return { version, title, content, hashTags, modified: saved, modifiedSource: null }
}

/** A version as a list shows it: `v12 · 2026-12-07 21:44`. */
export function versionLabelOf(entry: PostHistoryEntry): string {
  return `v${entry.version} · ${shownTimeOf(entry.saved)}`
}
