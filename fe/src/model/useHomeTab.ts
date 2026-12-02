import { useState } from 'react'
import { HomeTab, homeTabPath } from './HomeTab.ts'

/** The tab of the front page, which starts as the URL says. Choosing one rewrites the URL in place, so the back button is not filled. */
export function useHomeTab(initial: HomeTab) {
  const [tab, updateTab] = useState<HomeTab>(initial)
  function choose(next: HomeTab) {
    window.history.replaceState(window.history.state, '', homeTabPath(next))
    updateTab(next)
  }
  return { tab, choose }
}
