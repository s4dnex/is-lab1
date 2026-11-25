import type { ChangeEvent } from '~/types/api'

// The connection to the server-sent events stream, shared by the whole application. It only
// receives the change events; they are applied in one place, the store (useLiveStore).
const connected = ref(false)
/** When the client last heard from the server: the connection opened or a change arrived. */
const lastSync = ref<Date | null>(null)
let source: EventSource | null = null
let batch: ChangeEvent[] = []
let timer: ReturnType<typeof setTimeout> | undefined

function connect(baseURL: string) {
  if (source) {
    return
  }
  let lost = false
  source = new EventSource(`${baseURL}/api/events`)
  source.onopen = () => {
    connected.value = true
    lastSync.value = new Date()
    if (lost) {
      lost = false
      reloadAll()
    }
  }
  // The browser reconnects by itself.
  source.onerror = () => {
    connected.value = false
    lost = true
  }
  source.addEventListener('change', (message) => {
    batch.push(JSON.parse(message.data) as ChangeEvent)
    // A cascading deletion reports every removed object, so the events are applied together.
    clearTimeout(timer)
    timer = setTimeout(() => {
      const events = batch
      batch = []
      lastSync.value = new Date()
      applyChanges(events)
    }, 100)
  })
}

export function useLiveStatus() {
  connect(useRuntimeConfig().public.apiBase)
  return { connected, lastSync }
}
