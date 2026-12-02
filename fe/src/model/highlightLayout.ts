import { FEED_AD_MEDIA, SIDE_AD_MEDIA } from './adsense.ts'
import { useMatchesMedia } from './useMatchesMedia.ts'

/** How a highlight card is drawn, by the width of the screen. */
export const HighlightLayout = { WIDE: 'wide', MEDIUM: 'medium', NARROW: 'narrow' } as const
export type HighlightLayout = (typeof HighlightLayout)[keyof typeof HighlightLayout]

/** What a highlight card shows and how the design system's Card is set up for it. */
export interface HighlightCardLayout {
  mediaWidth: string
  mediaPosition: 'start' | 'end'
  mediaRatio?: string
  titleLines?: number
  /** Whether the author, the date and the excerpt are shown; the likes always are, they are what the rank is for. */
  detailed: boolean
  /** The space between cards. */
  gap: string
}

/** The card setup of each layout: three columns on a PC, two on a tablet, one compact row on a phone. */
export const HIGHLIGHT_CARD_LAYOUTS: Record<HighlightLayout, HighlightCardLayout> = {
  [HighlightLayout.WIDE]: { mediaWidth: '6em', mediaPosition: 'start', detailed: true, gap: '1.5em' },
  [HighlightLayout.MEDIUM]: { mediaWidth: '8em', mediaPosition: 'start', detailed: true, gap: '1.5em' },
  [HighlightLayout.NARROW]: { mediaWidth: '4.5em', mediaPosition: 'end', mediaRatio: '1 / 1', titleLines: 2, detailed: false, gap: '1rem' },
}

/** The card setup for the width of the screen now. Only one set of cards is ever drawn. */
export function useHighlightCardLayout(): HighlightCardLayout {
  const wide = useMatchesMedia(SIDE_AD_MEDIA)
  const narrow = useMatchesMedia(FEED_AD_MEDIA)
  if (narrow) {
    return HIGHLIGHT_CARD_LAYOUTS[HighlightLayout.NARROW]
  }
  return HIGHLIGHT_CARD_LAYOUTS[wide ? HighlightLayout.WIDE : HighlightLayout.MEDIUM]
}
