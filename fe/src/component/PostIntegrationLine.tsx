import { IconAffiliate, IconExternalLink } from '@tabler/icons-react'
import { INTEGRATION_INFO } from '../model/integration.ts'
import { PostType, type PostBody } from '../model/Post.ts'
import './PostIntegrationLine.css'

/** Whether the reader's line shows: a post whose body the visitor may edit, with an integration connected. */
function isShownFor(post: PostBody): boolean {
  return post.type === PostType.POST && post.canEditBody && (post.integrations?.length ?? 0) > 0
}

/** The Integration line under the info line of a post: the affiliate marker, then each connected kind as a link to its page in a new tab. */
export function PostIntegrationLine({ post, slug }: { post: PostBody; slug: string }) {
  if (!isShownFor(post) || post.integrations === undefined) {
    return null
  }
  return (
    <div className="post-integration-line">
      <span className="post-integration-marker">
        <IconAffiliate size="1em" aria-hidden="true" />
      </span>
      <span className="post-integration-names">
        {post.integrations.map((kind) => (
          <a key={kind} className="post-integration-link" href={INTEGRATION_INFO[kind].pathOf(slug)} target="_blank"
            rel="noopener noreferrer">
            {INTEGRATION_INFO[kind].label}
            <IconExternalLink size="1em" aria-hidden="true" />
          </a>
        ))}
      </span>
    </div>
  )
}
