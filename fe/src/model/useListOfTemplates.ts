import type { TemplateList } from './Template.ts'
import { listOfTemplates } from './templateApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** Loads the templates the signed-in visitor may write from; `version` reloads them when it changes. */
export function useListOfTemplates(version: number = 0): Remote<TemplateList> {
  return useRemote(`templates-${version}`, (signal) => listOfTemplates(signal))
}
