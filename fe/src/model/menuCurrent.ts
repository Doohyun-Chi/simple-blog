import { type MenuItem, MenuType } from './Menu.ts'

/** The page being shown, for marking the menu entries that lead to it: its path and the slug of the post, or null for none. */
export interface CurrentPage {
  path: string
  slug: string | null
}

/** Each kind's test for whether an entry leads to the page shown. A collection leads there when one of its entries does. */
const LEADS_TO_PAGE: { [T in MenuType]: (item: MenuItem, page: CurrentPage) => boolean } = {
  [MenuType.URI]: (item, page) => item.uri === page.path,
  [MenuType.SLUG]: (item, page) => item.slug === page.slug,
  [MenuType.COLLECTION]: (item, page) => (item.collection ?? []).some((entry) => isCurrentItem(entry, page)),
  [MenuType.LOGIN]: () => false,
}

/** Whether the menu entry leads to the page shown, so it is marked as the current one (fe/DESIGN.md, D-21). */
export function isCurrentItem(item: MenuItem, page: CurrentPage): boolean {
  return LEADS_TO_PAGE[item.type](item, page)
}
