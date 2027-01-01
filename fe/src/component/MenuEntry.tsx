import type { ReactNode } from 'react'
import { type MenuItem, MenuType } from '../model/Menu.ts'
import { isCurrentItem, type CurrentPage, menuHrefOf } from '../model/menuCurrent.ts'
import { PostType } from '../model/Post.ts'
import { contentPath } from '../model/routePath.ts'
import { MenuCollection } from './MenuCollection.tsx'
import { MenuLink } from './MenuLink.tsx'
import { MenuLogin } from './MenuLogin.tsx'

export interface MenuEntryProps {
  item: MenuItem
  /** The page shown, for marking the entry when it leads there. */
  page: CurrentPage
  /** Whether the entry is a top-level one shown beside the search on a phone. */
  always?: boolean
  /** Called when the entry is chosen, so the collection or layer that holds it can close. */
  onChoose?: () => void
}

/** How each kind of menu entry is drawn. The mapped type makes sure every kind has one. */
const MENU_VIEWS: { [T in MenuType]: (props: MenuEntryProps) => ReactNode } = {
  [MenuType.URI]: ({ item, page, always = false, onChoose }) => (
    <MenuLink icon={item.icon} label={item.label} href={menuHrefOf(item, page)} current={isCurrentItem(item, page)} always={always}
      onChoose={onChoose} />
  ),
  [MenuType.SLUG]: ({ item, page, always = false, onChoose }) => (
    <MenuLink icon={item.icon} label={item.label} href={contentPath(PostType.POST, item.slug ?? '')} current={isCurrentItem(item, page)}
      always={always} onChoose={onChoose} />
  ),
  [MenuType.COLLECTION]: (props) => <MenuCollection {...props} />,
  [MenuType.LOGIN]: ({ item }) => <MenuLogin icon={item.icon} label={item.label} />,
}

/** One entry of the header menu, drawn by its kind (fe/DESIGN.md, Menu). */
export function MenuEntry(props: MenuEntryProps) {
  return MENU_VIEWS[props.item.type](props)
}
