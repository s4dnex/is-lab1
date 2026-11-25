<script setup lang="ts">
import type { CascadeGroup, EntityKey, Row } from '~/utils/entities'

// The window that asks before an object is deleted and lists every object the deletion
// cascades to.
const props = defineProps<{
  entity: EntityKey
  row: Row | null
}>()
const open = defineModel<boolean>('open', { required: true })
const emit = defineEmits<{ deleted: [row: Row] }>()

const { api } = useApi()
const { notify } = useToasts()
const { remember } = useOwnActions()
const { connected } = useLiveStatus()
const def = entities[props.entity]

const failure = ref('')
const deleting = ref(false)

// The objects the deletion takes along, worked out from every object of the dependent kinds in
// the store. Those are asked for the first time the window is opened.
const sources = Object.fromEntries((def.dependents ?? [])
  .map(kind => [kind.entity, useAll(kind.entity, { immediate: false })]))

/** Null while the objects of the dependent kinds are being loaded. */
const cascade = computed<CascadeGroup[] | null>(() => {
  if (!def.dependents || !props.row) {
    return []
  }
  if (Object.values(sources).some(source => !source.loaded.value)) {
    return null
  }
  return dependentsOf(def, props.row.id, entity => sources[entity]!.rows.value)
})

const removed = computed(() => (cascade.value ?? []).filter(group => group.rows.length > 0))
const removedCount = computed(() => removed.value.reduce((sum, group) => sum + group.rows.length, 0))

watch(open, (isOpen) => {
  failure.value = ''
  if (isOpen) {
    Object.values(sources).forEach(source => source.load())
  }
})

/** The objects this one refers to: they are not deleted with it. */
const kept = computed(() => (props.row ? def.segments(props.row).slice(1)
  .filter(segment => segment.id !== undefined)
  .map(segment => segment.title.toLowerCase()) : []))

function groupLabel(group: CascadeGroup): string {
  const kind = entities[group.entity]
  return `${group.rows.length} ${(group.rows.length === 1 ? kind.singular : kind.plural).toLowerCase()}`
}

async function remove() {
  const row = props.row!
  deleting.value = true
  try {
    remember(def.event, row.id)
    await api(`${def.path}/${row.id}`, { method: 'DELETE' })
    // The notice comes with the change event; without the live connection it is shown here.
    if (!connected.value) {
      notify(`${titleOf(def, row)} deleted`, 'deleted', `By you · ${formatTime(new Date())}`)
    }
    emit('deleted', row)
    open.value = false
  }
  catch (e) {
    failure.value = (e as ApiError).message
  }
  finally {
    deleting.value = false
  }
}
</script>

<template>
  <AppDialog
    v-model:open="open"
    :title="row ? `Delete ${titleOf(def, row, true)}?` : 'Delete'"
  >
    <div class="dialog__body">
      <p>
        It will be removed for every user.
      </p>

      <div
        class="cascade"
        aria-live="polite"
      >
        <p
          v-if="cascade === null"
          class="muted"
        >
          Checking what depends on it…
        </p>
        <template v-else-if="removed.length > 0">
          <p class="cascade__head">
            <AppIcon name="error" />
            Also deleted: {{ formatList(removed.map(groupLabel)) }}
          </p>
          <ul class="cascade__list">
            <template
              v-for="group in removed"
              :key="group.entity"
            >
              <li
                v-for="dependent in group.rows.slice(0, 8)"
                :key="`${group.entity}-${dependent.id}`"
              >
                {{ entities[group.entity].singular }}
                <span class="mono">#{{ dependent.id }}</span>
                {{ entities[group.entity].name(dependent) }}
              </li>
              <li
                v-if="group.rows.length > 8"
                class="muted"
              >
                and {{ group.rows.length - 8 }} more
              </li>
            </template>
          </ul>
        </template>
        <p
          v-else
          class="muted"
        >
          Nothing else depends on it, so nothing else is deleted.
        </p>
        <p
          v-if="cascade !== null && kept.length > 0"
          class="muted"
        >
          The {{ formatList(kept) }} it refers to {{ kept.length === 1 ? 'stays' : 'stay' }}.
        </p>
      </div>

      <p
        v-if="failure"
        class="form__failure"
        role="alert"
      >
        {{ failure }}
      </p>
    </div>
    <div class="dialog__actions">
      <button
        class="button"
        type="button"
        data-autofocus
        @click="open = false"
      >
        Cancel
      </button>
      <button
        class="button button--danger"
        type="button"
        :disabled="deleting || cascade === null"
        @click="remove"
      >
        {{ removedCount > 0 ? `Delete ${removedCount + 1} objects` : 'Delete' }}
      </button>
    </div>
  </AppDialog>
</template>
