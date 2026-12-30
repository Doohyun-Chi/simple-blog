import { POST_SLUG_MAX_LENGTH } from '../model/Post.ts'
import type { PostDraft } from '../model/usePostDraft.ts'
import type { PostVersionHandle } from '../model/usePostVersion.ts'
import { PostHistoryCompare } from './PostHistoryCompare.tsx'
import { HintedField } from './PostEditorField.tsx'
import { SlugNote } from './PostEditorNotes.tsx'

interface PostEditorSlugLineProps {
  draft: PostDraft
  postVersion: PostVersionHandle
}

/** The slug of the post, with the comparison of its saved versions when it was saved before. */
export function PostEditorSlugLine({ draft, postVersion }: PostEditorSlugLineProps) {
  return (
    <div className="post-editor-title-line">
      <HintedField
        name="slug"
        label="Slug"
        placeholder={`Slug (최대 ${POST_SLUG_MAX_LENGTH}자)`}
        value={draft.slug}
        onEdit={draft.editSlug}
        note={<SlugNote slug={draft.slug} savedSlug={draft.savedSlug} />}
      />
      {draft.exists && <PostHistoryCompare slug={draft.savedSlug} draft={draft} postVersion={postVersion} />}
    </div>
  )
}
