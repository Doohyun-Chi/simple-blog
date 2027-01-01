/** The address of a PR when it is an https:// one; any other address is shown as text, never as a link. */
export function prHrefOf(value: string | null): string | null {
  return value !== null && value.startsWith('https://') ? value : null
}

/** The label of a PR: `PR #41` when its address has the number, `PR` otherwise. */
export function prLabelOf(value: string | null): string {
  const number = value === null ? null : /\/pull\/(\d+)/.exec(value)?.[1]
  return number === undefined || number === null ? 'PR' : `PR #${number}`
}

/** The short form of a commit: its first 7 characters. */
export function commitShortOf(value: string | null): string {
  return (value ?? '').slice(0, 7)
}

/** The ADR screen's address of an issue, which opens that issue there. */
export function issueHrefOf(slug: string, issueId: number): string {
  return `/post/${encodeURIComponent(slug)}/architecture?issue=${issueId}`
}
