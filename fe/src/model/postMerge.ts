import { diff3Merge } from 'node-diff3'

/** The parts of a post that can be merged: what the editor read as the post's body, and what it holds now. */
export interface PostBase {
  title: string
  content: string
  /** Comma separated, as `PostBody.hashTags`. */
  hashTags: string
}

/** Whose text a conflict takes: the writer's (mine) or the latest post's (theirs). */
export const MergeSide = { MINE: 'mine', THEIRS: 'theirs' } as const
export type MergeSide = (typeof MergeSide)[keyof typeof MergeSide]

export const ConflictField = { TITLE: 'title', HASH_TAGS: 'hashTags', CONTENT: 'content' } as const
export type ConflictField = (typeof ConflictField)[keyof typeof ConflictField]

/** Where both sides changed the same place differently: the lines of each side. A title or the hash tags is one line. */
export interface ConflictItem {
  id: string
  field: ConflictField
  mine: string[]
  theirs: string[]
}

/** A stretch of the merged body: lines both sides agree on, or the conflict (by id) that takes the chosen side's lines. */
export type ContentPart = { lines: string[] } | { conflict: string }

/** A merge of the writer's post with the latest one, given the post both started from. `conflicts` is empty when it is clean. */
export interface PostMerge {
  content: ContentPart[]
  /** The merged title and hash tags; null where both sides changed it differently, which is then a conflict. */
  title: string | null
  hashTags: string | null
  conflicts: ConflictItem[]
}

/** The sides of the conflicts the writer chose, by conflict id; a conflict left out takes the latest post's. */
export type MergeSides = Readonly<Record<string, MergeSide>>

/** One field merged by the rule of git: a side that did not change gives way to the other; two different changes conflict (null). */
function mergedField(mine: string, base: string, theirs: string): string | null {
  if (mine === theirs || theirs === base) {
    return mine
  }
  return mine === base ? theirs : null
}

function fieldConflict(field: ConflictField, mine: string, theirs: string): ConflictItem[] {
  return [{ id: field, field, mine: [mine], theirs: [theirs] }]
}

/** The body merged line by line (diff3); each place where both sides changed the same lines differently is a conflict item. */
function mergedContent(mine: string, base: string, theirs: string): { parts: ContentPart[]; conflicts: ConflictItem[] } {
  const parts: ContentPart[] = []
  const conflicts: ConflictItem[] = []
  for (const region of diff3Merge(mine.split('\n'), base.split('\n'), theirs.split('\n'))) {
    if (region.ok !== undefined) {
      parts.push({ lines: region.ok })
    } else {
      const id = `${ConflictField.CONTENT}-${conflicts.length}`
      conflicts.push({ id, field: ConflictField.CONTENT, mine: region.conflict.a, theirs: region.conflict.b })
      parts.push({ conflict: id })
    }
  }
  return { parts, conflicts }
}

/** Merges the writer's post (mine) with the latest one (theirs) over the post both started from (base). Never writes markers into the body. */
export function mergePost(mine: PostBase, base: PostBase, theirs: PostBase): PostMerge {
  const title = mergedField(mine.title, base.title, theirs.title)
  const hashTags = mergedField(mine.hashTags, base.hashTags, theirs.hashTags)
  const content = mergedContent(mine.content, base.content, theirs.content)
  const conflicts = [
    ...(title === null ? fieldConflict(ConflictField.TITLE, mine.title, theirs.title) : []),
    ...(hashTags === null ? fieldConflict(ConflictField.HASH_TAGS, mine.hashTags, theirs.hashTags) : []),
    ...content.conflicts,
  ]
  return { content: content.parts, title, hashTags, conflicts }
}

function chosenLines(item: ConflictItem, sides: MergeSides): string[] {
  return sides[item.id] === MergeSide.MINE ? item.mine : item.theirs
}

/** The merged post with each conflict resolved by the chosen side. */
export function resolvedPost(merge: PostMerge, sides: MergeSides): PostBase {
  const byId = new Map(merge.conflicts.map((item) => [item.id, item]))
  const field = (value: string | null, name: ConflictField) => value ?? chosenLines(byId.get(name)!, sides).join('\n')
  const lines = merge.content.flatMap((part) => ('lines' in part ? part.lines : chosenLines(byId.get(part.conflict)!, sides)))
  return { title: field(merge.title, ConflictField.TITLE), hashTags: field(merge.hashTags, ConflictField.HASH_TAGS), content: lines.join('\n') }
}
