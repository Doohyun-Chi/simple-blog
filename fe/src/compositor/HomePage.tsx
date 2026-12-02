import type { ReactNode } from 'react'
import { HighlightList } from '../component/HighlightList.tsx'
import { HighlightSkeleton } from '../component/HighlightSkeleton.tsx'
import { HomeTabs } from '../component/HomeTabs.tsx'
import { HomeTab } from '../model/HomeTab.ts'
import { offersHighlights, type PostHighlight } from '../model/Highlight.ts'
import { PostListView } from '../model/Post.ts'
import { useHighlights } from '../model/useHighlights.ts'
import { useHomeTab } from '../model/useHomeTab.ts'
import type { Remote } from '../model/useRemote.ts'
import { PostList } from './PostList.tsx'
import './HomePage.css'

interface HomePageProps {
  signedIn: boolean
  /** The tab the URL names. */
  initialTab: HomeTab
  /** The In-feed ad for the first item of either list, where the screen is phone-sized; else none. */
  feedAd?: ReactNode
}

/** The highlights once loaded, their places before. */
function HighlightsView({ highlights, feedAd }: { highlights: Remote<PostHighlight[]>; feedAd?: ReactNode }) {
  return highlights.state === 'loaded' ? <HighlightList posts={highlights.value} feedAd={feedAd} /> : <HighlightSkeleton />
}

/**
 * The front page: the posts readers like most and the recent posts, as two tabs above the list. With no highlights, or when
 * they cannot be loaded, there are no tabs and only the recent posts show.
 */
export function HomePage({ signedIn, initialTab, feedAd }: HomePageProps) {
  const highlights = useHighlights()
  const { tab, choose } = useHomeTab(initialTab)
  const offered = offersHighlights(highlights)
  const highlightsShown = offered && tab === HomeTab.HIGHLIGHTS
  return (
    <div className="home-page">
      {offered && <HomeTabs tab={tab} onChoose={choose} />}
      <div className="home-page-view">
        {highlightsShown
          ? <HighlightsView highlights={highlights} feedAd={feedAd} />
          : <PostList signedIn={signedIn} defaultView={PostListView.CARD} feedAd={feedAd} />}
      </div>
    </div>
  )
}
