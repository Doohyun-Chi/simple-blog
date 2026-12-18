import { BUILTIN_MENUS } from './builtinMenu.ts'
import type { MenuItem } from './Menu.ts'
import { listOfMenus } from './menuApi.ts'
import { useRemote } from './useRemote.ts'

/**
 * The header menu: the built-in anonymous one at once, then the answer of `listOfMenus` when it comes. If the request fails the
 * built-in menu stays (fe/DESIGN.md, 내장 Anonymous 메뉴; D-4).
 */
export function useMenus(): MenuItem[] {
  const menus = useRemote('menus', (signal) => listOfMenus(signal))
  return menus.state === 'loaded' ? menus.value.menus : BUILTIN_MENUS
}
