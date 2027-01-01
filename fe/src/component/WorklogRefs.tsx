import { WorklogRefKind, type WorklogRef } from '../model/worklog.ts'
import { commitShortOf, issueHrefOf, prHrefOf, prLabelOf } from '../model/worklogLinks.ts'

interface WorklogRefsProps {
  slug: string
  refs: WorklogRef[]
  /** Whether the references sit on the line of their entry, as a stalled entry's do. */
  inline?: boolean
}

/** The references of an entry or a gap, in one line. */
export function WorklogRefs({ slug, refs, inline = false }: WorklogRefsProps) {
  if (refs.length === 0) {
    return null
  }
  return (
    <ul className={inline ? 'worklog-refs worklog-refs-inline' : 'worklog-refs'}>
      {refs.map((ref, index) => (
        <li key={`${ref.kind}-${index}`}>
          <RefLink slug={slug} item={ref} />
        </li>
      ))}
    </ul>
  )
}

interface RefLinkProps {
  slug: string
  item: WorklogRef
}

/** One reference: a commit's short hash, a PR link only for an https address, or a decision that opens its issue in the ADR tab. */
function RefLink({ slug, item }: RefLinkProps) {
  if (item.kind === WorklogRefKind.COMMIT) {
    return <code className="worklog-commit">{commitShortOf(item.value)}</code>
  }
  if (item.kind === WorklogRefKind.PR) {
    const href = prHrefOf(item.value)
    return href === null ? <span>{prLabelOf(item.value)}</span> : (
      <a className="worklog-link" href={href} target="_blank" rel="noopener noreferrer">{prLabelOf(item.value)}</a>
    )
  }
  if (item.issueId === null) {
    return <span>{item.question}</span>
  }
  return <a className="worklog-link" href={issueHrefOf(slug, item.issueId)}>#{item.issueNumber} {item.question}</a>
}
