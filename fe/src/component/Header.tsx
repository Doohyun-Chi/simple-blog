import type { LoginFailure } from '../model/Identity.ts'
import type { MenuItem } from '../model/Menu.ts'
import type { CurrentPage } from '../model/menuCurrent.ts'
import { SearchNavigation } from './SearchNavigation.tsx'
import { SiteName } from './SiteName.tsx'
import './Header.css'

interface HeaderProps {
  /** The header menu, as it is shown now: the built-in one until the answer comes. */
  menus: MenuItem[]
  /** Where the site name leads: the selected circle's main page, else home (#149). */
  homeHref: string
  /** The page shown, so the entry leading to it is marked. */
  current: CurrentPage
  /** The query of the search being shown, kept in the search box; empty when not on a search. */
  currentQuery: string
  /** Why the last sign-in ended without a session, shown next to the menu; null when there is none. */
  loginFailure: LoginFailure | null
}

/** The header, in one row: the site name on the left, the search and the menu on the right (fe/DESIGN.md, Header). */
export function Header({ menus, homeHref, current, currentQuery, loginFailure }: HeaderProps) {
  return (
    <header className="header">
      <SiteName href={homeHref} />
      <SearchNavigation menus={menus} current={current} currentQuery={currentQuery} loginFailure={loginFailure} />
    </header>
  )
}
