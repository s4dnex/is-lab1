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
    // The chosen object may have been deleted by another user.
    if (value.value && !options.value.some(option => String(option.id) === value.value)) {
      value.value = ''
      vanished.value = true
    }
  }
  catch {
    options.value = []
  }
}

watch(value, () => {
  if (value.value) {
    vanished.value = false
  }
})

useChangeEvents((events) => {
  if (events.length === 0 || events.some(event => def.reloadOn.includes(event.entity))) {
    load()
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
