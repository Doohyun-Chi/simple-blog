import { TextInput } from 'design-system'
import type { ReactNode } from 'react'

interface PostEditorFieldProps {
  name: string
  label: string
  placeholder: string
  value: string
  onEdit: (value: string) => void
  /** Takes the focus when the editor opens. */
  autoFocus?: boolean
}

/** A single line text input of the editor. */
export function PostEditorField({ name, label, placeholder, value, onEdit, autoFocus }: PostEditorFieldProps) {
  return (
    <TextInput
      name={name}
      autoFocus={autoFocus}
      placeholder={placeholder}
      aria-label={label}
      value={value}
      onChange={(event) => onEdit(event.target.value)}
    />
  )
}

/** An input with the line of hints under it. */
export function HintedField({ note, ...field }: PostEditorFieldProps & { note: ReactNode }) {
  return (
    <div className="post-editor-field-group">
      <PostEditorField {...field} />
      {note}
    </div>
  )
}
