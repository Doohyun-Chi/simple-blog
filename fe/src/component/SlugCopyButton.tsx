import { IconCheck } from '@tabler/icons-react'
import { Button } from 'design-system'
import { useCopyToClipboard } from '../model/useCopyToClipboard.ts'
import './SlugCopyButton.css'

/** SLUG, a round button that copies only the post's slug, as MCP tools such as read_post take it; a check confirms the copy. */
export function SlugCopyButton({ slug }: { slug: string }) {
  const { copied, copy } = useCopyToClipboard(slug)
  return (
    <Button variant="secondary" size="sm" className="slug-copy-button" icon={copied ? IconCheck : undefined} onClick={copy}
      title={`Slug 복사: ${slug}`} aria-label={copied ? 'Slug 복사됨' : 'Slug 복사'}>
      SLUG
    </Button>
  )
}
