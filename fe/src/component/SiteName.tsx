import { SITE_NAME } from '../model/siteName.ts'

/** The site's favicon and name, linking home: the main title of the header (fe/DESIGN.md, Main Theme 영역). */
export function SiteName() {
  return (
    <h1 className="header-title">
      <a className="header-link" href="/">
        <img className="header-icon" src="/favicon.svg" alt="" />
        {SITE_NAME}
      </a>
    </h1>
  )
}
