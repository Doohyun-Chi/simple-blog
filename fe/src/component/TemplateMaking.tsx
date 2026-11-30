import type { useTemplateMaking } from '../model/useTemplateMaking.ts'
import { TemplateMadeNote } from './PostEditorNotes.tsx'
import { TemplateDialog } from './TemplateDialog.tsx'

/** 템플릿으로 만들기 under the title of a post: the dialog while it asks, and the link to the template once it is made. */
export function TemplateMaking({ making }: { making: ReturnType<typeof useTemplateMaking> }) {
  return (
    <>
      {making.made !== null && <TemplateMadeNote template={making.made} />}
      {making.asking !== null && (
        <TemplateDialog label="템플릿으로 만들기" nameLabel="템플릿 이름" initial={making.asking} withPurpose
          onSubmit={making.make} onClose={making.cancel} />
      )}
    </>
  )
}
