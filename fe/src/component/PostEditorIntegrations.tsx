import { Button } from 'design-system'
import { IconCaretRightFilled, IconExternalLink } from '@tabler/icons-react'
import type { ReactNode } from 'react'
import { INTEGRATION_INFO, type IntegrationType } from '../model/integration.ts'
import { PostType } from '../model/Post.ts'
import { useIntegrationSettings } from '../model/useIntegrationSettings.ts'
import { IntegrationDialog } from './IntegrationDialog.tsx'
import './PostEditorIntegrations.css'

/** The kinds a line of the editor is shown for: a post and a template; a page has none. */
const SHOWN_FOR: readonly PostType[] = [PostType.POST, PostType.TEMPLATE]

/** The line is shown for a post or template, and to a co-editor only when something is connected to read. */
function isShown(contentType: PostType, canEdit: boolean, connected: IntegrationType[]): boolean {
  return SHOWN_FOR.includes(contentType) && (canEdit || connected.length > 0)
}

interface PostEditorIntegrationsProps {
  contentType: PostType
  /** Whether the visitor is the author, who alone may change the integrations; a co-editor only reads them. */
  canEdit: boolean
  /** The integrations in the editor. */
  connected: IntegrationType[]
  /** The integrations the backend has for the post. */
  saved: IntegrationType[]
  /** The slug the post is saved under; null before the first save. */
  savedSlug: string | null
  /** Whether the post exists on the backend, so a link to its page can be shown. */
  exists: boolean
  onReplace: (next: IntegrationType[]) => void
}

/** The name of one integration: a link to its page when it is saved on a post (not a template), marked as not saved yet otherwise. */
function nameOf(kind: IntegrationType, linked: string | null, saved: boolean): ReactNode {
  const label = INTEGRATION_INFO[kind].label
  if (linked !== null) {
    return (
      <a className="post-editor-integrations-link" href={linked} target="_blank" rel="noopener noreferrer">
        {label}
        <IconExternalLink size="1em" aria-hidden="true" />
      </a>
    )
  }
  return (
    <span className="post-editor-integrations-name">
      {label}
      {!saved && <span className="post-editor-integrations-pending">저장 전</span>}
    </span>
  )
}

/**
 * The line of the editor's last row that shows and sets the integrations of a post or template: the label, the settings button for
 * the author, and each connected kind by name. A saved post's kinds link to their page in a new tab; a template's do not.
 */
export function PostEditorIntegrations(props: PostEditorIntegrationsProps) {
  const { contentType, canEdit, connected, saved, savedSlug, exists, onReplace } = props
  const { open, buttonRef, show, hide } = useIntegrationSettings()
  if (!isShown(contentType, canEdit, connected)) {
    return null
  }
  const linkable = contentType === PostType.POST && exists && savedSlug !== null
  return (
    <div className="post-editor-integrations">
      {canEdit ? (
        <Button ref={buttonRef} size="sm" className="post-editor-integrations-settings" aria-label="Integrations 설정" onClick={show}>
          Integrations
          <IconCaretRightFilled className="post-editor-integrations-caret" aria-hidden="true" />
        </Button>
      ) : (
        <span className="post-editor-integrations-label">Integrations</span>
      )}
      <span className="post-editor-integrations-names">
        {connected.length === 0 && <span className="post-editor-integrations-empty">연결 없음</span>}
        {connected.map((kind) => {
          const linked = linkable && saved.includes(kind) ? INTEGRATION_INFO[kind].pathOf(savedSlug) : null
          return <span key={kind}>{nameOf(kind, linked, exists && saved.includes(kind))}</span>
        })}
      </span>
      {open && (
        <IntegrationDialog contentType={contentType} connected={connected}
          onApply={(chosen) => { onReplace(chosen); hide() }} onClose={hide} />
      )}
    </div>
  )
}
