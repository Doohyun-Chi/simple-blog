import type { CSSProperties } from 'react'

/**
 * Where an ad unit sits: below a post body, in the info area, in the side column left of the reading area (PC), or as an In-feed
 * ad in the list of posts on home (mobile). Each has its own AdSense ad unit.
 */
export type AdPosition = 'post' | 'aside' | 'side' | 'feed'

/** Screens wide enough for the side column; on narrower ones the side ad is not rendered at all. */
export const SIDE_AD_MEDIA = '(min-width: 64em)'

/** Phone-sized screens, the only ones that show the In-feed ad; on wider ones it is not rendered at all. */
export const FEED_AD_MEDIA = '(max-width: 45em)'

/** How many posts the list of posts shows between two In-feed ads. */
export const FEED_AD_INTERVAL = 30

/** Whether the In-feed ad comes before the post at this index of the list: the first post, then every FEED_AD_INTERVAL. */
export function isFeedAdIndex(index: number): boolean {
  return index % FEED_AD_INTERVAL === 0
}

/** The publisher ID (`ca-pub-…`, the `data-ad-client`). It is public, not a secret; empty means ads are off. */
const CLIENT = (import.meta.env.VITE_ADSENSE_CLIENT ?? '').trim()

/** The ad unit IDs (`data-ad-slot`) from the AdSense console, one per position. A position without one shows no ad. */
const SLOTS: Record<AdPosition, string> = {
  post: (import.meta.env.VITE_ADSENSE_SLOT_POST ?? '').trim(),
  aside: (import.meta.env.VITE_ADSENSE_SLOT_ASIDE ?? '').trim(),
  side: (import.meta.env.VITE_ADSENSE_SLOT_SIDE ?? '').trim(),
  feed: (import.meta.env.VITE_ADSENSE_SLOT_FEED ?? '').trim(),
}

/** The layout key (`data-ad-layout-key`) of the In-feed unit, from its code in the AdSense console. */
const FEED_LAYOUT_KEY = (import.meta.env.VITE_ADSENSE_LAYOUT_KEY_FEED ?? '').trim()

/** The attributes of the `<ins>` element, as in the code AdSense generates for the kind of unit. */
export interface AdAttributes {
  style: CSSProperties
  'data-ad-format'?: string
  'data-ad-layout-key'?: string
  'data-full-width-responsive'?: string
}

/** A responsive display unit, sized by AdSense from the width it gets. */
const RESPONSIVE: AdAttributes = { style: { display: 'block' }, 'data-ad-format': 'auto', 'data-full-width-responsive': 'false' }

/**
 * A responsive display unit given an exact size inline, without data-ad-format and data-full-width-responsive, as AdSense's
 * "How to modify your responsive ad code" allows. The size keeps to the fixed-size guidelines (min 120x50, one side over 450).
 */
function exactSized(width: number, height: number): AdAttributes {
  return { style: { display: 'block', width, height } }
}

/** An In-feed unit, styled by AdSense to sit among the post cards; its height follows the ad. */
function inFeed(layoutKey: string): AdAttributes {
  return { style: { display: 'block' }, 'data-ad-format': 'fluid', 'data-ad-layout-key': layoutKey }
}

/** The kind of unit each position was created as in the AdSense console. */
const ATTRIBUTES: Record<AdPosition, AdAttributes> = {
  post: RESPONSIVE,
  aside: RESPONSIVE,
  side: exactSized(160, 600),
  feed: inFeed(FEED_LAYOUT_KEY),
}

/** Whether a position has all it needs from the AdSense console: an In-feed unit also needs its layout key. */
function isConfigured(position: AdPosition): boolean {
  const layoutKey = ATTRIBUTES[position]['data-ad-layout-key']
  return SLOTS[position] !== '' && layoutKey !== ''
}

const SCRIPT_ID = 'adsense-script'

/** The ad unit for a position, or null when ads are off (development builds, no publisher ID, an unconfigured unit). */
export function adUnitOf(position: AdPosition): { client: string; slot: string; attributes: AdAttributes } | null {
  const configured = import.meta.env.PROD && CLIENT !== '' && isConfigured(position)
  return configured ? { client: CLIENT, slot: SLOTS[position], attributes: ATTRIBUTES[position] } : null
}

/** Loads Google's ad script once, the first time an ad is about to show. Pages without an ad never load it. */
export function loadAdScript(client: string): void {
  if (document.getElementById(SCRIPT_ID) !== null) {
    return
  }
  const script = document.createElement('script')
  script.id = SCRIPT_ID
  script.async = true
  script.crossOrigin = 'anonymous'
  script.src = `https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=${encodeURIComponent(client)}`
  document.head.appendChild(script)
}

/** Asks the script to fill an ad element that was just rendered. An element already filled is left alone. */
export function fillAd(element: HTMLElement): void {
  if (element.dataset.adsbygoogleStatus !== undefined) {
    return
  }
  const queue = ((window as Window & { adsbygoogle?: unknown[] }).adsbygoogle ??= [])
  queue.push({})
}
