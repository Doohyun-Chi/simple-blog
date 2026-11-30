import { Button, Text } from 'design-system'
import type { TemplateSummary } from '../model/Template.ts'
import './TemplatePicker.css'

interface TemplatePickerProps {
  templates: TemplateSummary[]
  /** The slug of the template the post was started from; null for 빈 글. */
  chosen: string | null
  /** While a template is being copied every choice waits. */
  busy: boolean
  failed: boolean
  onChoose: (template: TemplateSummary | null) => void
}

interface ChoiceProps {
  label: string
  title?: string
  chosen: boolean
  busy: boolean
  onClick: () => void
}

/** One choice of the row: highlighted when chosen, with the template's purpose as its tooltip. */
function Choice({ label, title, chosen, busy, onClick }: ChoiceProps) {
  return (
    <Button className="template-picker-choice" size="sm" variant={chosen ? 'primary' : 'secondary'} title={title} aria-pressed={chosen}
      disabled={busy} onClick={onClick}>
      {label}
    </Button>
  )
}

/**
 * The row above the title of a new post, per fe/DESIGN.md: 빈 글, then the writer's own templates, then the published ones of
 * others, as round buttons that scroll sideways when they overflow. It is not shown when there is no template.
 */
export function TemplatePicker({ templates, chosen, busy, failed, onChoose }: TemplatePickerProps) {
  if (templates.length === 0) {
    return null
  }
  return (
    <div className="template-picker" role="group" aria-label="템플릿">
      <div className="template-picker-choices">
        <Choice label="빈 글" chosen={chosen === null} busy={busy} onClick={() => onChoose(null)} />
        {templates.map((template) => (
          <Choice key={template.slug} label={template.name} title={template.purpose ?? undefined} chosen={chosen === template.slug}
            busy={busy} onClick={() => onChoose(template)} />
        ))}
      </div>
      {busy && <Text variant="small" tone="tertiary" role="status">템플릿을 복사하는 중…</Text>}
      {failed && <Text variant="small" tone="danger" role="alert">템플릿을 복사하지 못했습니다. 잠시 후 다시 시도해 주세요.</Text>}
    </div>
  )
}
