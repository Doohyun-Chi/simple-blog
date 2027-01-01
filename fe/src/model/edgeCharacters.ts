/** The text without the `char`s at its start. A plain loop: a regex such as `^-+` can backtrack for a long run of `char`. */
export function withoutLeading(text: string, char: string): string {
  let start = 0
  while (start < text.length && text[start] === char) {
    start += 1
  }
  return text.slice(start)
}

/** The text without the `char`s at its end. A plain loop: a regex such as `-+$` can backtrack for a long run of `char`. */
export function withoutTrailing(text: string, char: string): string {
  let end = text.length
  while (end > 0 && text[end - 1] === char) {
    end -= 1
  }
  return text.slice(0, end)
}
