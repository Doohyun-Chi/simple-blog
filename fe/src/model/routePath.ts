import { HOME_TAB_PARAM, HomeTab } from './HomeTab.ts'
import { DEFAULT_POST_QUERY_TYPE, type PostQueryType, type PostStarter, type PostType } from './Post.ts'
import { CircleTab } from './Circle.ts'

/** The list of all posts, linked as `전체 목록` from the info area. */
export const LIST_PATH = '/posts'

/** The area for writing a new post, linked as `새로운 생각` from the info area. */
export const WRITE_PATH = '/write'

/** The bookshelf, linked as `서재` from the navigation. */
export const BOOKS_PATH = '/books'

/** The personalization page of the signed-in user, linked from the email in the navigation. */
export const USER_PATH = '/user'

/** The management page of the signed-in user's bookmarks, linked as `책갈피` from the navigation. */
export const BOOKMARK_PATH = '/bookmark'

/** The message inbox, linked as `메시지 함` from the Profile entries of the menu; /user/messages/{id} opens one message. */
export const MESSAGES_PATH = '/user/messages'

/** The tag cloud, linked as `태그` from the navigation. */
export const TAGS_PATH = '/tags'

/** The circle list and the creation form, linked from the navigation. */
export const CIRCLE_PATH = '/circle'

/** The page a visitor reaches from an invitation mail: /circle/gate?token=...; it accepts the invitation. */
export const CIRCLE_GATE_PATH = '/circle/gate'

/** The path suffix of each circle tab; the main page has none, and the general tab is the settings screen. */
export const CIRCLE_TAB_SUFFIX: Record<CircleTab, string> = {
	[CircleTab.MAIN]: '',
	[CircleTab.GENERAL]: '/settings',
	[CircleTab.MEMBERS]: '/members',
	[CircleTab.POSTS]: '/posts',
	[CircleTab.AUDIT]: '/audit',
}

/** Builds the URL path for writing a new post, starting from a title and slug when given. */
export function writePath(starter?: PostStarter): string {
  return starter === undefined ? WRITE_PATH : `${WRITE_PATH}?${new URLSearchParams({ title: starter.title, slug: starter.slug })}`
}

/** Builds the URL path for writing a new post whose publish target starts as the circle with this slug. */
export function writeInCirclePath(circleSlug: string): string {
  return `${WRITE_PATH}?${new URLSearchParams({ circle: circleSlug })}`
}

/** Builds the URL path for writing a new post that starts from the template with this slug. */
export function writeFromTemplatePath(templateSlug: string): string {
  return `${WRITE_PATH}?${new URLSearchParams({ template: templateSlug })}`
}

/** Builds the URL path for a piece of content, encoding the slug so non-ASCII slugs stay valid. */
export function contentPath(type: PostType, slug: string): string {
  return `/${type}/${encodeURIComponent(slug)}`
}

/** Builds the URL path of a circle, encoding its slug. */
export function circlePathOf(slug: string): string {
  return `${CIRCLE_PATH}/${encodeURIComponent(slug)}`
}

/** Builds the URL path of one tab of a circle: its general screen, or its membership. */
export function circleTabPathOf(slug: string, tab: CircleTab): string {
  return `${circlePathOf(slug)}${CIRCLE_TAB_SUFFIX[tab]}`
}

/** Builds the URL path of a circle's main page showing this tab: the highlights, the default, are left out, the recent posts are `?tab=recent`. */
export function circleMainTabPath(slug: string, tab: HomeTab): string {
  return tab === HomeTab.RECENT ? `${circlePathOf(slug)}?${HOME_TAB_PARAM}=${HomeTab.RECENT}` : circlePathOf(slug)
}

/** Builds the URL path for revising a post, encoding the slug like contentPath. */
export function editPath(slug: string): string {
  return `/edit/${encodeURIComponent(slug)}`
}

/** Builds the URL path of the message inbox: the message open (by id) and the unread filter, which is `?unread=true` when on. */
export function messagesPathOf(place: { id: number | null; unread: boolean }): string {
  const path = place.id === null ? MESSAGES_PATH : `${MESSAGES_PATH}/${place.id}`
  return place.unread ? `${path}?unread=true` : path
}

/** Builds the URL path for a post search. The default query type is left out to keep the URL short. */
export function searchPath(query: string, queryType: PostQueryType = DEFAULT_POST_QUERY_TYPE): string {
  const params = new URLSearchParams({ query })
  if (queryType !== DEFAULT_POST_QUERY_TYPE) {
    params.set('queryType', queryType)
  }
  return `/search?${params}`
}
