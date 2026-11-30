import type { TemplateList } from './Template.ts'
import { listOfTemplates } from './templateApi.ts'
import { type Remote, useRemote } from './useRemote.ts'

/** Loads the templates the signed-in visitor may write from: their own, then the published ones of others. */
export function useListOfTemplates(): Remote<TemplateList> {
  return useRemote('templates', (signal) => listOfTemplates(signal))
}
