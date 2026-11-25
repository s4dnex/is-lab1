<script setup lang="ts">
import type { EntityKey, Row } from '~/utils/entities'

// A select filled with the objects of one kind that already exist on the server.
// The default slot is the tip of the field, shown next to the select.
const props = defineProps<{
  entity: EntityKey
  /** Text of the empty option. */
  placeholder: string
  /** Replaces the default name of an object. */
  label?: (row: Row) => string
  invalid?: boolean
  required?: boolean
  describedby?: string
  id?: string
}>()
const value = defineModel<string>({ required: true })

const { fetchAll } = useApi()
const def = entities[props.entity]
const options = ref<Row[]>([])
const loaded = ref(false)
const vanished = ref(false)

async function load() {
  try {
    options.value = await fetchAll<Row>(def.path)
    rememberNames(def, options.value)
    loaded.value = true
    checkChosen()
  }
  catch {
    options.value = []
  }
}

/** The chosen object may have been deleted by another user. */
function checkChosen() {
  if (value.value && !options.value.some(option => String(option.id) === value.value)) {
    value.value = ''
    vanished.value = true
  }
}

watch(value, () => {
  if (value.value) {
    vanished.value = false
  }
})

// The options are loaded once; the change events carry the changed objects, so they are
// applied here without asking the server again.
useChangeEvents((events) => {
  // After a lost connection the missed events are unknown.
  if (events.length === 0 || !loaded.value) {
    load()
    return
  }
  let next = options.value
  for (const event of events) {
    if (event.entity === def.event) {
      if (event.action === 'DELETED') {
        next = next.filter(option => option.id !== event.id)
      }
      else if (event.data) {
        next = upsertById(next, event.data)
      }
      else {
        load()
        return
      }
    }
    else {
      // An option may show a linked object, e.g. the discipline of a labwork. A deleted linked
      // object takes the objects that refer to it along, in events of their own.
      next = next.map(option => relink(option, event))
    }
  }
  if (next !== options.value) {
    options.value = next
    checkChosen()
  }
})
onMounted(load)
</script>

<template>
  <div class="field__control">
    <select
      :id="id"
      v-model="value"
      class="input"
      :aria-invalid="invalid"
      :aria-required="required"
      :aria-describedby="describedby"
    >
      <option value="">
        {{ placeholder }}
      </option>
      <option
        v-for="option in options"
        :key="option.id"
        :value="String(option.id)"
      >
        {{ (label ?? (row => optionLabel(def, row)))(option) }}
      </option>
    </select>
    <slot />
  </div>
  <p
    v-if="vanished"
    class="field__note field__note--change"
    role="status"
  >
    The chosen {{ def.singular.toLowerCase() }} was deleted in another window. Choose another one.
  </p>
  <p
    v-else-if="loaded && options.length === 0"
    class="field__note"
  >
    No {{ def.plural.toLowerCase() }} yet.
    <NuxtLink
      class="link link--inline"
      :to="`/${def.key}`"
    >Create one in {{ def.plural }}</NuxtLink>
    first.
  </p>
</template>
