import { Icon } from 'design-system'
import { menuIconOf } from '../model/menuIcon.ts'

/** The icon of a menu entry by its `icon` name. An unknown name shows nothing, and the label alone is shown (fe/DESIGN.md, D-23). */
export function MenuIcon({ name }: { name: string }) {
  const glyph = menuIconOf(name)
  return glyph === undefined ? null : <Icon icon={glyph} />
}
