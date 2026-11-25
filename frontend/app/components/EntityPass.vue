<script setup lang="ts">
import type { CascadeGroup, EntityKey, Pair, Row, Segment } from '~/utils/entities'

// One object shown as a pass: the object and the objects linked to it, one segment each,
// and the objects that depend on it (they are deleted together with it). The actions on the
// object stay in the head, so they are in sight however long the pass is.
// A value changed since the pass was last looked at stays lit until the pointer or the focus
// comes to the pass.
const props = defineProps<{
  entity: EntityKey
  row: Row | null
  /** Shown instead of the actions when the object no longer exists. */
  deleted?: string
  /** The page of the object itself is open, so its own segment has no link. */
  page?: boolean
}>()

const { fetchAll } = useApi()
const def = entities[props.entity]

const segments = computed<Segment[]>(() => (props.row ? def.segments(props.row) : []))

function valuesOf(list: Segment[]): Map<string, string> {
  const values = new Map<string, string>()
  for (const segment of list) {
    for (const pair of segment.pairs) {
      values.set(`${segment.title}/${pair.label}`, String(pair.value ?? ''))
    }
    values.set(`${segment.title}/note`, segment.note ?? '')
    values.set(`${segment.title}/id`, String(segment.id ?? ''))
  }
  return values
}

const changed = ref(new Set<string>())

watch(() => props.row, (row, previous) => {
  if (!row || !previous || row.id !== previous.id) {
    changed.value = new Set()
    return
  }
  const before = valuesOf(def.segments(previous))
  const after = valuesOf(def.segments(row))
  const keys = [...after].filter(([key, value]) => before.has(key) && before.get(key) !== value).map(([key]) => key)
  changed.value = new Set([...changed.value, ...keys])
})

function noticed() {
  if (changed.value.size > 0) {
    changed.value = new Set()
  }
}

// Objects that depend on this one. They are loaded once for the object; after that the change
// events, which carry the changed objects, keep them up to date without asking the server.
const dependents = ref<CascadeGroup[]>([])
/** Whether `dependents` are those of the shown object, not left from another one or a failure. */
let known = false
let requests = 0

async function loadDependents() {
  const request = ++requests
  const row = props.row
  known = false
  if (!row || !def.dependents || props.deleted) {
    dependents.value = []
    return
  }
  const cache = new Map<EntityKey, Promise<Row[]>>()
  const load = (key: EntityKey) => {
    if (!cache.has(key)) {
      cache.set(key, fetchAll<Row>(entities[key].path))
    }
    return cache.get(key)!
  }
  try {
    const groups = await findDependents(def, row.id, load)
    if (request === requests) {
      dependents.value = groups
      known = true
    }
  }
  catch {
    if (request === requests) {
      dependents.value = []
    }
  }
}

watch(() => props.row?.id, loadDependents, { immediate: true })
// A deleted object has no dependents left. The mark is taken off only when another object is
// shown, and the watch above loads its dependents.
watch(() => Boolean(props.deleted), (deleted) => {
  if (deleted) {
    requests++
    known = false
    dependents.value = []
  }
})

/** Kinds of objects whose changes can change the dependents. */
const watched = new Set((def.dependents ?? []).map(kind => entities[kind.entity].event))

useChangeEvents((events) => {
  const row = props.row
  if (!row || !def.dependents || props.deleted) {
    return
  }
  // After a lost connection the missed events are unknown.
  if (events.length === 0) {
    loadDependents()
    return
  }
  const relevant = events.filter(event => watched.has(event.entity))
  if (relevant.length === 0) {
    return
  }
  // A load still on its way may have been answered before these changes.
  const patched = known ? patchDependents(def, row.id, dependents.value, relevant) : null
  if (patched) {
    dependents.value = patched
  }
  else {
    loadDependents()
  }
})

function dependentsTitle(group: CascadeGroup): string {
  const plural = entities[group.entity].plural
  if (props.entity === 'locations') {
    return group.entity === 'persons' ? 'Persons living here' : 'Their labworks'
  }
  return props.entity === 'persons' ? `${plural} by this person` : `${plural} linked here`
}

function show(value: string | number | null): string {
  return value === null || value === '' ? '—' : String(value)
}

/** A figure that would break inside a cell of the pass, e.g. 9007199254740991. */
function isLong(pair: Pair): boolean {
  return Boolean(pair.mono) && show(pair.value).length > 12
}
</script>

<template>
  <article
    v-if="row"
    class="pass"
    :class="{ 'pass--page': page, 'pass--deleted': deleted }"
    @pointerenter="noticed"
    @focusin="noticed"
  >
    <header class="pass__head">
      <h2 class="pass__name">
        <span class="pass__num">#{{ row.id }}</span>{{ ' ' }}<span class="pass__title-text">{{ def.name(row) || def.singular }}</span>
      </h2>
      <p
        v-if="deleted"
        class="pass__deleted"
        role="status"
      >
        {{ deleted }}
      </p>
      <div
        v-else-if="$slots.default"
        class="pass__actions"
      >
        <slot />
      </div>
    </header>

    <section
      v-for="(segment, index) in segments"
      :key="segment.title"
      class="pass__segment"
      :class="{ 'pass__segment--own': index === 0 }"
    >
      <h3 class="pass__title">
        <NuxtLink
          v-if="segment.link && !(page && index === 0) && !deleted"
          class="link"
          :to="segment.link"
        >
          {{ segment.title }}
          <AppIcon name="arrow" />
        </NuxtLink>
        <template v-else>
          {{ segment.title }}
        </template>
        <span
          v-if="segment.id !== undefined && index > 0"
          class="pass__id mono"
          :class="{ 'is-changed': changed.has(`${segment.title}/id`) }"
        >#{{ segment.id }}</span>
      </h3>
      <dl
        v-if="segment.pairs.length > 0"
        class="pairs"
        :class="{ 'pairs--strip': index === 0 }"
      >
        <div
          v-for="pair in segment.pairs"
          :key="pair.label"
          :class="{ 'is-changed': changed.has(`${segment.title}/${pair.label}`), 'pair--long': isLong(pair) }"
        >
          <dt>{{ pair.label }}</dt>
          <dd :class="{ mono: pair.mono }">
            {{ show(pair.value) }}
          </dd>
        </div>
      </dl>
      <p
        v-else
        class="muted"
      >
        {{ segment.empty }}
      </p>
      <p
        v-if="segment.note !== undefined"
        class="pass__note"
        :class="{ 'is-changed': changed.has(`${segment.title}/note`) }"
      >
        <span class="pass__note-label">Description</span>
        <span class="multiline">{{ segment.note || 'No description.' }}</span>
      </p>
    </section>

    <section
      v-for="group in dependents"
      :key="group.entity"
      class="pass__segment"
    >
      <h3 class="pass__title">
        {{ dependentsTitle(group) }}
        <span class="mono muted">{{ group.rows.length }}</span>
      </h3>
      <ul
        v-if="group.rows.length > 0"
        class="pass__list"
      >
        <li
          v-for="dependent in group.rows"
          :key="dependent.id"
        >
          <NuxtLink
            class="link"
            :to="entities[group.entity].details ? `/${group.entity}/${dependent.id}` : `/${group.entity}?select=${dependent.id}`"
          >
            <span class="mono">#{{ dependent.id }}</span> {{ entities[group.entity].name(dependent) }}
          </NuxtLink>
        </li>
      </ul>
      <p
        v-else
        class="muted"
      >
        None.
      </p>
    </section>
  </article>
</template>
