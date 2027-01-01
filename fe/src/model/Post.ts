import { cleanSlug } from 'design-system'
import { type IntegrationType, sameIntegrations } from './integration.ts'

/** Values of the `queryType` parameter of `GET /public/api/v1/posts` in be/apispec.yaml. */
export const PostQueryType = { KEYWORD: 'keyword', TAG: 'tag' } as const
export type PostQueryType = (typeof PostQueryType)[keyof typeof PostQueryType]

export const DEFAULT_POST_QUERY_TYPE: PostQueryType = PostQueryType.KEYWORD

/**
 * Values of `PostBody.type` in be/apispec.yaml. Each is also the first path segment readers open it at: /post/{slug},
 * /page/{slug}, /template/{slug}. A template is the starting point of new posts; see Template.ts.
 */
export const PostType = { POST: 'post', PAGE: 'page', TEMPLATE: 'template' } as const
export type PostType = (typeof PostType)[keyof typeof PostType]

/** Values of `PostBody.status` and `PostSummary.status` in be/apispec.yaml. */
export const PostStatus = { DRAFT: 'draft', PUBLISH: 'publish', PRIVATE: 'private' } as const
export type PostStatus = (typeof PostStatus)[keyof typeof PostStatus]

/** Values of `PostBody.modifiedSource` in be/apispec.yaml: where the last save of a post came from. */
export const PostSource = { EDITOR: 'editor', MCP: 'mcp' } as const
export type PostSource = (typeof PostSource)[keyof typeof PostSource]

/** The statuses a writer may send in `PostInput.status`. */
export type SettablePostStatus = typeof PostStatus.DRAFT | typeof PostStatus.PUBLISH | typeof PostStatus.PRIVATE

/** Mirrors `PostSummary` in be/apispec.yaml. `slug` is the stored form; see readerSlug. */
export interface PostSummary {
  id: number
  title: string
  slug: string
  /** publish, or draft or private for the signed-in user's own posts. */
  status: PostStatus
  date: string
  /** When the post was first published, in the same form as `date`; null when it never was. See shownDateOf. */
  published: string | null
  /** The author's nick name as kept with the post when it was saved; null when there is none. */
  author: string | null
  /** The number of likes of the post, 0 before its first like. */
  likes: number
  /** Whether the visitor likes the post; always false for a visitor who is not signed in. */
  liked: boolean
  /** Whether the requester wrote the post; false for a visitor. Optional in the spec, read as false when left out. */
  canEdit?: boolean
  /** Only in the card view, and only when the post has an image: its absolute URL. */
  thumbnail?: string
  /** Only in the card view: the first 200 characters of the content as plain text. */
  excerpt?: string
}

/** Values of the `view` parameter of `GET /public/api/v1/posts` in be/apispec.yaml. */
export const PostListView = { LIST: 'list', CARD: 'card' } as const
export type PostListView = (typeof PostListView)[keyof typeof PostListView]

/** Whose posts `GET /public/api/v1/posts` lists: the published ones plus the viewer's own, or the viewer's own only. */
export const PostListScope = { ALL: 'all', MINE: 'mine' } as const
export type PostListScope = (typeof PostListScope)[keyof typeof PostListScope]

/** Mirrors `PostList` in be/apispec.yaml. */
export interface PostList {
  posts: PostSummary[]
  /** Whether a post follows the last one of this list. */
  hasNext: boolean
}

/** Mirrors `PostBody` in be/apispec.yaml. `content` is stored WordPress markup, not rendered HTML. */
export interface PostBody {
  /** The id of the post, the tb_post.id; the circle endpoints take it as `postId`. */
  id: number
  title: string
  content: string
  status: PostStatus
  type: PostType
  date: string
  /** When the post was first published, kept when it went back to draft; null when it never was. See shownDateOf. */
  published: string | null
  modified: string
  /** Comma or whitespace separated, without the # prefix; empty when there are none. See hashTagsOf. */
  hashTags: string
  /** Whether the visitor is the author, who may delete the post. Decided by the backend. */
  canEdit: boolean
  /** Whether the visitor may change the body: the author, or a co-editor of a linked circle. Decided by the backend. */
  canEditBody: boolean
  /** Whether the visitor may change the title, slug, hashtags and status: the author, or a Captain of a linked circle. */
  canManage: boolean
  /** The co-editing setting of the post's only circle link; absent unless the post is linked to exactly one circle. */
  allowCoedit?: boolean
  /** The slug of the post's only circle; absent unless the post is linked to exactly one circle. */
  circleSlug?: string
  /** The author's nick name as kept with the post when it was saved; null when there is none. */
  author: string | null
  /** The id of this post in the visitor's bookmarks; null when it is not bookmarked, and for a visitor who is not signed in. */
  bookmarkId: number | null
  /** The number of saves of the post; send it back as `PostInput.version` when saving. */
  version: number
  /** Where the last save came from; null for a post saved before it was recorded. */
  modifiedSource: PostSource | null
  /** The integrations connected to the post, in the order the backend has them; absent unless the visitor may change the body. */
  integrations?: IntegrationType[]
}

/**
 * The hash tags of the stored text, by the rule the backend follows too (HashTagTokens): the text is split by commas or whitespace,
 * the leading # of a token is dropped, and an empty token is dropped. A tag written again in another case is the same tag and is kept
 * once, with its first spelling.
 */
export function hashTagsOf(hashTags: string): string[] {
  const words = hashTags.split(/[,\s]+/).map((token) => token.replace(/^#+/, '')).filter((word) => word !== '')
  return words.filter((word, index) => words.findIndex((other) => other.toLowerCase() === word.toLowerCase()) === index)
}

/** The text a writer typed as hash tags (`#a, #b c`) in the stored form: tags without #, trimmed, joined by commas. */
export function hashTagsText(typed: string): string {
  return typed
    .split(',')
    .map((tag) => tag.trim().replace(/^#+\s*/, ''))
    .filter((tag) => tag !== '')
    .join(',')
}

/** The hash tags of a saved post as the writer types them: each with a # prefix, separated by a comma and a space. */
export function typedHashTags(hashTags: string): string {
  return hashTagsOf(hashTags).map((tag) => `#${tag}`).join(', ')
}

/** Narrows a raw query string value to a known query type, falling back to the spec default. */
export function postQueryTypeOf(value: string | null): PostQueryType {
  return Object.values(PostQueryType).find((type) => type === value) ?? DEFAULT_POST_QUERY_TYPE
}

/**
 * The slug readers see. WordPress stores non-ASCII slugs lowercase percent-encoded, so the spec says to decode once.
 * A malformed escape is kept as stored.
 */
export function readerSlug(storedSlug: string): string {
  try {
    return decodeURIComponent(storedSlug)
  } catch {
    return storedSlug
  }
}

/** The tag for a status that is not public: 초안 for a draft, 비공개 for a private post. Nothing for a published one. */
export function statusLabelOf(status: PostStatus): string | null {
  switch (status) {
    case PostStatus.DRAFT:
      return '초안'
    case PostStatus.PRIVATE:
      return '비공개'
    case PostStatus.PUBLISH:
      return null
  }
}

/** The calendar day of a local `yyyy-MM-ddTHH:mm:ss` time from the spec, as `yyyy-MM-dd`. */
export function dayOf(localDateTime: string): string {
  return localDateTime.slice(0, 'yyyy-MM-dd'.length)
}

/** The day of a local time from the spec as the date line under a post's title shows it: `MM-dd` within this year, else `yyyy-MM-dd`. */
export function shortDayOf(localDateTime: string, now: Date = new Date()): string {
  const day = dayOf(localDateTime)
  return day.startsWith(`${now.getFullYear()}-`) ? day.slice('yyyy-'.length) : day
}

/** The types readers can like once published: posts and templates, never pages (see likePost in be/apispec.yaml). */
const LIKABLE_TYPES: readonly PostType[] = [PostType.POST, PostType.TEMPLATE]

/** The types that have a share page once published: posts and pages, never templates (see shareOfPost in be/apispec.yaml). */
const SHAREABLE_TYPES: readonly PostType[] = [PostType.POST, PostType.PAGE]

/** Whether a post with this status may be liked by whoever may read it: anything but a draft (#134). */
export function isLikableStatus(status: PostStatus): boolean {
  return status !== PostStatus.DRAFT
}

/** Whether readers can like the post: a post or template that is not a draft, never a page. */
export function isLikable(post: PostBody): boolean {
  return isLikableStatus(post.status) && LIKABLE_TYPES.includes(post.type)
}

/** Whether the post has a share page, and so share buttons: a published post or page, never a template. */
export function isShareable(post: PostBody): boolean {
  return post.status === PostStatus.PUBLISH && SHAREABLE_TYPES.includes(post.type)
}

/** The date readers see for a post: when it was first published, or when it was created if it never was. */
export function shownDateOf(post: { date: string; published: string | null }): string {
  return post.published ?? post.date
}

/**
 * Whether the content comes from the classic editor. Classic content has no block comments and separates paragraphs
 * with blank lines instead of <p> tags, which WordPress itself turns into paragraphs only when rendering (wpautop).
 */
export function isClassicContent(content: string): boolean {
  return !content.includes('<!-- wp:')
}

/** Mirrors `PostInput` in be/apispec.yaml. The slug is as readers see it, which for the allowed characters is the stored form. */
export interface PostInput {
  title: string
  slug: string
  content: string
  /** Optional: publish makes the post public. Left out, a new post is a draft and an updated one keeps its status. */
  status?: SettablePostStatus
  /** Optional: comma separated, without the # prefix; an empty string removes the tags, left out keeps them. See hashTagsText. */
  hashTags?: string
  /** Optional: slugs of images the edit replaced; once the post is saved, the content ones nothing shows any more are deleted. */
  replacedMedia?: string[]
  /** Optional, only for creating a post: the circle it is created in; left out for a post of no circle. */
  circleSlug?: string
  /** The `PostBody.version` the editor read; required to update a post (`PostUpdate` in be/apispec.yaml), ignored to create one. */
  version?: number
  /** Optional: the integrations of the post, sent only when the author changed them or the post is new; left out keeps them. */
  integrations?: IntegrationType[]
}

/** The most slugs one save may send in `replacedMedia`. Mirrors its `maxItems` in be/apispec.yaml. */
export const REPLACED_MEDIA_MAX = 100

/**
 * The longest title, in characters (Unicode code points). Mirrors `maxLength` of `PostInput.title` in be/apispec.yaml.
 * It is shown to the writer but not enforced here: the backend answers 400 for a longer title.
 */
export const POST_TITLE_MAX_LENGTH = 130

/** The longest hash tag text, commas included. Mirrors `maxLength` of `PostInput.hashTags` in be/apispec.yaml; enforced by the backend. */
export const POST_HASH_TAGS_MAX_LENGTH = 200

/** The longest slug. Mirrors `maxLength` of `PostInput.slug` in be/apispec.yaml; shown, not enforced, like the title's. */
export const POST_SLUG_MAX_LENGTH = 200

/**
 * Whether a post can be sent: a title with a visible character and a slug made of allowed characters. A slug the post
 * already has (`savedSlug`) passes as it is, as the backend keeps it on update; rows migrated from WordPress often
 * have an underscore or Korean in it.
 */
export function isSavable(input: PostInput, savedSlug: string): boolean {
  return input.title.trim() !== '' && input.slug !== '' && (cleanSlug(input.slug) === input.slug || input.slug === savedSlug)
}

/** Whether the post being written differs from what was last saved (nothing saved yet counts as an empty post). */
export function isUnsaved(input: PostInput, saved: PostInput): boolean {
  return input.title !== saved.title || input.slug !== saved.slug || input.content.trim() !== saved.content.trim() ||
    (input.hashTags ?? '') !== (saved.hashTags ?? '') ||
    !sameIntegrations(input.integrations ?? [], saved.integrations ?? [])
}

/** The post before anything is written or saved. */
/** What a new post starts with when it is written for something else, such as the review of a book: its title and slug. */
export interface PostStarter {
  title: string
  slug: string
}

export const EMPTY_POST: PostInput = { title: '', slug: '', content: '', hashTags: '' }

/** The rights of the visitor over the post being edited: whether the fields may change, and whether it may be deleted. */
export interface EditRights {
  canManage: boolean
  canRemove: boolean
}

/** The rights of the author, who may change every field and delete the post; for a new post, a template or a page. */
export const FULL_EDIT_RIGHTS: EditRights = { canManage: true, canRemove: true }
