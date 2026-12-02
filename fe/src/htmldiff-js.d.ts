declare module 'htmldiff-js' {
  interface Differ {
    /** The new HTML with what the old one lacks in `<ins>` and what only the old one has in `<del>`. */
    execute: (oldHtml: string, newHtml: string) => string
  }
  /** A CommonJS package: depending on the bundler the import is the differ itself or an object that holds it as `default`. */
  const HtmlDiff: Differ & { default?: Differ }
  export default HtmlDiff
}
