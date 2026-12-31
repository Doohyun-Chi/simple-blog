import { useState } from 'react'
import { HomeTab, homeTabPath } from './HomeTab.ts'

/**
 * The tab of the front page, or of a circle's main page, which starts as the URL says. Choosing one rewrites the URL in place, so the
 * back button is not filled; `pathOf` gives the URL of each tab.
 */
export function useHomeTab(initial: HomeTab, pathOf: (tab: HomeTab) => string = homeTabPath) {
  const [tab, updateTab] = useState<HomeTab>(initial)
  function choose(next: HomeTab) {
    window.history.replaceState(window.history.state, '', pathOf(next))
    updateTab(next)
  }
  return { tab, choose }
}
