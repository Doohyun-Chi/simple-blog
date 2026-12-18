import { startSignIn } from '../model/signIn.ts'
import { MenuIcon } from './MenuIcon.tsx'

interface MenuLoginProps {
  icon: string
  label: string
}

/** The sign-in of a visitor without a session. It is a button, not a link: it starts the sign-in from the page shown (fe/DESIGN.md). */
export function MenuLogin({ icon, label }: MenuLoginProps) {
  return (
    <button type="button" className="menu-login" onClick={() => startSignIn()}>
      <MenuIcon name={icon} />
      <span className="menu-label">{label}</span>
    </button>
  )
}
