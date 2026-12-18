import { MenuIcon } from './MenuIcon.tsx'

interface MenuLinkProps {
  icon: string
  label: string
  href: string
  /** Whether the link leads to the page shown, which marks it. */
  current: boolean
  /** A top-level entry on a phone: its name is then only in `title` and `aria-label` (fe/DESIGN.md, D-10). */
  always: boolean
  /** Called when the link is chosen, so the collection or layer that holds it can close. */
  onChoose?: () => void
}

/** A link to a page of the site or to a post, with its icon and name (fe/DESIGN.md, Menu). */
export function MenuLink({ icon, label, href, current, always, onChoose }: MenuLinkProps) {
  return (
    <a className="menu-link" href={href} page-current={current ? 'selected' : undefined} title={always ? label : undefined}
      aria-label={always ? label : undefined} onClick={onChoose}>
      <MenuIcon name={icon} />
      <span className="menu-label">{label}</span>
    </a>
  )
}
