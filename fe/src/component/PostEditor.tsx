import {
  BlockTypeSelect,
  BoldItalicUnderlineToggles,
  type CodeBlockEditorDescriptor,
  CodeToggle,
  CreateLink,
  InsertCodeBlock,
  InsertTable,
  ListsToggle,
  MDXEditor,
  addTopAreaChild$,
  UndoRedo,
  codeBlockPlugin,
  codeMirrorPlugin,
  diffSourcePlugin,
  headingsPlugin,
  imagePlugin,
  linkDialogPlugin,
  linkPlugin,
  listsPlugin,
  markdownShortcutPlugin,
  quotePlugin,
  realmPlugin,
  searchPlugin,
  tablePlugin,
  thematicBreakPlugin,
  toolbarPlugin,
} from '@mdxeditor/editor'
import '@mdxeditor/editor/style.css'
import { type FC, useMemo, useState } from 'react'
import {
  type EditRights,
  EMPTY_POST,
  FULL_EDIT_RIGHTS,
  POST_HASH_TAGS_MAX_LENGTH,
  type PostInput,
  type PostStarter,
  PostType,
} from '../model/Post.ts'
import { FullScreenContext } from '../model/FullScreen.ts'
import { Hotkeys, useHotkeys } from '../model/hotkeys.ts'
import { ReplacedMediaContext } from '../model/ReplacedMedia.ts'
import { contentPath } from '../model/routePath.ts'
import { uploadFailureText } from '../model/Media.ts'
import { mediaFileUrl, uploadImage } from '../model/mediaApi.ts'
import { useBodyFocusOnOpen, useBodyFocusOnTab, useTitleFocus } from '../model/useEditorFocus.ts'
import { useEditConflict } from '../model/useEditConflict.ts'
import { usePostDraft } from '../model/usePostDraft.ts'
import type { CircleLinkState } from '../model/useCircleLink.ts'
import type { PostVersionHandle } from '../model/usePostVersion.ts'
import { useTemplateMaking } from '../model/useTemplateMaking.ts'
import type { RemoveResult, SaveState } from '../model/useSavePost.ts'
import type { CoeditSetting } from '../model/circlePostApi.ts'
import type { TemplateInfo } from '../model/useTemplateSave.ts'
import { EditConflict } from './EditConflict.tsx'
import { FullScreenToggle } from './FullScreenToggle.tsx'
import { PostEditorField } from './PostEditorField.tsx'
import { PostEditorIntegrations } from './PostEditorIntegrations.tsx'
import { CircleNote, PostEditorCoedit } from './PostEditorCircle.tsx'
import { FieldHint } from './PostEditorNotes.tsx'
import { PostEditorSlugLine } from './PostEditorSlugLine.tsx'
import { PostEditorTitleLine } from './PostEditorTitleLine.tsx'
import { TemplateInfoFields } from './TemplateInfoFields.tsx'
import { TemplateMaking } from './TemplateMaking.tsx'
import { ViewModeToggle } from './ViewModeToggle.tsx'
import { EditorSearchBar } from './EditorSearchBar.tsx'
import { EditorSearchToggle } from './EditorSearchToggle.tsx'
import { EditorToc } from './EditorToc.tsx'
import { DrawioImageToolbar } from './DrawioImageToolbar.tsx'
import { InsertDrawio } from './InsertDrawio.tsx'
import { MediaPanel } from './MediaPanel.tsx'
import { PostLinkDialog } from './PostLinkDialog.tsx'
import { InsertMermaid, MermaidCodeBlockEditor } from './MermaidCodeBlockEditor.tsx'
import './PostEditor.css'

const CODE_LANGUAGES = {
  '': '일반 텍스트',
  java: 'Java',
  ts: 'TypeScript',
  tsx: 'TSX',
  css: 'CSS',
  sql: 'SQL',
  sh: 'Shell',
  json: 'JSON',
  yaml: 'YAML',
  mermaid: 'Mermaid',
}

/** A ```mermaid block is edited with its diagram drawn under the source; it outranks the plain code editor (priority 1). */
const MERMAID_CODE_BLOCK: CodeBlockEditorDescriptor = {
  priority: 10,
  match: (language) => language === 'mermaid',
  Editor: MermaidCodeBlockEditor,
}

/** The search bar under the toolbar; the searchPlugin finds and replaces, but has no bar of its own. */
const searchBarPlugin = realmPlugin({
  init: (realm) => realm.pub(addTopAreaChild$, EditorSearchBar),
})

/**
 * Plugins for the body editor: Markdown formatting, links, images and code blocks, and a toolbar for them. An image
 * picked in the toolbar, dropped on the editor or pasted is sent to the backend as it is, which gives it a unique slug
 * from its file name; `onImageFailed` hears why one was not sent.
 */
function editorPlugins(onImageFailed: (error: unknown) => void) {
  async function uploadedImageUrl(file: File): Promise<string> {
    try {
      return mediaFileUrl(await uploadImage(file))
    } catch (error: unknown) {
      console.error(error)
      onImageFailed(error)
      throw error
    }
  }

  return [
    headingsPlugin(),
    listsPlugin(),
    quotePlugin(),
    thematicBreakPlugin(),
    tablePlugin(),
    linkPlugin(),
    linkDialogPlugin({ LinkDialog: PostLinkDialog }),
    // imagePlugin types EditImageToolbar as taking no props, yet renders it with the image's props, as its own
    // editImageToolbarComponent$ cell (FC<EditImageToolbarProps>) says; hence the cast.
    imagePlugin({ imageUploadHandler: uploadedImageUrl, EditImageToolbar: DrawioImageToolbar as FC }),
    codeBlockPlugin({ defaultCodeBlockLanguage: '', codeBlockEditorDescriptors: [MERMAID_CODE_BLOCK] }),
    codeMirrorPlugin({ codeBlockLanguages: CODE_LANGUAGES }),
    diffSourcePlugin({ viewMode: 'rich-text' }),
    markdownShortcutPlugin(),
    toolbarPlugin({
      toolbarContents: () => (
        <>
          <ViewModeToggle>
            <UndoRedo />
            <BlockTypeSelect />
            <BoldItalicUnderlineToggles />
            <CodeToggle />
            <ListsToggle />
            <CreateLink />
            <MediaPanel />
            <InsertTable />
            <InsertCodeBlock />
            <InsertMermaid />
            <InsertDrawio />
          </ViewModeToggle>
          <EditorSearchToggle />
          <EditorToc />
          <FullScreenToggle />
        </>
      ),
    }),
    searchPlugin(),
    searchBarPlugin(),
  ]
}

interface PostEditorProps {
  /** Where the last save stands. */
  saveState: SaveState
  /** Saves the post: the first call creates a draft, later calls update it. Answers whether it was saved. */
  onSave: (input: PostInput) => Promise<boolean>
  /** Deletes the post saved so far. Answers how that ended. */
  onRemove: () => Promise<RemoveResult>
  /** The post to revise. Without it the editor starts empty. */
  initial?: PostInput
  /** Where the post is read, for the 보기 link. Defaults to a post. */
  contentType?: PostType
  /** For a new post: the title and slug it starts with, as for the review of a book. Ignored when `initial` is given. */
  starter?: PostStarter
  /** For a new post: the slug of the template to start from at once. Ignored when `initial` is given. */
  initialTemplate?: string
  /** For a template: its purpose, shown with the 템플릿 label above the title. */
  templateInfo?: TemplateInfo
  /** The circle state of the post: its id and stored status once saved. */
  circle: CircleLinkState
  /** The rights of the visitor over the post; omitted for a new post, a template or a page, which the author has in full. */
  rights?: EditRights
  /** The co-editing setting of a post linked to exactly one circle; omitted otherwise. */
  coedit?: CoeditSetting
  /** The version of the post the editor has read, which saves carry and move on. */
  postVersion: PostVersionHandle
  /** Minutes without a key after which the editor is idle and checks the post's version at the next key. */
  idleMinutes: number
}

/**
 * The writing area from fe/DESIGN.md: the title with the save and publish buttons beside it, the slug, the MDX body
 * filling the rest, and the hashtags on the last line. The title and slug limits appear as placeholders only; the
 * backend refuses longer ones. The slug is limited to the characters the spec allows as it is typed. 공개 saves
 * the post as published, 공개 취소 takes it back to draft and 삭제 deletes it, both after asking. The hashtags are typed
 * with or without # and sent as the comma separated stored text. A new post opens with the focus in the title, which the tab key
 * takes on to the template button, the slug and the body, not the toolbar buttons; choosing a template puts it back in
 * the title. A saved post opens with the focus in the body.
 * What the post holds and what the buttons do lives in usePostDraft.
 */
export function PostEditor(props: PostEditorProps) {
  const { saveState, onSave, onRemove, initial, contentType = PostType.POST, starter, initialTemplate, templateInfo } = props
  const { postVersion, idleMinutes } = props
  const link = props.circle
  const rights = props.rights ?? FULL_EDIT_RIGHTS
  const circle = link.linkedSlug ?? (initial === undefined ? link.defaultSlug : null)
  const draft = usePostDraft({ initial: initial ?? { ...EMPTY_POST, ...starter }, existing: initial !== undefined, circle, saveState,
    onSave, onRemove })
  const [fullScreen, updateFullScreen] = useState(false)
  const [imageNote, updateImageNote] = useState<string | null>(null)
  const conflict = useEditConflict({ saveState, draft, postVersion, idleMinutes })
  const plugins = useMemo(() => editorPlugins((error) => updateImageNote(uploadFailureText(error))), [])
  useHotkeys([
    [Hotkeys.SAVE, () => draft.canSave && void draft.save()],
    [Hotkeys.FULL_SCREEN, () => updateFullScreen((on) => !on)],
    [Hotkeys.TOGGLE_VIEW, () => initial !== undefined && window.location.assign(contentPath(contentType, draft.savedSlug))],
  ])
  const { title: titleInput, focusTitle } = useTitleFocus()
  const { editor: bodyEditor, onFocusCapture: focusBodyOnTab } = useBodyFocusOnTab()
  useBodyFocusOnOpen(bodyEditor, initial !== undefined)
  const making = useTemplateMaking({ title: draft.title, savedSlug: draft.savedSlug, unsaved: draft.unsaved, save: draft.save })
  return (
    <FullScreenContext value={{ on: fullScreen, toggle: () => updateFullScreen((on) => !on) }}>
      <form className={fullScreen ? 'post-editor post-editor-full-screen' : 'post-editor'} aria-label="글 작성"
        onSubmit={(event) => event.preventDefault()} onKeyDown={conflict.activity}
        onFocusCapture={focusBodyOnTab}>
        <EditConflict conflict={conflict} mine={draft.content} />
        <TemplateInfoFields info={templateInfo} />
        <PostEditorTitleLine draft={draft} saveState={saveState} contentType={contentType} isNew={initial === undefined}
          initialTemplate={initialTemplate} titleInput={titleInput} focusTitle={focusTitle} making={making}
          publishLocked={draft.multiCircle || !rights.canManage || !rights.canRemove} rights={rights}
          circleNote={<CircleNote contentType={contentType} circle={draft.circle} multiCircle={draft.multiCircle}
            saved={draft.exists} onChoose={draft.chooseCircle} published={draft.published} author={rights.canRemove} slug={draft.savedSlug}
            unsaved={draft.unsaved} readVersion={postVersion.current} />} />
        <PostEditorCoedit contentType={contentType} link={link} coedit={props.coedit} />
        <TemplateMaking making={making} />
        <PostEditorSlugLine draft={draft} postVersion={postVersion} disabled={!rights.canManage} />
        <ReplacedMediaContext value={draft.replaceMedia}>
          <MDXEditor
            ref={bodyEditor}
            key={draft.filled}
            className="post-editor-body mdxeditor-full-height"
            contentEditableClassName="post-editor-content"
            markdown={draft.content}
            onChange={(value, normalized) => {
              if (normalized) {
                draft.normalize(value)
                return
              }
              draft.editContent(value)
              updateImageNote(null)
            }}
            placeholder="본문"
            plugins={plugins}
          />
        </ReplacedMediaContext>
        {imageNote !== null && <FieldHint note={imageNote} />}
        <PostEditorField
          name="hashtags"
          label="해시태그"
          placeholder={`#해시태그, 쉼표로 구분 (최대 ${POST_HASH_TAGS_MAX_LENGTH}자)`}
          value={draft.typedTags}
          onEdit={draft.editTags}
          disabled={!rights.canManage}
        />
        <PostEditorIntegrations contentType={contentType} canEdit={rights.canRemove} connected={draft.connected}
          saved={draft.savedIntegrations} savedSlug={draft.savedSlug} exists={draft.exists} onReplace={draft.replaceIntegrations} />
      </form>
    </FullScreenContext>
  )
}
