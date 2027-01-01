import { PostType, readerSlug } from './Post.ts'
import { routeOf } from './route.ts'
import { contentPath } from './routePath.ts'

/** Where a link of the editor points: a post of this blog, a heading of the same body, or a page elsewhere. */
export const LinkTarget = { INTERNAL: 'internal', HEADING: 'heading', EXTERNAL: 'external' } as const
export type LinkTarget = (typeof LinkTarget)[keyof typeof LinkTarget]

/** A post a link points to. `title` is null for a link that was already in the body, as only its slug is known. */
export interface LinkedPost {
  slug: string
  title: string | null
}

/** A URL that names its scheme, such as `https:` or `mailto:`. */
const SCHEMED_URL = /^[a-z][a-z0-9+.-]*:/i

/** The link of a post of this blog: its path, relative to the site, with the slug as readers see it. */
export function postLinkUrl(storedSlug: string): string {
  return contentPath(PostType.POST, readerSlug(storedSlug))
}

/** The post a link points to when it is a path of a post of this blog, else null. */
export function linkedPostOf(url: string): LinkedPost | null {
  const route = url.startsWith('/') ? routeOf(url) : null
  return route?.kind === 'content' && route.type === PostType.POST ? { slug: route.slug, title: null } : null
}

/** Which kind of link the editor starts with: an empty link or one to a post of this blog is internal. */
export function linkTargetOf(url: string): LinkTarget {
  if (headingOfLink(url) !== null) {
    return LinkTarget.HEADING
  }
  return url === '' || linkedPostOf(url) !== null ? LinkTarget.INTERNAL : LinkTarget.EXTERNAL
}

/** The link to a heading of the same body: its text after `#`, encoded so it holds in a Markdown link. */
export function headingLinkUrl(text: string): string {
  return `#${encodeURIComponent(text)}`
}

/** The text of the heading a link points to when it is a link to one else null. */
export function headingOfLink(url: string): string | null {
  if (!url.startsWith('#') || url.length === 1) {
    return null
  }
  try {
    return decodeURIComponent(url.slice(1))
  } catch {
    return null
  }
}

/** The URL of a typed external link: trimmed, with `https://` added when no scheme is given; '' when nothing is typed. */
export function externalUrlOf(typed: string): string {
  const url = typed.trim()
  return url === '' || SCHEMED_URL.test(url) ? url : `https://${url}`
}
