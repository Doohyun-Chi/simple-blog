import { IconCheck, IconLink } from '@tabler/icons-react'
import { type ComponentProps, useRef } from 'react'
import type { ExtraProps } from 'react-markdown'
import { headingLinkUrl } from '../model/postLink.ts'
import { useCopyToClipboard } from '../model/useCopyToClipboard.ts'
import './ArticleHeading.css'

type HeadingTag = 'h1' | 'h2' | 'h3' | 'h4'

type ArticleHeadingProps = ComponentProps<'h1'> & ExtraProps

/** The address of this post pointing at a heading, read from the heading as it is when copied. */
function headingAddressOf(heading: HTMLElement | null): string {
  const { origin, pathname } = window.location
  return `${origin}${pathname}${headingLinkUrl(heading?.textContent.trim() ?? '')}`
}

/**
 * A heading of the body with a link icon after its text, shown while the pointer is over the heading. It copies the address
 * of the post with the heading as its `#…`, which opens the post at that heading. The icon has no text, so the heading's
 * text, which the table of contents and the links read, stays as written.
 */
function ArticleHeading({ tag: Tag, node: _node, children, ...props }: ArticleHeadingProps & { tag: HeadingTag }) {
  const heading = useRef<HTMLHeadingElement>(null)
  const { copied, copy } = useCopyToClipboard(() => headingAddressOf(heading.current))
  return (
    <Tag {...props} ref={heading} className="article-heading">
      {children}
      <button type="button" className="article-heading-copy" aria-label={copied ? '링크 복사됨' : '제목 링크 복사'} onClick={copy}>
        {copied ? <IconCheck size="0.8em" aria-hidden="true" /> : <IconLink size="0.8em" aria-hidden="true" />}
      </button>
    </Tag>
  )
}

export function ArticleH1(props: ArticleHeadingProps) {
  return <ArticleHeading tag="h1" {...props} />
}

export function ArticleH2(props: ArticleHeadingProps) {
  return <ArticleHeading tag="h2" {...props} />
}

export function ArticleH3(props: ArticleHeadingProps) {
  return <ArticleHeading tag="h3" {...props} />
}

export function ArticleH4(props: ArticleHeadingProps) {
  return <ArticleHeading tag="h4" {...props} />
}
