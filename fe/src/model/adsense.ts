/**
 * Where an ad unit sits: below a post body, in the info area, in the side column left of the reading area (PC), or as a banner
 * above the reading area (mobile). Each has its own AdSense ad unit.
 */
export type AdPosition = 'post' | 'aside' | 'side' | 'top'

/** Screens wide enough for the side column; on narrower ones the side ad is not rendered at all. */
export const SIDE_AD_MEDIA = '(min-width: 64em)'

/** Phone-sized screens, the only ones that show the top banner; on wider ones it is not rendered at all. */
export const TOP_AD_MEDIA = '(max-width: 45em)'

/** The publisher ID (`ca-pub-…`, the `data-ad-client`). It is public, not a secret; empty means ads are off. */
const CLIENT = (import.meta.env.VITE_ADSENSE_CLIENT ?? '').trim()

/** The ad unit IDs (`data-ad-slot`) from the AdSense console, one per position. A position without one shows no ad. */
const SLOTS: Record<AdPosition, string> = {
  post: (import.meta.env.VITE_ADSENSE_SLOT_POST ?? '').trim(),
  aside: (import.meta.env.VITE_ADSENSE_SLOT_ASIDE ?? '').trim(),
  side: (import.meta.env.VITE_ADSENSE_SLOT_SIDE ?? '').trim(),
  top: (import.meta.env.VITE_ADSENSE_SLOT_TOP ?? '').trim(),
}

/** The width and height, in pixels, of a fixed-sized display ad unit. */
export interface AdSize {
  width: number
  height: number
}

/**
 * Positions served by a fixed-sized ad unit, with the size the unit was created with in the AdSense console. Both are common
 * sizes within the fixed-size guidelines (min 120 wide and 50 high, one side over 450 at most). Other positions are responsive.
 */
const FIXED_SIZES: Partial<Record<AdPosition, AdSize>> = {
  side: { width: 160, height: 600 },
  top: { width: 320, height: 50 },
}

const SCRIPT_ID = 'adsense-script'

/** The ad unit for a position, or null when ads are off (development builds, no publisher ID, no unit ID). */
export function adUnitOf(position: AdPosition): { client: string; slot: string; size: AdSize | null } | null {
  const slot = SLOTS[position]
  return import.meta.env.PROD && CLIENT !== '' && slot !== '' ? { client: CLIENT, slot, size: FIXED_SIZES[position] ?? null } : null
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
