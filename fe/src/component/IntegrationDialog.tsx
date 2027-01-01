import { Button, Checkbox } from 'design-system'
import { useState } from 'react'
import { INTEGRATION_INFO, INTEGRATION_TYPES, type IntegrationType, type IntegrationInfo } from '../model/integration.ts'
import { PostType } from '../model/Post.ts'
import { ModalDialog } from './ModalDialog.tsx'
import './IntegrationDialog.css'

interface IntegrationDialogProps {
  /** A post or a template: a template's note says the kinds apply to the posts started from it. */
  contentType: PostType
  /** The integrations connected when the dialog opens. */
  connected: IntegrationType[]
  /** Applies the chosen list to the editor; it is saved with the post, not here. */
  onApply: (chosen: IntegrationType[]) => void
  /** Closes without changing anything, by 취소 or Esc. */
  onClose: () => void
}

/** What the dialog says under a kind: the description of a post or of a template. */
function descriptionOf(info: IntegrationInfo, contentType: PostType): string {
  return contentType === PostType.TEMPLATE ? info.templateDescription : info.postDescription
}

/** The dialog that connects integrations to the post or template in the editor: a checkbox and its description for each kind. */
export function IntegrationDialog({ contentType, connected, onApply, onClose }: IntegrationDialogProps) {
  const [chosen, updateChosen] = useState<IntegrationType[]>(connected)
  const setKind = (kind: IntegrationType, on: boolean) => {
    updateChosen((list) => [...list.filter((other) => other !== kind), ...(on ? [kind] : [])])
  }
  return (
    <ModalDialog label="Integration 설정" onClose={onClose}>
      <form className="integration-dialog-form" onSubmit={(event) => { event.preventDefault(); onApply(chosen) }}>
        <h2 className="integration-dialog-title">Integration 설정</h2>
        {INTEGRATION_TYPES.map((kind) => (
          <div key={kind} className="integration-dialog-kind">
            <Checkbox name={`integration-${kind}`} label={INTEGRATION_INFO[kind].label} checked={chosen.includes(kind)}
              onChange={(event) => setKind(kind, event.target.checked)} />
            <p className="integration-dialog-description">{descriptionOf(INTEGRATION_INFO[kind], contentType)}</p>
          </div>
        ))}
        <p className="integration-dialog-note">
          {contentType === PostType.TEMPLATE ? '템플릿을 저장할 때 반영됩니다.' : '글을 저장할 때 반영됩니다.'}
        </p>
        <div className="modal-dialog-actions">
          <Button onClick={onClose}>취소</Button>
          <Button type="submit" variant="primary">적용</Button>
        </div>
      </form>
    </ModalDialog>
  )
}
