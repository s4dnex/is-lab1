<script setup lang="ts">
import type { ChangeEvent } from '~/types/api'
import type { Row } from '~/utils/entities'

// The frame of every page: the menu, the state of the live connection and the notices.
// Every change that reaches this client, made here or in another window, is announced.
const route = useRoute()
const { connected, lastSync } = useLiveStatus()
const { toasts, notify, dismiss } = useToasts()
const { isOwn } = useOwnActions()
const { api } = useApi()

const links = [
  { to: '/', label: 'Labworks' },
  { to: '/coordinates', label: 'Coordinates' },
  { to: '/disciplines', label: 'Disciplines' },
  { to: '/persons', label: 'Persons' },
  { to: '/locations', label: 'Locations' },
  { to: '/operations', label: 'Operations' },
]

function isActive(to: string): boolean {
  return to === '/' ? route.path === '/' || route.path.startsWith('/labworks') : route.path.startsWith(to)
}

/** Learns the names of created and updated objects, so that the notice can name them. */
async function learnNames(events: ChangeEvent[]) {
  const wanted = events.filter(event => event.action !== 'DELETED').slice(0, 5)
  await Promise.all(wanted.map(async (event) => {
    const def = entityOf(event.entity)
    try {
      rememberNames(def, [await api<Row>(`${def.path}/${event.id}`)])
    }
    catch {
      // Deleted again in the meantime; the notice names it by its ID.
    }
  }))
}

useChangeEvents(async (events) => {
  if (events.length === 0) {
    return
  }
  await learnNames(events)
  const time = formatTime(new Date())
  for (const { root, text } of summarize(events)) {
    notify(text, { meta: `${isOwn(root.entity, root.id) ? 'In this window' : 'In another window'} · ${time}` })
  }
})
</script>

<template>
  <div class="shell">
    <header class="topbar">
      <nav
        class="topbar__nav"
        aria-label="Sections"
      >
        <NuxtLink
          v-for="link in links"
          :key="link.to"
          :to="link.to"
          class="topbar__link"
          :class="{ 'is-active': isActive(link.to) }"
          :aria-current="isActive(link.to) ? 'page' : undefined"
        >
          {{ link.label }}
        </NuxtLink>
      </nav>
      <p
        class="live"
        :class="{ 'live--off': !connected }"
      >
        <span
          class="live__dot"
          aria-hidden="true"
        />
        <!-- Only the state is announced, not every new sync time. -->
        <span class="live__label"><span role="status">{{ connected ? 'Live' : 'Offline · reconnecting' }}</span><span
          v-if="connected"
          class="live__time"
        > · synced {{ lastSync ? formatTime(lastSync) : '' }}</span></span>
      </p>
    </header>

    <main class="main">
      <slot />
    </main>

    <TransitionGroup
      tag="ul"
      name="toast"
      class="toasts"
      aria-live="polite"
    >
      <li
        v-for="toast in toasts"
        :key="toast.id"
        class="toast"
        :class="`toast--${toast.kind}`"
      >
        <span class="toast__mark">
          <AppIcon :name="toast.kind === 'error' ? 'error' : 'alert'" />
        </span>
        <p class="toast__text">
          {{ toast.text }}
          <span
            v-if="toast.meta"
            class="toast__meta"
          >{{ toast.meta }}</span>
        </p>
        <button
          class="icon-button toast__close"
          aria-label="Dismiss"
          @click="dismiss(toast.id)"
        >
          <AppIcon name="close" />
        </button>
      </li>
    </TransitionGroup>
  </div>
</template>
