import { useState } from 'react'
import { Button, Field, Text, TextInput } from 'design-system'
import { type Circle, CIRCLE_DESC_MAX_LENGTH, CIRCLE_NAME_MAX_LENGTH } from '../model/Circle.ts'
import { circleFailureOf, updateCircle } from '../model/circleApi.ts'
import { showsCaptainControls } from '../model/circleRules.ts'
import './CircleGeneralForm.css'

interface CircleGeneralFormProps {
  circle: Circle
  /** Called with the circle as the server saved it. */
  onSaved: (circle: Circle) => void
}

/** Whether the circle has a description to show. */
function hasDescOf(circle: Circle): boolean {
  return circle.desc !== null
}

/** The general information of a circle: name, description and the co-editing default. Only a Captain changes them. */
export function CircleGeneralForm({ circle, onSaved }: CircleGeneralFormProps) {
  const editable = showsCaptainControls(circle)
  const [name, setName] = useState(circle.name)
  const [desc, setDesc] = useState(circle.desc ?? '')
  const [allowCoedit, setAllowCoedit] = useState(circle.allowCoedit)
  const [busy, setBusy] = useState(false)
  const [failure, setFailure] = useState<string | null>(null)

  async function save() {
    setBusy(true)
    setFailure(null)
    try {
      onSaved(await updateCircle(circle.slug, { name: name.trim(), desc: desc.trim() === '' ? null : desc, allowCoedit }))
    } catch (error) {
      setFailure(circleFailureOf(error))
    } finally {
      setBusy(false)
    }
  }

  if (!editable) {
    return (
      <section className="circle-general" aria-label="써클 일반 정보">
        <Text variant="heading">{circle.name}</Text>
        {hasDescOf(circle) && <p className="circle-general-desc">{circle.desc}</p>}
        <Text variant="small">공동 편집 기본값: {circle.allowCoedit ? '허용' : '허용 안 함'}</Text>
      </section>
    )
  }

  return (
    <form className="circle-general" aria-label="써클 일반 정보" onSubmit={(event) => event.preventDefault()}>
      <Field label="slug">
        <TextInput name="circle-slug-readonly" value={circle.slug} readOnly />
      </Field>
      <Field label="이름">
        <TextInput name="circle-name" value={name} maxLength={CIRCLE_NAME_MAX_LENGTH} onChange={(event) => setName(event.target.value)} />
      </Field>
      <Field label="소개와 목적">
        <textarea className="circle-general-desc-input" name="circle-desc" value={desc} maxLength={CIRCLE_DESC_MAX_LENGTH}
          onChange={(event) => setDesc(event.target.value)} />
      </Field>
      <label className="circle-general-coedit">
        <input type="checkbox" checked={allowCoedit} onChange={(event) => setAllowCoedit(event.target.checked)} />
        공동 편집을 기본으로 허용
      </label>
      {failure !== null && <Text variant="small" tone="danger" role="alert">{failure}</Text>}
      <div className="circle-general-actions">
        <Button variant="primary" disabled={busy || name.trim() === ''} onClick={() => void save()}>저장</Button>
      </div>
    </form>
  )
}
