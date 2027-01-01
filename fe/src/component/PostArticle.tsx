import { IconEdit, IconTemplate } from '@tabler/icons-react'
import { type ComponentProps, type MouseEvent, type ReactNode, useMemo } from 'react'
import Markdown, { type ExtraProps } from 'react-markdown'
import rehypeHighlight from 'rehype-highlight'
import rehypeRaw from 'rehype-raw'
import rehypeSanitize from 'rehype-sanitize'
import remarkGfm from 'remark-gfm'
import { mermaidSourceOf } from '../model/mermaid.ts'
import { headingOfLink } from '../model/postLink.ts'
import { isClassicContent, type PostBody, shortDayOf, shownDateOf } from '../model/Post.ts'
import { useInView } from '../model/useInView.ts'
import { useTocPanel } from '../model/useTocPanel.ts'
import { hintOf, Hotkeys, useHotkeys } from '../model/hotkeys.ts'
import { useReaderHeading } from '../model/useCurrentHeading.ts'
import { entryOfHeading, scrollToEntry, type TocEntry, useHashedHeading, useTableOfContents } from '../model/useTableOfContents.ts'
import { ArticleH1, ArticleH2, ArticleH3, ArticleH4 } from './ArticleHeading.tsx'
import { AdSlot } from './AdSlot.tsx'
import { HashTagList } from './HashTagList.tsx'
import { MermaidDiagram } from './MermaidDiagram.tsx'
import { PostToc } from './PostToc.tsx'
import { ShareLinks } from './ShareLinks.tsx'
import { SlugCopyButton } from './SlugCopyButton.tsx'
import './PostArticle.css'

interface PostArticleProps {
  post: PostBody
  /** Where the 편집하기 link goes; without it the link is not shown. */
  editHref?: string
  /** The link the share buttons copy and post to LinkedIn; without it they are not shown. */
  shareHref?: string
  /** The slug the SLUG button copies, after the share buttons; without it the button is not shown. */
  slug?: string
  /** The history icon with its popup, right of the SLUG button; without it nothing is shown. */
  history?: ReactNode
  /** The 원본 글 보기 link, where 편집하기 goes while a past version is shown; without it nothing is shown. */
  original?: ReactNode
  /** The star that bookmarks the post, shown first under the title; without it nothing is shown. */
  bookmark?: ReactNode
  /** The 토론 보기 button, in the date line before the like box; without it nothing is shown. */
  discussion?: ReactNode
  /** The like box at the right end of the date line; without it nothing is shown. */
  like?: ReactNode
  /** The like box under the end of the content; without it nothing is shown. */
  likeAtEnd?: ReactNode
  /** Where 이 템플릿으로 쓰기 goes, for a template; without it the link is not shown. */
  writeFromHref?: string
  /** The Integration line under the info line, above the content; without it nothing is shown. */
  integrations?: ReactNode
}

/** A code block as written, in the design system's code block (its colours follow the highlight classes), or the diagram of a ```mermaid block. */
function ArticleCodeBlock({ node, ...props }: ComponentProps<'pre'> & ExtraProps) {
  const source = mermaidSourceOf(node)
  return source === null ? <pre {...props} className="ds-code-block" /> : <MermaidDiagram source={source} />
}

/**
 * Colours the code of a fenced block by its language, after sanitizing so the token classes are not stripped. The
 * languages are the editor's (`CODE_LANGUAGES` in PostEditor): ts, tsx and sh are the names the editor stores for
 * TypeScript, TSX and Shell. A block without a language or with an unknown one stays plain, and a mermaid block is left
 * alone for the diagram.
 */
const HIGHLIGHT_OPTIONS = { aliases: { typescript: ['ts', 'tsx'], bash: ['sh'] }, plainText: ['mermaid'], ignoreMissing: true }

/** The renderer's elements this article replaces; the headings carry the icon that copies a link to them. */
const ARTICLE_COMPONENTS = { pre: ArticleCodeBlock, h1: ArticleH1, h2: ArticleH2, h3: ArticleH3, h4: ArticleH4 }

/**
 * A link of the body. One to a heading of the same body scrolls to the heading instead of following the address; the
 * browser could not, as the headings carry no ids. The heading is looked up in the table of contents when it is followed, and the address takes its `#…` so Back returns.
 */
function articleLinkOf(entries: TocEntry[]) {
  return function ArticleLink({ node: _node, href, ...props }: ComponentProps<'a'> & ExtraProps) {
    const heading = headingOfLink(href ?? '')
    const follow = (event: MouseEvent<HTMLAnchorElement>) => {
      const entry = heading === null ? null : entryOfHeading(entries, heading)
      event.preventDefault()
      if (entry !== null) {
        window.history.pushState(null, '', href)
        scrollToEntry(entry)
      }
    }
    return heading === null ? <a href={href} {...props} /> : <a href={href} {...props} onClick={follow} />
  }
}

/**
 * A post or page body: the title as h1, the date, then the content. The content is Markdown with GitHub's extensions (tables, task lists,
 * strikethrough, bare links), as the editor writes it (images and YouTube thumbnails included). Posts migrated from WordPress still hold HTML, so raw HTML is kept, but
 * sanitized: scripts, event handlers and the like never reach the page. A ```mermaid block is drawn as a diagram after
 * sanitizing. Classic-editor content keeps its line breaks. A body with headings has its table of contents left of the like
 * box in the date line, floating at the upper right of the body once the date line has scrolled away.
 */
export function PostArticle({
  post,
  editHref,
  shareHref,
  slug,
  history,
  original,
  bookmark,
  discussion,
  like,
  likeAtEnd,
  writeFromHref,
  integrations,
}: PostArticleProps) {
  const { readBody, entries } = useTableOfContents()
  useHashedHeading(entries)
  const { watch, inView } = useInView()
  const tocPanel = useTocPanel('.post-toc-toggle')
  const current = useReaderHeading(entries, tocPanel.open)
  useHotkeys([
    [Hotkeys.TOC, () => entries.length > 0 && tocPanel.toggle()],
    [Hotkeys.TOGGLE_VIEW, () => editHref !== undefined && window.location.assign(editHref)],
  ])
  const components = useMemo(() => ({ ...ARTICLE_COMPONENTS, a: articleLinkOf(entries) }), [entries])
  const toc = (docked: boolean) => (
    <PostToc entries={entries} open={tocPanel.open} onToggle={tocPanel.setOpen} docked={docked} current={current} editHref={editHref}
      focus={tocPanel.focus} />
  )
  return (
    <article className="post-article">
      <h1 className="post-article-title">{post.title}</h1>
      <div ref={watch} className="post-article-meta">
        {bookmark}
        {post.author !== null && <span className="post-article-author">{post.author}</span>}
        <time className="post-article-date" dateTime={shownDateOf(post)}>{shortDayOf(shownDateOf(post))}</time>
        {shareHref !== undefined && <ShareLinks url={shareHref} />}
        {slug !== undefined && <SlugCopyButton slug={slug} />}
        {history}
        {editHref !== undefined && (
          <a className="post-article-edit" href={editHref} title={hintOf('편집하기', Hotkeys.TOGGLE_VIEW)}>
            <IconEdit size="1.1em" aria-hidden="true" />
            <span className="post-article-meta-label">편집하기</span>
          </a>
        )}
        {original}
        {writeFromHref !== undefined && (
          <a className="post-article-edit" href={writeFromHref}>
            <IconTemplate size="1.1em" aria-hidden="true" />
            <span className="post-article-meta-label">이 템플릿으로 쓰기</span>
          </a>
        )}
        {inView && toc(true)}
        {discussion !== undefined && <span className="post-article-discussion">{discussion}</span>}
        {like}
      </div>
      {integrations}
      <div
        ref={readBody}
        className={isClassicContent(post.content) ? 'post-article-content post-article-content-classic' : 'post-article-content'}
      >
        {!inView && toc(false)}
        <Markdown remarkPlugins={[remarkGfm]} rehypePlugins={[rehypeRaw, rehypeSanitize, [rehypeHighlight, HIGHLIGHT_OPTIONS]]}
          components={components}>{post.content}</Markdown>
      </div>
      {likeAtEnd}
      <HashTagList hashTags={post.hashTags} />
      <AdSlot position="post" />
    </article>
  )
}
