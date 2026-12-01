import type { ReactNode } from 'react'
import { isFeedAdIndex } from '../model/adsense.ts'

interface PostSummaryAdProps {
  /** The In-feed ad; none shows nothing. */
  ad?: ReactNode
  /** The index of the post this item comes before. */
  index: number
}

/** The In-feed ad as an item of the list of posts, before the posts where it repeats (see isFeedAdIndex); nothing elsewhere. */
export function PostSummaryAd({ ad, index }: PostSummaryAdProps) {
  return ad !== undefined && isFeedAdIndex(index) ? <li className="post-summary-ad">{ad}</li> : null
}
