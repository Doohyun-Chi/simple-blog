import { type MenuItem, MenuType } from './Menu.ts'

/**
 * The anonymous menu built into the app (fe/DESIGN.md, 내장 Anonymous 메뉴). It is the same as the answer of `listOfMenus` to a
 * visitor without a session, and it is shown until that answer comes, and again when the request fails.
 */
export const BUILTIN_MENUS: MenuItem[] = [
  { icon: 'login', label: '로그인', type: MenuType.LOGIN, always: true },
  { icon: 'tags', label: '태그', type: MenuType.URI, uri: '/tags' },
  { icon: 'bookmarks', label: 'Bookmarks', type: MenuType.URI, uri: '/bookmark' },
  { icon: 'books', label: 'Books', type: MenuType.URI, uri: '/books' },
  {
    icon: 'list',
    label: 'How-To',
    type: MenuType.COLLECTION,
    collection: [
      { icon: 'edit', label: 'Writing', type: MenuType.SLUG, slug: 'how-to-use-for-your-effectiveness' },
      { icon: 'sitemap', label: 'Architecture', type: MenuType.SLUG, slug: 'architecture-oriented-dev-with-ai-agents' },
      { icon: 'users', label: 'Circle and Collaboration', type: MenuType.SLUG, slug: 'how-to-use-circle-for-collaboration' },
    ],
  },
  {
    icon: 'user',
    label: 'Profile',
    type: MenuType.COLLECTION,
    collection: [
      { icon: 'user', label: 'About', type: MenuType.SLUG, slug: 'about' },
      { icon: 'briefcase', label: 'Career', type: MenuType.SLUG, slug: 'my-working-places' },
      { icon: 'login', label: '로그인', type: MenuType.LOGIN },
    ],
  },
]
