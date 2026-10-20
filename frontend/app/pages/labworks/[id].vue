<script setup lang="ts">
import type { LabWork } from '~/types/api'

// One lab work found by its ID, shown as a pass together with the objects linked to it.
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

// Another user may change or delete the lab work or the objects linked to it.
useChangeEvents((events) => {
  const removal = events.find(event => event.entity === 'LAB_WORK' && String(event.id) === id && event.action === 'DELETED')
  if (removal && labWork.value) {
    const cause = cascadeCause(events, 'LAB_WORK')
    const where = isOwn('LAB_WORK', removal.id) || (cause && isOwn(cause.entity, cause.id)) ? 'here' : 'in another window'
    deleted.value = cause
      ? `Deleted ${where} together with ${eventTitle(cause)} at ${formatTime(new Date())}.`
      : `Deleted ${where} at ${formatTime(new Date())}.`
    return
  }
  if (!deleted.value) {
    load()
  }
})
onMounted(load)

useHead(() => ({ title: labWork.value ? `${labWork.value.name} · Lab works` : 'Lab work' }))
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
        All lab works
      </NuxtLink>
    </nav>

    <div
      v-if="loading"
      class="board__state"
    >
      <p class="muted">
        Loading lab work #{{ id }}…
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
        Back to all lab works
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
          Edit lab work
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
