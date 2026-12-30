/** The text as a markdown quotation: every line gets the `> ` prefix, so a reply starts with the comment it answers. */
export function quoteOf(text: string): string {
  return text.split('\n').map((line) => `> ${line}`).join('\n')
}
