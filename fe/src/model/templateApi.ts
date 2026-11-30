import { apiUrl, requestJson } from './apiClient.ts'
import { csrfHeaders } from './csrfToken.ts'
import type { TemplateInput, TemplateList, TemplatePost, TemplatePostInput, TemplateSummary, TemplateUpdate } from './Template.ts'

const TEMPLATES_PATH = '/public/api/v1/templates'

const MEDIA_PATH = '/public/api/v1/media'

/** Calls `GET /public/api/v1/templates` (operationId: listOfTemplates). Only a signed-in visitor has templates. */
export function listOfTemplates(signal?: AbortSignal): Promise<TemplateList> {
  return requestJson<TemplateList>(TEMPLATES_PATH, { signal, credentials: 'include' })
}

/** Calls `POST /public/api/v1/templates` (operationId: createTemplate): a draft template, empty or a copy of a post. */
export function createTemplate(input: TemplateInput, signal?: AbortSignal): Promise<TemplateSummary> {
  return requestJson<TemplateSummary>(TEMPLATES_PATH, jsonRequest('POST', input, signal))
}

/** Calls `PUT /public/api/v1/templates/{slug}` (operationId: updateTemplate): the name and purpose of the visitor's template. */
export function updateTemplate(slug: string, update: TemplateUpdate, signal?: AbortSignal): Promise<TemplateSummary> {
  return requestJson<TemplateSummary>(`${TEMPLATES_PATH}/${encodeURIComponent(slug)}`, jsonRequest('PUT', update, signal))
}

/**
 * Calls `POST /public/api/v1/templates/{slug}/post` (operationId: createPostOfTemplate): the template copied, images included,
 * for a new post with this title and slug. No post is made until the writer saves it.
 */
export function createPostOfTemplate(slug: string, input: TemplatePostInput, signal?: AbortSignal): Promise<TemplatePost> {
  return requestJson<TemplatePost>(`${TEMPLATES_PATH}/${encodeURIComponent(slug)}/post`, jsonRequest('POST', input, signal))
}

/**
 * Deletes the media items copied for a post that was never saved, with `DELETE /public/api/v1/media/{slug}` (operationId:
 * deleteMedia). The requests are kept alive, so they go out even while the page is being left; failures are only logged.
 */
export function discardCopiedMedia(slugs: string[]): void {
  for (const slug of slugs) {
    fetch(apiUrl(`${MEDIA_PATH}/${encodeURIComponent(slug)}`), {
      method: 'DELETE',
      headers: csrfHeaders(),
      credentials: 'include',
      keepalive: true,
    }).catch((error: unknown) => console.error(error))
  }
}

/** A write rides on the session cookie, and the backend wants the CSRF token it published echoed in a header. */
function jsonRequest(method: string, body: object, signal?: AbortSignal): RequestInit {
  const headers = { 'Content-Type': 'application/json', ...csrfHeaders() }
  return { method, headers, body: JSON.stringify(body), credentials: 'include', signal }
}
