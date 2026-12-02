/** The two lists of the front page: `?tab=recent` opens the recent posts; without a tab the highlights open. */
export const HomeTab = { HIGHLIGHTS: 'highlights', RECENT: 'recent' } as const
export type HomeTab = (typeof HomeTab)[keyof typeof HomeTab]

/** The query parameter of the front page that names its tab. */
export const HOME_TAB_PARAM = 'tab'

/** The tab a `tab` parameter names; the highlights for anything else, or none. */
export function homeTabOf(value: string | null): HomeTab {
  return value === HomeTab.RECENT ? HomeTab.RECENT : HomeTab.HIGHLIGHTS
}

/** The URL path of the front page showing this tab; the default tab is left out to keep `/` short. */
export function homeTabPath(tab: HomeTab): string {
  return tab === HomeTab.RECENT ? `/?${HOME_TAB_PARAM}=${HomeTab.RECENT}` : '/'
}
