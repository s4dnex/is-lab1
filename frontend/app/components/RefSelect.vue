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

const def = entities[props.entity]
// Every object of the kind, from the store: asked for once, then kept up to date by the changes.
const { rows: options, loaded } = useAll(props.entity)
const vanished = ref(false)

/** The chosen object may have been deleted by another user. */
watch([options, value], () => {
  if (loaded.value && value.value && !options.value.some(option => String(option.id) === value.value)) {
    value.value = ''
    vanished.value = true
  }
}, { immediate: true })

watch(value, () => {
  if (value.value) {
    vanished.value = false
  }
})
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
    The chosen {{ def.singular.toLowerCase() }} was deleted by another user. Choose another one.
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
