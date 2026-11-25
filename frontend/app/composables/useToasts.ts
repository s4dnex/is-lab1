export interface Toast {
  id: number
  text: string
  /** A second line: where and when it happened. */
  meta?: string
  kind: 'change' | 'error'
}

const toasts = ref<Toast[]>([])
let nextId = 1
const LIMIT = 3

/** Short notices about changes and failures, shown in the corner of the screen. */
export function useToasts() {
  function notify(text: string, options: { meta?: string, error?: boolean } = {}) {
    const id = nextId++
    // A separate typed constant: inside `[...].slice()` the literal 'change' would widen to string.
    const toast: Toast = { id, text, meta: options.meta, kind: options.error ? 'error' : 'change' }
    toasts.value = [...toasts.value, toast].slice(-LIMIT)
    setTimeout(() => dismiss(id), 7000)
  }

  function dismiss(id: number) {
    toasts.value = toasts.value.filter(toast => toast.id !== id)
  }

  return { toasts, notify, dismiss }
}
