import { TextInput } from 'design-system'
import { type FormEvent } from 'react'
import type { LoginFailure } from '../model/Identity.ts'
import { isAlwaysItem, type MenuItem } from '../model/Menu.ts'
import type { CurrentPage } from '../model/menuCurrent.ts'
import { searchPath } from '../model/routePath.ts'
import { MenuEntry } from './MenuEntry.tsx'
import { MenuMore } from './MenuMore.tsx'
import './SearchNavigation.css'

interface SearchNavigationProps {
  menus: MenuItem[]
  current: CurrentPage
  currentQuery: string
  loginFailure: LoginFailure | null
}

const LOGIN_FAILURE_MESSAGES: Record<LoginFailure, string> = {
  failed: '로그인하지 못했습니다.',
  unauthorized: '허용되지 않은 사용자입니다. (Unauthorized user)',
}

/** Pressing Enter searches posts by keyword. A blank input sends nothing, as the spec requires. */
function submitSearch(event: FormEvent<HTMLFormElement>) {
  event.preventDefault()
  const query = new FormData(event.currentTarget).get('query')?.toString() ?? ''
  if (query.trim() !== '') {
    window.location.assign(searchPath(query))
  }
}

/**
 * The search box, then the menu: the entries that are always shown (on a phone, beside the search) and the rest (in the menu layer
 * on a phone). The menu is drawn from the server's answer, see fe/DESIGN.md, Menu.
 */
export function SearchNavigation({ menus, current, currentQuery, loginFailure }: SearchNavigationProps) {
  const alwaysItems = menus.filter(isAlwaysItem)
  const otherItems = menus.filter((item) => !isAlwaysItem(item))
  return (
    <nav className="search-nav" aria-label="Site">
      <form className="search-nav-form" role="search" onSubmit={submitSearch}>
        <TextInput size="sm" className="search-nav-input" type="search" name="query" defaultValue={currentQuery} placeholder="Search"
          aria-label="Search" />
      </form>
      {alwaysItems.map((item) => (
        <MenuEntry key={`${item.icon}:${item.label}`} item={item} page={current} always />
      ))}
      <MenuMore items={otherItems} page={current} />
      {loginFailure !== null && <span className="search-nav-notice" role="alert">{LOGIN_FAILURE_MESSAGES[loginFailure]}</span>}
    </nav>
  )
}
