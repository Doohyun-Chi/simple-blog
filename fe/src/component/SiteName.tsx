import { SITE_NAME } from '../model/siteName.ts'

interface SiteNameProps {
  /** Where the text leads: the selected circle's main page, else home. */
  href: string
  /** The selected circle's name, shown in place of the site name; null for none. */
  circleName: string | null
}

/**
 * The site's favicon, which always leads home, and beside it the text: the selected circle's name leading to its main page, else
 * the site name leading home. A long name ends in an ellipsis, with the full name on hover (fe/DESIGN.md, #150).
 */
export function SiteName({ href, circleName }: SiteNameProps) {
  return (
    <h1 className="header-title">
      <a className="header-link" href="/" aria-label="홈">
        <img className="header-icon" src="/favicon.svg" alt="" />
      </a>
      {circleName === null ? (
        <a className="header-link" href={href}>{SITE_NAME}</a>
      ) : (
        <a className="header-link header-circle-name" href={href} title={circleName}>
          <span className="header-circle-text">{circleName}</span>
        </a>
      )}
    </h1>
  )
}
