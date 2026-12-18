import { requestJson } from './apiClient.ts'
import type { MenuList } from './Menu.ts'

const MENUS_PATH = '/public/api/v1/menus'

/**
 * Calls `GET /public/api/v1/menus` (operationId: listOfMenus) with the session cookie, so a signed-in visitor gets their own
 * placeholders filled in. A failure rejects; the caller keeps the built-in menu.
 */
export async function listOfMenus(signal?: AbortSignal): Promise<MenuList> {
  return requestJson<MenuList>(MENUS_PATH, { signal, credentials: 'include' })
}
