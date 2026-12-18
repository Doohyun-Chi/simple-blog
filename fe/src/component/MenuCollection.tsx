import { IconCaretDownFilled } from '@tabler/icons-react'
import { Icon } from 'design-system'
import { useRef, useState } from 'react'
import { isCurrentItem } from '../model/menuCurrent.ts'
import { useDismissOnOutside } from '../model/useDismissOnOutside.ts'
import { MenuEntry, type MenuEntryProps } from './MenuEntry.tsx'
import { MenuIcon } from './MenuIcon.tsx'

/**
 * A collection: a name with a caret that opens its entries on a click, and closes on a click outside, Esc or a choice (fe/DESIGN.md,
 * Menu; D-9). It is the submenu on a wide screen and opens in place inside the hamburger layer on a narrow one.
 */
export function MenuCollection({ item, page, onChoose }: MenuEntryProps) {
  const ref = useRef<HTMLDivElement>(null)
  const [open, updateOpen] = useState(false)
  const close = () => updateOpen(false)
  useDismissOnOutside(ref, open, close)
  const choose = () => {
    close()
    onChoose?.()
  }
  return (
    <div className="menu-collection" ref={ref} page-current={isCurrentItem(item, page) ? 'selected' : undefined}>
      <button type="button" className="menu-collection-toggle" aria-expanded={open} onClick={() => updateOpen(!open)}>
        <MenuIcon name={item.icon} />
        <span className="menu-label">{item.label}</span>
        <Icon icon={IconCaretDownFilled} className="menu-caret" />
      </button>
      <div className="menu-collection-items" data-open={open}>
        {(item.collection ?? []).map((entry) => (
          <MenuEntry key={`${entry.icon}:${entry.label}`} item={entry} page={page} onChoose={choose} />
        ))}
      </div>
    </div>
  )
}
