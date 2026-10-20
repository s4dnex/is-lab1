import type { ChangeEvent, EntityType } from '~/types/api'

// Turns a batch of change events into sentences: one per object that was created, updated or
// deleted on purpose, with the objects removed by a cascade named in the same sentence.

/** A deletion of a higher kind cascades to the lower kinds. */
const RANK: Record<EntityType, number> = {
  LOCATION: 3,
  PERSON: 2,
  COORDINATES: 2,
  DISCIPLINE: 2,
  LAB_WORK: 1,
}

export interface ChangeSummary {
  /** The event of the object the change was made to. */
  root: ChangeEvent
  text: string
}

function named(type: EntityType, id: number): string {
  const name = knownName(type, id)
  return name ? `#${id} ${name}` : `#${id}`
}

/** "Person #1 · Anna Volkova", or "Person #1" when the name is not known. */
export function eventTitle(event: ChangeEvent): string {
  const def = entityOf(event.entity)
  const name = knownName(event.entity, event.id)
  return name ? `${def.singular} #${event.id} · ${name}` : `${def.singular} #${event.id}`
}

/** The kind of an object that was deleted because another object was: "with Person #1". */
export function cascadeCause(events: ChangeEvent[], type: EntityType): ChangeEvent | undefined {
  const roots = deletionRoots(events)
  return roots.find(root => RANK[root.entity] > RANK[type])
}

function deletionRoots(events: ChangeEvent[]): ChangeEvent[] {
  const deleted = events.filter(event => event.action === 'DELETED')
  const top = Math.max(...deleted.map(event => RANK[event.entity]))
  return deleted.filter(event => RANK[event.entity] === top)
}

export function summarize(events: ChangeEvent[]): ChangeSummary[] {
  const summaries: ChangeSummary[] = []

  const deleted = events.filter(event => event.action === 'DELETED')
  if (deleted.length > 0) {
    const roots = deletionRoots(events)
    const rest = deleted.filter(event => !roots.includes(event))
    roots.forEach((root, index) => {
      let text = `${eventTitle(root)} deleted`
      // The removed objects are named once, after the first root.
      if (index === 0 && rest.length > 0) {
        const groups = [...new Set(rest.map(event => event.entity))].map((type) => {
          const def = entityOf(type)
          const ids = rest.filter(event => event.entity === type).map(event => named(type, event.id))
          const kind = (ids.length === 1 ? def.singular : def.plural).toLowerCase()
          return `${kind} ${formatList(ids)}`
        })
        text += `, together with ${formatList(groups)}`
      }
      summaries.push({ root, text })
    })
  }

  for (const event of events) {
    if (event.action === 'CREATED') {
      summaries.push({ root: event, text: `${eventTitle(event)} created` })
    }
    else if (event.action === 'UPDATED') {
      summaries.push({ root: event, text: `${eventTitle(event)} updated` })
    }
  }
  return summaries
}
