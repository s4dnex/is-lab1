const dateTime = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
const date = new Intl.DateTimeFormat('en-GB', { dateStyle: 'medium' })
const shortDateTime = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
const time = new Intl.DateTimeFormat('en-GB', { timeStyle: 'short' })

export function formatDateTime(value: string): string {
  return dateTime.format(new Date(value))
}

/** 20 Oct 16:47, with the year when it is not the current one. */
export function formatShortDateTime(value: string): string {
  const moment = new Date(value)
  return moment.getFullYear() === new Date().getFullYear() ? shortDateTime.format(moment) : dateTime.format(moment)
}

/** Formats a date sent as YYYY-MM-DD. */
export function formatDate(value: string): string {
  return date.format(new Date(`${value}T00:00:00`))
}

/** 16:52 */
export function formatTime(value: Date): string {
  return time.format(value)
}

/** VERY_EASY -> Very easy */
export function formatEnum(value: string): string {
  const words = value.toLowerCase().replaceAll('_', ' ')
  return words.charAt(0).toUpperCase() + words.slice(1)
}

/** ["a"] -> "a", ["a", "b"] -> "a and b", ["a", "b", "c"] -> "a, b and c" */
export function formatList(items: string[]): string {
  if (items.length <= 1) {
    return items.join('')
  }
  return `${items.slice(0, -1).join(', ')} and ${items.at(-1)}`
}
