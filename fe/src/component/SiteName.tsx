import { IconSettings } from '@tabler/icons-react'
import { Icon } from 'design-system'
import { CircleTab } from '../model/Circle.ts'
import { SITE_NAME } from '../model/siteName.ts'
import { circleTabPathOf } from '../model/routePath.ts'

interface SiteNameProps {
  /** Where the text leads: the selected circle's main page, else home. */
  href: string
  /** The selected circle's name, shown in place of the site name; null for none. */
  circleName: string | null
  /** The selected circle's slug: its settings icon follows the name (#151); null for none. */
  circleSlug: string | null
}

/**
 * The site's favicon, which always leads home, and beside it the text: the selected circle's name leading to its main page, else
 * the site name leading home. A long name ends in an ellipsis, with the full name on hover. The circle's settings icon follows the
 * name in its own link, outside the heading, so the heading reads as the name only (fe/DESIGN.md, #150, #151).
 */
export function SiteName({ href, circleName, circleSlug }: SiteNameProps) {
  return (
    <div className="header-brand">
      <h1 className="header-title">
        <a className="header-link" href="/" aria-label="홈">
          <img className="header-icon" src="/favicon.svg" alt="" />
        </a>
        {circleName === null ? (
          <a className="header-link" href="/">{SITE_NAME}</a>
        ) : (
          <a className="header-link header-circle-name" href={href} title={circleName}>
            <span className="header-circle-text">{circleName}</span>
          </a>
        )}
      </h1>
      {circleName !== null && circleSlug !== null && (
        <a className="header-link header-circle-settings" href={circleTabPathOf(circleSlug, CircleTab.GENERAL)}
          aria-label="써클 설정" title="써클 설정">
          <Icon icon={IconSettings} size="1em" />
        </a>
      )}
    </div>
  )
}
