/** The text as a markdown quotation: every line gets the `> ` prefix. */
export function quoteOf(text: string): string {
  return text.split('\n').map((line) => `> ${line}`).join('\n')
}

/** Adds the quotation of a comment after the text in a reply box, with a blank line between, and a blank line after it. */
export function appendQuote(text: string, quoted: string): string {
  const head = text.trim() === '' ? '' : `${text.replace(/\s+$/, '')}\n\n`
  return `${head}${quoteOf(quoted)}\n\n`
}

/** A run of a comment's lines: a quotation (its lines started with `>`) or the rest, in order. */
export interface Segment {
  quoted: boolean
  text: string
}

/** Splits a comment's text into its runs of quoted and other lines; a quoted line loses its `> ` prefix, so the `>` is not shown. */
export function segmentsOf(body: string): Segment[] {
  const segments: Segment[] = []
  for (const line of body.split('\n')) {
    const quoted = line.startsWith('>')
    const content = quoted ? line.replace(/^>\s?/, '') : line
    const last = segments[segments.length - 1]
    if (last !== undefined && last.quoted === quoted) {
      last.text += `\n${content}`
    } else {
      segments.push({ quoted, text: content })
    }
  }
  return segments
}
