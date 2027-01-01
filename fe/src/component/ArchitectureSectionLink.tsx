import { useDecisionScreen } from '../model/decisionScreen.ts'
import { sectionHrefOf, sectionTitleOf } from '../model/decisionRules.ts'

interface SectionLinkProps {
  anchor: string
}

/** A section of the post: a link that opens the post at its heading in a new tab. */
export function ArchitectureSectionLink({ anchor }: SectionLinkProps) {
  const { slug } = useDecisionScreen()
  return (
    <a className="architecture-section-link" href={sectionHrefOf(slug, anchor)} target="_blank" rel="noopener noreferrer">
      {sectionTitleOf(anchor)}
    </a>
  )
}

interface BasisProps {
  anchor: string
  version: number | null
}

/** The basis of a decision: the section it was decided on and the version of the post. */
export function ArchitectureBasis({ anchor, version }: BasisProps) {
  return (
    <p className="architecture-basis">
      기준 <ArchitectureSectionLink anchor={anchor} />
      {version === null ? null : ` · v${version}`}
    </p>
  )
}
