import type { ChangeEvent } from '~/types/api'

type Listener = (events: ChangeEvent[]) => void

// One connection to the server-sent events stream is shared by the whole application.
const listeners = new Set<Listener>()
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
      // Events sent while the connection was down are gone: an empty batch means "reload".
      lost = false
      listeners.forEach(listener => listener([]))
    }
  }
  // The browser reconnects by itself.
  source.onerror = () => {
    connected.value = false
    lost = true
  }
  source.addEventListener('change', (message) => {
    const event = JSON.parse(message.data) as ChangeEvent
    // The event carries the object, so its name is known before any listener needs it.
    if (event.data) {
      rememberNames(entityOf(event.entity), [event.data])
    }
    batch.push(event)
    // A cascading deletion reports every removed object, so the events are delivered together.
    clearTimeout(timer)
    timer = setTimeout(() => {
      const events = batch
      batch = []
      lastSync.value = new Date()
      listeners.forEach(listener => listener(events))
    }, 100)
  })
}

/** Calls the listener when other clients (or this one) change objects on the server. */
export function useChangeEvents(listener: Listener) {
  connect(useRuntimeConfig().public.apiBase)
  onMounted(() => listeners.add(listener))
  onUnmounted(() => listeners.delete(listener))
}

export function useLiveStatus() {
  connect(useRuntimeConfig().public.apiBase)
  return { connected, lastSync }
}
