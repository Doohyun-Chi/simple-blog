import { SITE_NAME } from '../model/siteName.ts'

/** The site's favicon and name, linking to `href`, the selected circle's main page or home: the main title of the header (fe/DESIGN.md). */
export function SiteName({ href }: { href: string }) {
  return (
    <h1 className="header-title">
      <a className="header-link" href={href}>
        <img className="header-icon" src="/favicon.svg" alt="" />
        {SITE_NAME}
      </a>
    </h1>
  )
}
