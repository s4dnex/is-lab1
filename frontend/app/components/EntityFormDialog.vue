<script setup lang="ts">
import type { EntityKey, FieldDef, Row } from '~/utils/entities'
import type { FormValues } from '~/utils/validation'

// The window that creates an object (`row` is null) or updates an existing one.
// A required field has an asterisk at its label; the other rules of a field are in a tip shown
// while the field is hovered or focused. A broken rule is shown under the field.
const props = defineProps<{
  entity: EntityKey
  row: Row | null
}>()
const open = defineModel<boolean>('open', { required: true })
const emit = defineEmits<{ saved: [row: Row] }>()

const { api } = useApi()
const { notify } = useToasts()
const { remember, isOwn } = useOwnActions()
const { connected } = useLiveStatus()
const def = entities[props.entity]
const formId = useId()

const values = ref<FormValues>({})
const errors = ref<Record<string, string>>({})
const failure = ref('')
const saving = ref(false)
/** What happened to the object in another window while the form was open. */
const remote = ref<'updated' | 'deleted' | null>(null)
/** The object as the last update event brought it. */
let latest: Row | null = null

watch(open, (isOpen) => {
  if (isOpen) {
    values.value = toFormValues(def.fields, props.row)
    errors.value = {}
    failure.value = ''
    remote.value = null
    latest = null
  }
})

useChangeEvents((events) => {
  const row = props.row
  if (!open.value || !row) {
    return
  }
  if (events.length === 0) {
    // Updates may have been missed while the connection was lost.
    latest = null
    return
  }
  const own = events.filter(event => event.entity === def.event && event.id === row.id)
  if (own.some(event => event.action === 'DELETED')) {
    remote.value = 'deleted'
  }
  else if (own.some(event => event.action === 'UPDATED') && !isOwn(def.event, row.id)) {
    latest = own.findLast(event => event.data)?.data ?? null
    remote.value = 'updated'
  }
})

async function reloadValues() {
  try {
    // The event carried the object; without it (e.g. after a lost connection) it is asked for.
    const fresh = latest ?? await api<Row>(`${def.path}/${props.row!.id}`)
    latest = null
    values.value = toFormValues(def.fields, fresh)
    errors.value = {}
    remote.value = null
  }
  catch {
    remote.value = 'deleted'
  }
}

function inputId(field: FieldDef) {
  return `${formId}-${field.key}`
}

function tipId(field: FieldDef) {
  return `${formId}-${field.key}-tip`
}

function errorId(field: FieldDef) {
  return `${formId}-${field.key}-error`
}

/** The tip and the error of the field, read out together with the field. */
function describedBy(field: FieldDef): string | undefined {
  const ids = [ruleHint(field) ? tipId(field) : '', field.key in errors.value ? errorId(field) : '']
  return ids.filter(Boolean).join(' ') || undefined
}

async function focusFirstError() {
  await nextTick()
  const first = def.fields.find(field => field.key in errors.value)
  if (first) {
    document.getElementById(inputId(first))?.focus()
  }
}

async function submit() {
  failure.value = ''
  errors.value = validate(def.fields, values.value)
  if (Object.keys(errors.value).length > 0) {
    focusFirstError()
    return
  }
  saving.value = true
  try {
    const body = toRequest(def.fields, values.value)
    if (props.row) {
      remember(def.event, props.row.id)
    }
    const saved = props.row
      ? await api<Row>(`${def.path}/${props.row.id}`, { method: 'PUT', body })
      : await api<Row>(def.path, { method: 'POST', body })
    remember(def.event, saved.id)
    rememberNames(def, [saved])
    // The notice comes with the change event; without the live connection it is shown here.
    if (!connected.value) {
      notify(`${titleOf(def, saved)} ${props.row ? 'updated' : 'created'}`, { meta: 'In this window' })
    }
    emit('saved', saved)
    open.value = false
  }
  catch (e) {
    const error = e as ApiError
    errors.value = error.fields
    // A failure that is not about one of the fields is shown above the buttons.
    if (!def.fields.some(field => field.key in error.fields)) {
      failure.value = error.message
    }
    focusFirstError()
  }
  finally {
    saving.value = false
  }
}
</script>

<template>
  <AppDialog
    v-model:open="open"
    wide
    :title="row ? `Edit ${titleOf(def, row, true)}` : `New ${def.singular.toLowerCase()}`"
  >
    <form
      class="form"
      novalidate
      @submit.prevent="submit"
    >
      <div class="dialog__body">
        <p
          v-if="remote === 'updated'"
          class="banner"
          role="status"
        >
          <AppIcon name="alert" />
          <span>Changed in another window while you were editing. Saving overwrites that change.</span>
          <button
            class="link"
            type="button"
            @click="reloadValues"
          >
            Load the new values
          </button>
        </p>
        <p
          v-else-if="remote === 'deleted'"
          class="banner banner--danger"
          role="alert"
        >
          <AppIcon name="error" />
          <span>Deleted in another window. It can no longer be saved.</span>
        </p>

        <div class="form__grid">
          <div
            v-for="field in def.fields"
            :key="field.key"
            class="field"
            :class="{ 'field--wide': field.wide, 'is-invalid': field.key in errors }"
          >
            <label
              class="field__label"
              :for="inputId(field)"
            >
              {{ field.label }}<span
                v-if="field.required"
                class="field__required"
                aria-hidden="true"
              >*</span>
            </label>

            <RefSelect
              v-if="field.type === 'ref'"
              :id="inputId(field)"
              v-model="values[field.key]!"
              :entity="field.ref!"
              :placeholder="field.required ? 'Choose' : 'None'"
              :invalid="field.key in errors"
              :required="field.required"
              :describedby="describedBy(field)"
            >
              <p
                v-if="ruleHint(field)"
                :id="tipId(field)"
                class="field__tip"
                role="tooltip"
              >
                {{ ruleHint(field) }}
              </p>
            </RefSelect>
            <div
              v-else
              class="field__control"
            >
              <select
                v-if="field.type === 'enum'"
                :id="inputId(field)"
                v-model="values[field.key]"
                class="input"
                :aria-invalid="field.key in errors"
                :aria-required="field.required"
                :aria-describedby="describedBy(field)"
              >
                <option value="">
                  {{ field.required ? 'Choose' : 'None' }}
                </option>
                <option
                  v-for="option in field.options"
                  :key="option"
                  :value="option"
                >
                  {{ formatEnum(option) }}
                </option>
              </select>
              <textarea
                v-else-if="field.type === 'textarea'"
                :id="inputId(field)"
                v-model="values[field.key]"
                class="input"
                rows="3"
                :aria-invalid="field.key in errors"
                :aria-required="field.required"
                :aria-describedby="describedBy(field)"
              />
              <input
                v-else
                :id="inputId(field)"
                v-model="values[field.key]"
                class="input"
                :class="{ mono: field.type === 'integer' || field.type === 'number' }"
                :type="field.type === 'date' ? 'date' : 'text'"
                :inputmode="field.type === 'integer' ? 'numeric' : field.type === 'number' ? 'decimal' : undefined"
                autocomplete="off"
                :aria-invalid="field.key in errors"
                :aria-required="field.required"
                :aria-describedby="describedBy(field)"
              >
              <p
                v-if="ruleHint(field)"
                :id="tipId(field)"
                class="field__tip"
                role="tooltip"
              >
                {{ ruleHint(field) }}
              </p>
            </div>

            <p
              v-if="field.key in errors"
              :id="errorId(field)"
              class="field__error"
            >
              {{ field.label }} {{ errors[field.key] }}.
            </p>
          </div>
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
        <p
          v-if="Object.keys(errors).length > 0"
          class="dialog__summary"
          role="alert"
        >
          {{ Object.keys(errors).length === 1 ? 'One field needs' : `${Object.keys(errors).length} fields need` }} a fix.
        </p>
        <button
          class="button"
          type="button"
          @click="open = false"
        >
          Cancel
        </button>
        <button
          class="button button--primary"
          type="submit"
          :disabled="saving || remote === 'deleted'"
        >
          {{ row ? 'Save changes' : 'Create' }}
        </button>
      </div>
    </form>
  </AppDialog>
</template>
