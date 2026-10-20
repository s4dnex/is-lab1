import type { EntityType } from '~/types/api'

// Changes made in this window, remembered for a few seconds so that the change event that comes
// back from the server can be told apart from a change made in another window.
const recent = new Map<string, number>()
const MEMORY = 5000

export function useOwnActions() {
  function remember(type: EntityType, id: number) {
    recent.set(`${type}:${id}`, Date.now())
  }

  function isOwn(type: EntityType, id: number): boolean {
    const at = recent.get(`${type}:${id}`)
    return at !== undefined && Date.now() - at < MEMORY
  }

  return { remember, isOwn }
}
