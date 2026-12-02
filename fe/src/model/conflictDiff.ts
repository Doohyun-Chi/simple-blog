import { createElement } from 'react'
import { renderToStaticMarkup } from 'react-dom/server'
import Markdown from 'react-markdown'
import HtmlDiffModule from 'htmldiff-js'
import rehypeRaw from 'rehype-raw'
import rehypeSanitize from 'rehype-sanitize'
import remarkGfm from 'remark-gfm'

/** The differ, however the bundler imports this CommonJS package. */
const HtmlDiff = HtmlDiffModule.default ?? HtmlDiffModule

/** A post's Markdown as HTML, through the pipeline that shows posts to readers: raw HTML is parsed, then sanitized. */
function renderedHtml(markdown: string): string {
  return renderToStaticMarkup(createElement(Markdown, { remarkPlugins: [remarkGfm], rehypePlugins: [rehypeRaw, rehypeSanitize] }, markdown))
}

/**
 * What the writer's text changes in the latest post, as HTML to show: what only the latest post has in `<del>`, what only the
 * writer's text has in `<ins>`. Both bodies are rendered and sanitized first; the diff only adds `<ins>` and `<del>` around
 * what they hold, so the result is as safe as they are. Code and Mermaid blocks appear as their text.
 */
export function conflictDiffHtml(latestMarkdown: string, mineMarkdown: string): string {
  return HtmlDiff.execute(renderedHtml(latestMarkdown), renderedHtml(mineMarkdown))
}
