import { HOME_TAB_PARAM, HomeTab, homeTabOf } from './HomeTab.ts'
import { DEFAULT_POST_QUERY_TYPE, type PostQueryType, postQueryTypeOf, type PostStarter, PostType } from './Post.ts'
import { CircleTab } from './Circle.ts'
import type { SessionState } from './Identity.ts'
import { ArchitectureTab } from './Decision.ts'

export type Route =
  | { kind: 'home'; tab: HomeTab }
  | { kind: 'content'; type: PostType; slug: string }
  | { kind: 'list' }
  | { kind: 'write'; starter: PostStarter | null; template: string | null; circle: string | null }
  | { kind: 'books' }
  | { kind: 'user' }
  | { kind: 'bookmark' }
  | { kind: 'tags' }
  | { kind: 'circles' }
  | { kind: 'circle'; slug: string; tab: CircleTab; mainTab: HomeTab }
  | { kind: 'circleGate' }
  | { kind: 'edit'; slug: string }
  | { kind: 'comment'; key: string }
  | { kind: 'architecture'; slug: string; tab: ArchitectureTab }
  | { kind: 'search'; queryType: PostQueryType; query: string }
  | { kind: 'notFound'; path: string }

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

/** The tag cloud, linked as `태그` from the navigation. */
export const TAGS_PATH = '/tags'

/** The circle list and the creation form, linked from the navigation. */
export const CIRCLE_PATH = '/circle'

/** The page a visitor reaches from an invitation mail: /circle/gate?token=...; it accepts the invitation. */
export const CIRCLE_GATE_PATH = '/circle/gate'

/** Matches /edit/{slug}: the area for revising an existing post, linked as `편집하기` from the post. */
const EDIT_PATH = /^\/edit\/([^/]+)\/?$/
const COMMENT_LINK_PATH = /^\/comment\/([^/]+)\/?$/

/** Matches /post/{slug}/architecture: the ADR screen of a post with the ARCHITECTURE integration. */
const ARCHITECTURE_PATH = /^\/post\/([^/]+)\/architecture\/?$/

/** The tab of the ADR screen: `?tab=worklog` opens Worklog, anything else the ADR tab. */
function architectureTabOf(search: string): ArchitectureTab {
  return new URLSearchParams(search).get('tab') === ArchitectureTab.WORKLOG ? ArchitectureTab.WORKLOG : ArchitectureTab.ADR
}

/** Matches /circle/{slug} (the main page), /circle/{slug}/settings, /members, /posts and /audit, with an optional trailing slash. */
const CIRCLE_SLUG_PATH = /^\/circle\/([^/]+)(\/settings|\/members|\/posts|\/audit)?\/?$/

/** The path suffix of each circle tab; the main page has none, and the general tab is the settings screen. */
const CIRCLE_TAB_SUFFIX: Record<CircleTab, string> = {
	[CircleTab.MAIN]: '',
	[CircleTab.GENERAL]: '/settings',
	[CircleTab.MEMBERS]: '/members',
	[CircleTab.POSTS]: '/posts',
	[CircleTab.AUDIT]: '/audit',
}

/** The tab of a circle path by its suffix; no suffix is the main page. */
function circleTabOf(suffix: string | undefined): CircleTab {
	return suffix === undefined ? CircleTab.MAIN : TAB_BY_SUFFIX[suffix]
}
const TAB_BY_SUFFIX = Object.fromEntries(
	Object.entries(CIRCLE_TAB_SUFFIX).map(([tab, suffix]) => [suffix, tab]),
) as Record<string, CircleTab>

/** Post search results: /search?query={query}&queryType={queryType}. The parameter names follow be/apispec.yaml. */
const SEARCH_PATH = /^\/search\/?$/

/** Matches /page/{slug}, /post/{slug} and /template/{slug}, with an optional trailing slash. A slug is a single path segment. */
const CONTENT_PATH = new RegExp(`^/(${Object.values(PostType).join('|')})/([^/]+)/?$`)
const TYPE_INDEX = 1
const SLUG_INDEX = 2

/** Reads one kind of route from a URL path and its query string, or null when the path is not of that kind. */
type RouteMatcher = (pathname: string, search: string) => Route | null

/** The path without one trailing slash, so `/posts/` reads like `/posts`. */
function trimmedPath(pathname: string): string {
  return pathname.replace(/\/$/, '')
}

/** The front page, with the tab `?tab=` names. */
function homeRoute(pathname: string, search: string): Route | null {
  const tab = homeTabOf(new URLSearchParams(search).get(HOME_TAB_PARAM))
  return pathname === '' || pathname === '/' ? { kind: 'home', tab } : null
}

/** A route at a fixed path, with or without a trailing slash. */
function fixedRoute(path: string, kind: 'list' | 'books' | 'user' | 'bookmark' | 'tags' | 'circles' | 'circleGate'): RouteMatcher {
  return (pathname) => (trimmedPath(pathname) === path ? { kind } : null)
}

/**
 * /write, optionally with ?title=...&slug=... for a post written for something else (both are needed to start from them), and
 * with ?template=... for a post started from that template.
 */
function writeRoute(pathname: string, search: string): Route | null {
  if (trimmedPath(pathname) !== WRITE_PATH) {
    return null
  }
  const params = new URLSearchParams(search)
  const title = params.get('title')
  const slug = params.get('slug')
  return {
    kind: 'write',
    starter: title !== null && slug !== null ? { title, slug } : null,
    template: params.get('template'),
    circle: params.get('circle'),
  }
}

function searchRoute(pathname: string, search: string): Route | null {
  return SEARCH_PATH.test(pathname) ? searchRouteOf(new URLSearchParams(search)) : null
}

/**
 * A route whose path carries a slug: null when the pattern does not match, not found when it matches but the slug
 * cannot be decoded, else the route `toRoute` makes of the match and the decoded slug.
 */
function slugRoute(pattern: RegExp, slugIndex: number, toRoute: (match: RegExpExecArray, slug: string, search: string) => Route): RouteMatcher {
  return (pathname, search) => {
    const match = pattern.exec(pathname)
    if (!match) {
      return null
    }
    const slug = decodedSlug(match[slugIndex])
    return slug === null ? { kind: 'notFound', path: pathname } : toRoute(match, slug, search)
  }
}

/** The kinds of route in the order they are tried: the first that matches wins. */
const ROUTE_MATCHERS: RouteMatcher[] = [
  homeRoute,
  fixedRoute(LIST_PATH, 'list'),
  writeRoute,
  fixedRoute(BOOKS_PATH, 'books'),
  fixedRoute(USER_PATH, 'user'),
  fixedRoute(BOOKMARK_PATH, 'bookmark'),
  fixedRoute(TAGS_PATH, 'tags'),
  fixedRoute(CIRCLE_PATH, 'circles'),
  fixedRoute(CIRCLE_GATE_PATH, 'circleGate'),
  searchRoute,
  slugRoute(EDIT_PATH, 1, (_match, slug) => ({ kind: 'edit', slug })),
  slugRoute(COMMENT_LINK_PATH, 1, (_match, key) => ({ kind: 'comment', key })),
  slugRoute(ARCHITECTURE_PATH, 1, (_match, slug, search) => ({ kind: 'architecture', slug, tab: architectureTabOf(search) })),
  slugRoute(CIRCLE_SLUG_PATH, 1, (match, slug, search) => ({
    kind: 'circle',
    slug,
    tab: circleTabOf(match[2]),
    mainTab: homeTabOf(new URLSearchParams(search).get(HOME_TAB_PARAM)),
  })),
  slugRoute(CONTENT_PATH, SLUG_INDEX, (match, slug) => ({ kind: 'content', type: match[TYPE_INDEX] as PostType, slug })),
]

/** Resolves a URL path such as `/page/about`, with its query string such as `?query=kpi`, to the route it represents. */
export function routeOf(pathname: string, search: string = ''): Route {
  for (const matcher of ROUTE_MATCHERS) {
    const route = matcher(pathname, search)
    if (route !== null) {
      return route
    }
  }
  return { kind: 'notFound', path: pathname }
}

/** Whether the route is the editor, writing a new post or revising one: it takes the whole content area, with no info area. */
export function isEditorRoute(route: Route): boolean {
  return route.kind === 'write' || route.kind === 'edit'
}

/** The routes that take the whole width: no info area beside them. */
const FULL_WIDTH_KINDS: ReadonlySet<Route['kind']> = new Set(['books', 'user', 'bookmark', 'circles', 'circle', 'circleGate', 'architecture'])

/** Whether the route is the main page of a circle, the one circle screen with the info area beside it. */
export function isCircleMainRoute(route: Route): boolean {
  return route.kind === 'circle' && route.tab === CircleTab.MAIN
}

/**
 * Whether the info area is shown beside the content: not for the editor, the bookshelf, the bookmark page and the personalization
 * page, which take the whole width. A circle's main page has it; the circle's settings screens take the whole width.
 */
export function hasAside(route: Route): boolean {
  return !isEditorRoute(route) && (isCircleMainRoute(route) || !FULL_WIDTH_KINDS.has(route.kind))
}

/** Builds the URL path for writing a new post, starting from a title and slug when given. */
export function writePath(starter?: PostStarter): string {
  return starter === undefined ? WRITE_PATH : `${WRITE_PATH}?${new URLSearchParams({ title: starter.title, slug: starter.slug })}`
}

/**
 * The circle selected after a route (#149): a circle's screens select their circle, the front page clears the selection,
 * and every other route keeps the one it had.
 */
export function selectionAfter(route: Route, current: string | null): string | null {
  if (route.kind === 'circle') {
    return route.slug
  }
  return route.kind === 'home' ? null : current
}

/**
 * The selection a screen shows. An anonymous visitor has none outside the editor, which keeps its draft and its circle through
 * a sign-in again.
 */
export function selectionOf(route: Route, session: SessionState, stored: string | null): string | null {
  if (session.status === 'anonymous' && !isEditorRoute(route)) {
    return null
  }
  return selectionAfter(route, stored)
}

/** Builds the URL path for writing a new post whose publish target starts as the circle with this slug. */
export function writeInCirclePath(circleSlug: string): string {
  return `${WRITE_PATH}?${new URLSearchParams({ circle: circleSlug })}`
}

/** Builds the URL path for writing a new post that starts from the template with this slug. */
export function writeFromTemplatePath(templateSlug: string): string {
  return `${WRITE_PATH}?${new URLSearchParams({ template: templateSlug })}`
}

/** Whether the info area shows its ad: only beside the home post and a post or page being read. */
export function showsAsideAd(route: Route): boolean {
  return route.kind === 'home' || route.kind === 'content'
}

/** Whether the side column left of the reading area shows its ad: on home and the list of posts, never where a post is read. */
export function showsSideAd(route: Route): boolean {
  return route.kind === 'home' || route.kind === 'list'
}

/** The slug of the post or page being shown, or null when the route is not one (home, a list, or not found). */
export function currentContentSlug(route: Route): string | null {
  return route.kind === 'content' ? route.slug : null
}

/** Where to go back to from the personalization page: the page the visitor came from on this site, else home. */
export function returnPathOf(referrer: string, origin: string): string {
  if (!referrer.startsWith(`${origin}/`)) {
    return '/'
  }
  const path = referrer.slice(origin.length)
  return routeOf(path.split(/[?#]/)[0]).kind === 'user' ? '/' : path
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

/** Builds the URL path for a post search. The default query type is left out to keep the URL short. */
export function searchPath(query: string, queryType: PostQueryType = DEFAULT_POST_QUERY_TYPE): string {
  const params = new URLSearchParams({ query })
  if (queryType !== DEFAULT_POST_QUERY_TYPE) {
    params.set('queryType', queryType)
  }
  return `/search?${params}`
}

/** The query being searched, or an empty string when the route is not a search. */
export function currentQuery(route: Route): string {
  return route.kind === 'search' ? route.query : ''
}

/** A search with a blank query has nothing to show, so it falls back to home, as the spec forbids sending it. */
function searchRouteOf(params: URLSearchParams): Route {
  const query = params.get('query') ?? ''
  if (query.trim() === '') {
    return { kind: 'home', tab: HomeTab.HIGHLIGHTS }
  }
  return { kind: 'search', queryType: postQueryTypeOf(params.get('queryType')), query }
}

/** Undoes the URL encoding from contentPath, so the slug matches the stored value. A malformed escape yields null. */
function decodedSlug(rawSlug: string): string | null {
  try {
    return decodeURIComponent(rawSlug)
  } catch {
    return null
  }
}
