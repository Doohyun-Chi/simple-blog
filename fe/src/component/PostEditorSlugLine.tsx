import { SlugInput } from 'design-system'
import { POST_SLUG_MAX_LENGTH } from '../model/Post.ts'
import type { PostDraft } from '../model/usePostDraft.ts'
import type { PostVersionHandle } from '../model/usePostVersion.ts'
import { PostHistoryCompare } from './PostHistoryCompare.tsx'
import { SlugNote } from './PostEditorNotes.tsx'

interface PostEditorSlugLineProps {
  draft: PostDraft
  postVersion: PostVersionHandle
  /** Whether a co-editor may not change the slug. */
  disabled: boolean
}

/** The slug of the post, with the comparison of its saved versions when it was saved before. */
export function PostEditorSlugLine({ draft, postVersion, disabled }: PostEditorSlugLineProps) {
  return (
    <div className="post-editor-title-line">
      <div className="post-editor-field-group">
        <SlugInput
          name="slug"
          aria-label="Slug"
          disabled={disabled}
          placeholder={`Slug (최대 ${POST_SLUG_MAX_LENGTH}자)`}
          value={draft.slug}
          onValueChange={draft.editSlug}
        />
        <SlugNote slug={draft.slug} savedSlug={draft.savedSlug} />
      </div>
      {draft.exists && <PostHistoryCompare slug={draft.savedSlug} draft={draft} postVersion={postVersion} />}
    </div>
  )
}
