import { CircleTab } from './Circle.ts'
import type { Route } from './route.ts'

/** Whether the scrollbar of the reading area sits at the window edge: on pages without the info area, except the editor. */
export function scrollsAtEdgeOf(route: Route): boolean {
  return !hasAside(route) && !isEditorRoute(route)
}

/** Whether the route is the editor, writing a new post or revising one: it takes the whole content area, with no info area. */
export function isEditorRoute(route: Route): boolean {
  return route.kind === 'write' || route.kind === 'edit'
}

/** The routes that take the whole width: no info area beside them. */
const FULL_WIDTH_KINDS: ReadonlySet<Route['kind']> = new Set([
  'books', 'user', 'messages', 'bookmark', 'circles', 'circle', 'circleGate', 'architecture',
])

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

/** Whether the info area shows its ad: beside the home post, a post or page being read, and a circle's main page. */
export function showsAsideAd(route: Route): boolean {
  return route.kind === 'home' || route.kind === 'content' || isCircleMainRoute(route)
}

/** Whether the side column left of the reading area shows its ad: on home and the list of posts, never where a post is read. */
export function showsSideAd(route: Route): boolean {
  return route.kind === 'home' || route.kind === 'list'
}
