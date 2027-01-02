import { HOME_TAB_PARAM, HomeTab, homeTabOf } from './HomeTab.ts'
import { type PostQueryType, postQueryTypeOf, type PostStarter, PostType } from './Post.ts'
import { CircleTab } from './Circle.ts'
import { ArchitectureTab } from './Decision.ts'
import {
  BOOKMARK_PATH, BOOKS_PATH, CIRCLE_GATE_PATH, CIRCLE_PATH, CIRCLE_TAB_SUFFIX, LIST_PATH, MESSAGES_PATH, TAGS_PATH, USER_PATH, WRITE_PATH,
} from './routePath.ts'

export type Route =
  | { kind: 'home'; tab: HomeTab }
  | { kind: 'content'; type: PostType; slug: string }
  | { kind: 'list' }
  | { kind: 'write'; starter: PostStarter | null; template: string | null; circle: string | null }
  | { kind: 'books' }
  | { kind: 'user' }
  | { kind: 'messages'; messageId: number | null; unread: boolean }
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

/** Matches /edit/{slug}: the area for revising an existing post, linked as `편집하기` from the post. */
const EDIT_PATH = /^\/edit\/([^/]+)\/?$/
const COMMENT_LINK_PATH = /^\/comment\/([^/]+)\/?$/

/** Matches /post/{slug}/architecture: the ADR screen of a post with the ARCHITECTURE integration. */
const ARCHITECTURE_PATH = /^\/post\/([^/]+)\/architecture\/?$/

/** The tab of the ADR screen: `?tab=worklog` opens Worklog, anything else the ADR tab. */
function architectureTabOf(search: string): ArchitectureTab {
  return new URLSearchParams(search).get('tab') === ArchitectureTab.WORKLOG ? ArchitectureTab.WORKLOG : ArchitectureTab.ADR
}

/** Matches /user/messages, with an optional message id (/user/messages/{id}) and an optional trailing slash. */
const MESSAGES_ID_PATH = new RegExp(`^${MESSAGES_PATH}(?:/([^/]+))?/?$`)

/** The message inbox route: the id of the message open (null for the list) and whether only unread messages are listed. */
function messagesRoute(pathname: string, search: string): Route | null {
  const match = MESSAGES_ID_PATH.exec(pathname)
  if (!match) {
    return null
  }
  const id = match[1] !== undefined && /^\d+$/.test(match[1]) ? Number(match[1]) : null
  return { kind: 'messages', messageId: id, unread: new URLSearchParams(search).get('unread') === 'true' }
}

/** Matches /circle/{slug} (the main page), /circle/{slug}/settings, /members, /posts and /audit, with an optional trailing slash. */
const CIRCLE_SLUG_PATH = /^\/circle\/([^/]+)(\/settings|\/members|\/posts|\/audit)?\/?$/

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
  messagesRoute,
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
