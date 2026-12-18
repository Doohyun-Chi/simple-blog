import { IconMenu2 } from '@tabler/icons-react'
import { IconButton } from 'design-system'
import { useRef, useState } from 'react'
import type { MenuItem } from '../model/Menu.ts'
import type { CurrentPage } from '../model/menuCurrent.ts'
import { useDismissOnOutside } from '../model/useDismissOnOutside.ts'
import { MenuEntry } from './MenuEntry.tsx'

interface MenuMoreProps {
  /** The entries that are not shown beside the search on a phone. */
  items: MenuItem[]
  page: CurrentPage
}

/**
 * The entries that are not always shown: in a row on a wide screen, and in a layer behind the menu button on a narrower one. The
 * layer closes like a collection, on a click outside, Esc or a choice (fe/DESIGN.md, Mobile; D-20).
 */
export function MenuMore({ items, page }: MenuMoreProps) {
  const ref = useRef<HTMLDivElement>(null)
  const [open, updateOpen] = useState(false)
  const close = () => updateOpen(false)
  useDismissOnOutside(ref, open, close)
  return (
    <div className="menu-more" ref={ref}>
      <IconButton variant="ghost" size="sm" icon={IconMenu2} label="메뉴" className="menu-more-button" aria-expanded={open}
        aria-controls="menu-layer" onClick={() => updateOpen(!open)} />
      <div className="menu-layer" id="menu-layer" data-open={open}>
        {items.map((item) => (
          <MenuEntry key={`${item.icon}:${item.label}`} item={item} page={page} onChoose={close} />
        ))}
      </div>
    </div>
  )
}
