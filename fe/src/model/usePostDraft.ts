import { useEffect, useState } from 'react'
import { type IntegrationType, mergedIntegrations, sameIntegrations } from './integration.ts'
import {
  hashTagsText,
  isSavable,
  isUnsaved,
  type PostInput,
  PostStatus,
  REPLACED_MEDIA_MAX,
  type SettablePostStatus,
  typedHashTags,
} from './Post.ts'
import { mediaSlugOf } from './mediaApi.ts'
import type { PostBase } from './postMerge.ts'
import { LIST_PATH } from './routePath.ts'
import { useConnectedIntegrations } from './useConnectedIntegrations.ts'
import { useLeaveGuard } from './useLeaveGuard.ts'
import type { RemoveResult, SaveState } from './useSavePost.ts'
import { useSessionKeepAlive } from './useSessionKeepAlive.ts'

/** Why a removal did not delete the post. */
export type RemoveFailure = Exclude<RemoveResult, 'removed'>

/** The fields as typed. The slug keeps only the characters the spec allows; every edit keeps the session alive. */
function useDraftFields(initial: PostInput, touch: () => void) {
  const [title, updateTitle] = useState(initial.title)
  const [slug, updateSlug] = useState(initial.slug)
  const [content, updateContent] = useState(initial.content)
  const [typedTags, updateTypedTags] = useState(typedHashTags(initial.hashTags ?? ''))
  const [filled, updateFilled] = useState(0)
  /** Replaces every field at once, as a template does; the body editor starts over with the new content. */
  function fill(post: { title: string; slug: string; content: string; hashTags: string }) {
    updateTitle(post.title)
    updateSlug(post.slug)
    updateContent(post.content)
    updateTypedTags(typedHashTags(post.hashTags))
    updateFilled((count) => count + 1)
    touch()
  }
  function touched(update: (value: string) => void): (value: string) => void {
    return (value) => {
      update(value)
      touch()
    }
  }
  return {
    title, slug, content, typedTags, filled, fill,
    editTitle: touched(updateTitle),
    editSlug: touched((value) => updateSlug(value)),
    editContent: touched(updateContent),
    /** The body as the editor first writes it back; nothing was typed, so the keep-alive is not touched. */
    normalizeContent: updateContent,
    editTags: touched(updateTypedTags),
  }
}

/** What was last saved, its status, whether it is published, and whether it exists on the backend yet. A save sent with a status sets it. */
function useSavedPost(initial: PostInput, existing: boolean) {
  const [saved, updateSaved] = useState<PostInput>(initial)
  const [status, updateStatus] = useState<SettablePostStatus>(initial.status ?? PostStatus.DRAFT)
  const [exists, updateExists] = useState(existing)
  function markSaved(input: PostInput, sent: SettablePostStatus | undefined) {
    updateSaved(input)
    updateExists(true)
    if (sent !== undefined) {
      updateStatus(sent)
    }
  }
  return { saved, status, published: status !== PostStatus.DRAFT, exists, markSaved, updateSaved }
}

/**
 * The slugs of the images replaced since the last save, at most REPLACED_MEDIA_MAX of them to send with the next one;
 * once a save went through, the ones it sent are forgotten, as the backend has dealt with them.
 */
function useReplacedMedia() {
  const [slugs, updateSlugs] = useState<string[]>([])
  function replace(sources: string[]) {
    const replaced = sources.map(mediaSlugOf).filter((slug) => slug !== null)
    updateSlugs((known) => [...new Set([...known, ...replaced])])
  }
  function forget(sent: string[]) {
    updateSlugs((known) => known.filter((slug) => !sent.includes(slug)))
  }
  return { toSend: slugs.slice(0, REPLACED_MEDIA_MAX), replace, forget }
}

/** What one save sends besides the fields: the status when one is chosen, the circle of a new post (null for none), the replaced images,
 * and the integrations when they are sent at all (undefined is left out of the JSON, so the backend keeps its own). */
interface SendOptions {
  status: SettablePostStatus | undefined
  circle: string | null
  replacedMedia: string[]
  integrations: IntegrationType[] | undefined
}

/** What a save sends: the fields and the options, where an option that is not given is left out of the body. */
function inputToSend(input: PostInput, options: SendOptions): PostInput {
  const { status, circle, replacedMedia, integrations } = options
  return {
    ...input,
    ...(status === undefined ? {} : { status }),
    ...(circle === null ? {} : { circleSlug: circle }),
    ...(replacedMedia.length === 0 ? {} : { replacedMedia }),
    integrations,
  }
}

/** Deletes the post once `confirmed` says yes; once it is gone the page leaves for the list of all posts. */
function useRemoval(onRemove: () => Promise<RemoveResult>) {
  const [removed, updateRemoved] = useState(false)
  const [removeFailure, updateRemoveFailure] = useState<RemoveFailure | null>(null)
  useEffect(() => {
    if (removed) {
      window.location.assign(LIST_PATH)
    }
  }, [removed])
  async function remove(confirmed: () => Promise<boolean>) {
    if (!(await confirmed())) {
      return
    }
    updateRemoveFailure(null)
    const result = await onRemove()
    if (result === 'removed') {
      updateRemoved(true)
    } else {
      updateRemoveFailure(result)
    }
  }
  return { removed, removeFailure, remove }
}

interface PostDraftOptions {
  initial: PostInput
  /** Whether `initial` is a post the backend already has, as opposed to the start of a new one. */
  existing: boolean
  /** The circle the post is in, or for a new post the one it starts in; null for none. */
  circle: string | null
  saveState: SaveState
  onSave: (input: PostInput) => Promise<boolean>
  onRemove: () => Promise<RemoveResult>
}

/** Tells the keep-alive the session has ended once a save is refused for it, so signing in again can be noticed. */
function useExpireOnRefusedSave(saveState: SaveState, expire: () => void) {
  const refused = saveState.status === 'failed' && saveState.failure === 'expired'
  useEffect(() => {
    if (refused) {
      expire()
    }
  }, [refused, expire])
}

/**
 * The post being written in the editor: its fields, what the buttons may do, and the actions behind them. Leaving the
 * page with unsaved changes asks first, unless the post was deleted. While a save is in flight the buttons stay as they are
 * and the actions do nothing, so a quick save does not make every button blink. 공개 saves with status publish, and 공개 취소, once
 * `confirmed` says yes, with status draft; a plain save sends no status, so an updated post keeps its own. Images
 * replaced in the editor go with the next save, which has the backend delete those nothing shows any more.
 */
export function usePostDraft({ initial, existing, circle: startCircle, saveState, onSave, onRemove }: PostDraftOptions) {
  const keepAlive = useSessionKeepAlive()
  useExpireOnRefusedSave(saveState, keepAlive.expire)
  const fields = useDraftFields(initial, keepAlive.touch)
  const record = useSavedPost(initial, existing)
  const [circle, updateCircle] = useState<string | null>(startCircle)
  const removal = useRemoval(onRemove)
  const replacedMedia = useReplacedMedia()
  const list = useConnectedIntegrations(initial.integrations ?? [])
  const input: PostInput = {
    title: fields.title, slug: fields.slug, content: fields.content, hashTags: hashTagsText(fields.typedTags), integrations: list.connected,
  }
  const saving = saveState.status === 'saving'
  const unsaved = isUnsaved(input, record.saved)
  useLeaveGuard(unsaved && !removal.removed)
  /**
   * Saves the fields with `connected` as the integrations, against `server`, the list the backend has now. A new post always sends
   * its integrations, a template's list among them; an existing one sends them only when they differ from the server's.
   */
  async function sendWith(status: SettablePostStatus | undefined, connected: IntegrationType[], server: IntegrationType[]): Promise<boolean> {
    if (saving) {
      return false
    }
    const sent = replacedMedia.toSend
    const typed: PostInput = { ...input, integrations: connected }
    const changed = !record.exists || !sameIntegrations(connected, server)
    const options = { status, circle, replacedMedia: sent, integrations: changed ? connected : undefined }
    const saved = await onSave(inputToSend(typed, options))
    if (saved) {
      record.markSaved(typed, status)
      replacedMedia.forget(sent)
    }
    return saved
  }
  function saveWith(status?: SettablePostStatus): Promise<boolean> {
    return sendWith(status, list.connected, record.saved.integrations ?? [])
  }
  /** Fills every field of the editor from a template or a start, including its integrations. */
  function fill(post: { title: string; slug: string; content: string; hashTags: string; integrations?: IntegrationType[] }) {
    fields.fill(post)
    list.replace(post.integrations ?? [])
  }
  /**
   * Puts `shown` in the editor (the latest post when it is not given) and counts `latest`, the post as it is now elsewhere,
   * as what was saved, so a merged body still counts as unsaved. The typed slug stays. Integrations are not part of a version, so
   * without `lists` they stay as they are; with it, `connected` is the editor's list and `server` the list the backend has now.
   */
  function adopt(latest: PostBase, shown: PostBase = latest, lists?: { server: IntegrationType[]; connected: IntegrationType[] }) {
    fields.fill({ ...shown, slug: fields.slug })
    if (lists !== undefined) {
      list.replace(lists.connected)
    }
    record.updateSaved({ ...latest, slug: record.saved.slug, integrations: lists?.server ?? record.saved.integrations })
  }
  /**
   * The editor writes the body it opened with back in its own Markdown style (bullets, spacing, escapes). That is the same post,
   * so it becomes what counts as saved too, and the post is not unsaved before anything was typed.
   */
  function normalize(content: string) {
    fields.normalizeContent(content)
    record.updateSaved((saved) => ({ ...saved, content }))
  }
  return {
    ...fields,
    fill,
    connected: list.connected,
    savedIntegrations: record.saved.integrations ?? [],
    replaceIntegrations: list.replace,
    adopt,
    normalize,
    savedSlug: record.saved.slug,
    published: record.published,
    inCircle: circle !== null || record.status === PostStatus.PRIVATE,
    multiCircle: record.status === PostStatus.PRIVATE && circle === null,
    circle,
    chooseCircle: (slug: string | null) => {
      if (!record.exists) {
        updateCircle(slug)
      }
    },
    unsaved,
    canSave: isSavable(input, record.saved.slug),
    canRemove: record.exists && !removal.removed,
    exists: record.exists,
    sessionExpired: keepAlive.expired,
    removeFailure: removal.removeFailure,
    save: () => saveWith(),
    /** Saves over the latest post, whose integrations are `server`: the writer's change (if any) merged over them, see mergedIntegrations. */
    saveOver: async (server: IntegrationType[]) => {
      const merged = mergedIntegrations(list.connected, record.saved.integrations ?? [], server)
      const saved = await sendWith(undefined, merged, server)
      if (saved) {
        list.replace(merged)
      }
      return saved
    },
    publish: () => saveWith(circle === null ? PostStatus.PUBLISH : PostStatus.PRIVATE),
    unpublish: async (confirmed: () => Promise<boolean>) => {
      if (!saving && await confirmed()) {
        await saveWith(PostStatus.DRAFT)
      }
    },
    remove: (confirmed: () => Promise<boolean>) => saving ? Promise.resolve() : removal.remove(confirmed),
    replaceMedia: replacedMedia.replace,
  }
}

/** The draft the editor works on: what usePostDraft returns. */
export type PostDraft = ReturnType<typeof usePostDraft>
