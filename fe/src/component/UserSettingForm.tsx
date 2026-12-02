import { IconCheck, IconCopy, IconLogout } from '@tabler/icons-react'
import { Button, confirm, Field, FieldRow, Text, TextInput } from 'design-system'
import { PostType } from '../model/Post.ts'
import { contentPath } from '../model/route.ts'
import {
  cleanSettingSlug, IDLE_INTERVAL_MAX, IDLE_INTERVAL_MIN, LINK_NAME_MAX_LENGTH, NICK_MAX_LENGTH, SETTING_SLUG_MAX_LENGTH,
  THEME_MAX_LENGTH, type UserSetting,
} from '../model/UserSetting.ts'
import { useCopyToClipboard } from '../model/useCopyToClipboard.ts'
import { useUserSettingForm } from '../model/useUserSettingForm.ts'
import './UserSettingForm.css'

const REVOKE_QUESTION = 'MCP 조회키를 새로 발급할까요? 지금 키는 바로 쓸 수 없게 됩니다.'

interface UserSettingFormProps {
  setting: UserSetting
  /** Called after the changes are saved. */
  onSaved: () => void
  /** 돌아가기: leaves without saving. */
  onBack: () => void
  /** Called after 로그아웃 ended the session. */
  onSignedOut: () => void
}

interface TextFieldProps {
  name: string
  label: string
  value: string
  maxLength: number
  onEdit: (value: string) => void
}

function TextField({ name, label, value, maxLength, onEdit }: TextFieldProps) {
  return (
    <Field label={label}>
      <TextInput name={name} value={value} maxLength={maxLength} onChange={(event) => onEdit(event.target.value)} />
    </Field>
  )
}

interface LinkFieldsProps {
  name: string
  label: string
  text: string
  slug: string
  onText: (text: string) => void
  onSlug: (slug: string) => void
}

/** The text of a navigation link and the slug of the post it opens, on one line; the post's path is shown under them. */
function LinkFields({ name, label, text, slug, onText, onSlug }: LinkFieldsProps) {
  return (
    <Field label={label} hint={contentPath(PostType.POST, slug)}>
      <FieldRow>
        <TextInput name={`${name}-name`} aria-label={`${label} 표시 문구`} placeholder="표시 문구" value={text} maxLength={LINK_NAME_MAX_LENGTH}
          onChange={(event) => onText(event.target.value)} />
        <TextInput name={`${name}-slug`} aria-label={`${label} slug`} placeholder="slug" value={slug} maxLength={SETTING_SLUG_MAX_LENGTH}
          onChange={(event) => onSlug(event.target.value)} />
      </FieldRow>
    </Field>
  )
}

/** How long the editor may sit without a key before it checks that the post was not saved elsewhere, in minutes. */
function IdleIntervalField({ value, onEdit }: { value: string; onEdit: (value: string) => void }) {
  return (
    <Field
      label="편집 대기 시간 (분)"
      hint={`입력 없이 이 시간이 지나면, 다음 키 입력에서 글이 다른 곳에서 수정되었는지 확인합니다. ${IDLE_INTERVAL_MIN}~${IDLE_INTERVAL_MAX}분.`}
    >
      <TextInput name="idle-interval" type="number" inputMode="numeric" min={IDLE_INTERVAL_MIN} max={IDLE_INTERVAL_MAX} value={value}
        onChange={(event) => onEdit(event.target.value)} />
    </Field>
  )
}

/** The MCP access key, read only, with copying it and replacing it (Revoke). The replaced key is kept by the server. */
function AccessKeyField({ accessKey, busy, onRevoke }: { accessKey: string | null; busy: boolean; onRevoke: () => void }) {
  const { copied, copy } = useCopyToClipboard(accessKey ?? '')
  return (
    <Field label="MCP 조회키">
      <FieldRow>
        <TextInput mono readOnly name="mcp-access-key" aria-label="MCP 조회키" value={accessKey ?? ''} placeholder="아직 발급되지 않았습니다." />
        <Button icon={copied ? IconCheck : IconCopy} disabled={accessKey === null} onClick={copy}>{copied ? '복사됨' : '복사'}</Button>
        <Button variant={accessKey === null ? 'secondary' : 'danger'} disabled={busy} onClick={onRevoke}>
          {accessKey === null ? '발급' : 'Revoke'}
        </Button>
      </FieldRow>
    </Field>
  )
}

/** The personalization of the signed-in user: nick name, the two titles, the text and page of the about and working links, and the MCP key. */
export function UserSettingForm({ setting, onSaved, onBack, onSignedOut }: UserSettingFormProps) {
  const form = useUserSettingForm(setting, onSaved, onSignedOut)
  const { fields, edit } = form
  return (
    <form className="user-setting" aria-label="개인화" onSubmit={(event) => event.preventDefault()}>
      <Text variant="heading">개인화</Text>
      <TextField name="nick" label="닉네임" value={fields.nick} maxLength={NICK_MAX_LENGTH} onEdit={(nick) => edit({ nick })} />
      <TextField name="main-theme" label="표제어" value={fields.mainTheme} maxLength={THEME_MAX_LENGTH} onEdit={(mainTheme) => edit({ mainTheme })} />
      <TextField name="sub-theme" label="부제어" value={fields.subTheme} maxLength={THEME_MAX_LENGTH} onEdit={(subTheme) => edit({ subTheme })} />
      <LinkFields name="about" label="개인 설명 페이지 (about)" text={fields.aboutName} slug={fields.aboutSlug}
        onText={(aboutName) => edit({ aboutName })} onSlug={(aboutSlug) => edit({ aboutSlug: cleanSettingSlug(aboutSlug) })} />
      <LinkFields name="working" label="이력 설명 페이지 (working)" text={fields.workingName} slug={fields.workingSlug}
        onText={(workingName) => edit({ workingName })} onSlug={(workingSlug) => edit({ workingSlug: cleanSettingSlug(workingSlug) })} />
      <IdleIntervalField value={fields.idleInterval} onEdit={(idleInterval) => edit({ idleInterval })} />
      <AccessKeyField accessKey={form.accessKey} busy={form.busy} onRevoke={() => void form.renewKey(() => confirm(REVOKE_QUESTION, { danger: true }))} />
      {form.failure !== null && <Text variant="small" tone="danger" role="alert">{form.failure}</Text>}
      <div className="user-setting-actions">
        <Button icon={IconLogout} className="user-setting-sign-out" disabled={form.busy} onClick={() => void form.signOut()}>로그아웃</Button>
        <Button variant="primary" disabled={!form.canSave} onClick={() => void form.save()}>변경</Button>
        <Button onClick={onBack}>돌아가기</Button>
      </div>
    </form>
  )
}
