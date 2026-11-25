<script setup lang="ts">
import type { LabWork } from '~/types/api'

// One labwork found by its ID, shown as a pass together with the objects linked to it.
const route = useRoute()
const { api } = useApi()
const { isOwn } = useOwnActions()
const id = route.params.id as string

const labWork = ref<LabWork>()
const failure = ref('')
const loading = ref(true)
const deleted = ref('')
const formOpen = ref(false)
const deleteOpen = ref(false)

async function load() {
  try {
    labWork.value = await api<LabWork>(`/api/labworks/${id}`)
    rememberNames(entities.labworks, [labWork.value])
    failure.value = ''
  }
  catch (e) {
    if (!labWork.value) {
      failure.value = (e as ApiError).message
    }
  }
  finally {
    loading.value = false
  }
}

// Another user may change or delete the labwork or the objects linked to it. The events carry
// the changed objects, so the labwork is updated from them without asking the server.
useChangeEvents((events) => {
  if (deleted.value) {
    return
  }
  // After a lost connection the missed events are unknown.
  if (events.length === 0) {
    load()
    return
  }
  // The labwork was not found: only the labwork itself can bring it back.
  if (!labWork.value) {
    if (events.some(event => event.entity === 'LABWORK' && String(event.id) === id)) {
      load()
    }
    return
  }
  const removal = events.find(event => event.entity === 'LABWORK' && String(event.id) === id && event.action === 'DELETED')
  if (removal) {
    const cause = cascadeCause(events, 'LABWORK')
    const where = isOwn('LABWORK', removal.id) || (cause && isOwn(cause.entity, cause.id)) ? 'here' : 'in another window'
    deleted.value = cause
      ? `Deleted ${where} together with ${eventTitle(cause)} at ${formatTime(new Date())}.`
      : `Deleted ${where} at ${formatTime(new Date())}.`
    return
  }
  // A deleted linked object deletes the labwork too, which the check above has seen.
  let next = labWork.value
  for (const event of events) {
    if (event.entity === 'LABWORK' && String(event.id) === id) {
      if (!event.data) {
        load()
        return
      }
      next = event.data as LabWork
    }
    else {
      next = relink(next, event)
    }
  }
  labWork.value = next
})
onMounted(load)

useHead(() => ({ title: labWork.value ? `${labWork.value.name} · Labworks` : 'Labwork' }))
</script>

<template>
  <section class="detail">
    <nav
      class="crumbs"
      aria-label="Breadcrumb"
    >
      <NuxtLink
        class="link"
        to="/"
      >
        <AppIcon name="chevron-left" />
        All labworks
      </NuxtLink>
    </nav>

    <div
      v-if="loading"
      class="board__state"
    >
      <p class="muted">
        Loading labwork #{{ id }}…
      </p>
    </div>

    <div
      v-else-if="failure"
      class="board__state"
      role="alert"
    >
      <p>{{ failure }}.</p>
      <p class="muted">
        It may have been deleted, or the ID may be mistyped.
      </p>
      <NuxtLink
        class="button"
        to="/"
      >
        Back to all labworks
      </NuxtLink>
    </div>

    <template v-else-if="labWork">
      <EntityPass
        entity="labworks"
        :row="labWork"
        :deleted="deleted || undefined"
        page
      >
        <button
          class="button button--primary"
          @click="formOpen = true"
        >
          Edit
        </button>
        <button
          class="button button--danger-quiet"
          @click="deleteOpen = true"
        >
          Delete
        </button>
      </EntityPass>
    </template>

    <EntityFormDialog
      v-model:open="formOpen"
      entity="labworks"
      :row="labWork ?? null"
      @saved="load"
    />
    <DeleteDialog
      v-model:open="deleteOpen"
      entity="labworks"
      :row="labWork ?? null"
      @deleted="navigateTo('/')"
    />
  </section>
</template>
