import { type MenuItem, MenuType } from './Menu.ts'
import { MESSAGES_PATH, WRITE_PATH, writeInCirclePath } from './routePath.ts'

/**
 * The page being shown, for marking the menu entries that lead to it: its path, the slug of the post, or null for none, and the slug of
 * the circle whose main page it is, or null for none.
 */
export interface CurrentPage {
  path: string
  slug: string | null
  mainCircle: string | null
}

/** Each kind's test for whether an entry leads to the page shown. A collection leads there when one of its entries does. */
const LEADS_TO_PAGE: { [T in MenuType]: (item: MenuItem, page: CurrentPage) => boolean } = {
  [MenuType.URI]: (item, page) => item.uri === menuPathOf(page.path),
  [MenuType.SLUG]: (item, page) => item.slug === page.slug,
  [MenuType.COLLECTION]: (item, page) => (item.collection ?? []).some((entry) => isCurrentItem(entry, page)),
  [MenuType.LOGIN]: () => false,
}

/** The path a menu entry marks for a page: one message of the inbox is marked as the inbox itself. */
function menuPathOf(path: string): string {
  return path.replace(new RegExp(`^(${MESSAGES_PATH})/[^/]+/?$`), '$1')
}

/**
 * The address a menu entry of a URI leads to. On a circle's main page the write entry starts a post in that circle (#138); anywhere
 * else it is the entry's own uri.
 */
export function menuHrefOf(item: MenuItem, page: CurrentPage): string {
  if (item.uri === WRITE_PATH && page.mainCircle !== null) {
    return writeInCirclePath(page.mainCircle)
  }
  return item.uri ?? ''
}

/** Whether the menu entry leads to the page shown, so it is marked as the current one (fe/DESIGN.md, D-21). */
export function isCurrentItem(item: MenuItem, page: CurrentPage): boolean {
  return LEADS_TO_PAGE[item.type](item, page)
}
