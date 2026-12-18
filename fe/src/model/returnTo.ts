/** The longest `returnTo` the backend accepts, as in its `LoginReturn`. */
const MAX_LENGTH = 2000

/** A path of this site: one leading slash, then no backslash, whitespace or control character. The same rule as `LoginReturn`. */
const PATH = /^\/(?!\/)[^\\\s\p{Cc}]*$/u

/** Whether a `returnTo` value is a path of this site the visitor may be sent back to. */
export function isReturnPath(value: string): boolean {
  return value.length <= MAX_LENGTH && PATH.test(value)
}

/** The decoded `returnTo` query of a page when it is a path of this site, else null (fe/DESIGN.md, 로그인이 필요한 화면). */
export function returnToOf(search: string): string | null {
  const value = new URLSearchParams(search).get('returnTo')
  return value !== null && isReturnPath(value) ? value : null
}
