import { useContext, useEffect, useRef } from 'react'
import { type AdPosition, adUnitOf, fillAd, loadAdScript } from '../model/adsense.ts'
import { AsideShown } from '../model/asideShown.ts'
import './AdSlot.css'

interface AdSlotProps {
  position: AdPosition
}

/**
 * One AdSense display ad. It renders nothing, and loads nothing, when ads are off for the position. Its attributes, a fixed size
 * included, are inline as in the code AdSense generates for its kind of unit.
 */
export function AdSlot({ position }: AdSlotProps) {
  const unit = adUnitOf(position)
  const element = useRef<HTMLModElement>(null)
  const requested = useRef<HTMLModElement | null>(null)
  const client = unit?.client
  // In the info area, an ad waits until the area is on screen: a hidden area has no width to fill, and pushing there fails.
  const visible = useContext(AsideShown)
  useEffect(() => {
    // The script marks an element as filled only after it loads, so remember the request here to push once per element.
    if (visible && client !== undefined && element.current !== null && requested.current !== element.current) {
      requested.current = element.current
      loadAdScript(client)
      fillAd(element.current)
    }
  }, [client, visible])
  if (unit === null) {
    return null
  }
  return (
    <div className={`ad-slot ad-slot-${position}`} aria-label="광고">
      <ins
        ref={element}
        className="adsbygoogle"
        {...unit.attributes}
        data-ad-client={unit.client}
        data-ad-slot={unit.slot}
      />
    </div>
  )
}
