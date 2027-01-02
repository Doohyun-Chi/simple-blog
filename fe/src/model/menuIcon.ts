import {
  IconBookmarks,
  IconBooks,
  IconBriefcase,
  IconEdit,
  IconFilePlus,
  IconInbox,
  IconList,
  IconLogin,
  IconSettings,
  IconSitemap,
  IconTags,
  IconUser,
  IconUsers,
  type TablerIcon,
} from '@tabler/icons-react'

/** The Tabler component of each `icon` name of the menu (fe/DESIGN.md, 메뉴 아이콘). A name that is not listed has no icon. */
const MENU_ICONS = new Map<string, TablerIcon>([
  ['file-plus', IconFilePlus],
  ['tags', IconTags],
  ['bookmarks', IconBookmarks],
  ['books', IconBooks],
  ['list', IconList],
  ['edit', IconEdit],
  ['sitemap', IconSitemap],
  ['user', IconUser],
  ['users', IconUsers],
  ['briefcase', IconBriefcase],
  ['settings', IconSettings],
  ['login', IconLogin],
  ['inbox', IconInbox],
])

/** The icon component for a menu `icon` name, or undefined when the name is unknown. */
export function menuIconOf(name: string): TablerIcon | undefined {
  return MENU_ICONS.get(name)
}
