<script setup lang="ts">
import type { ChangeEvent, Page } from '~/types/api'
import type { ColumnDef, EntityKey, Row } from '~/utils/entities'

// The board of the objects of one kind: a table with sorting, exact-match filters and
// pagination, the pass of the chosen object next to it, and the windows that create, update
// and delete an object. Filters, sorting, the page and the chosen object are kept in the address,
// so a reload or a link keeps them.
//
// A row changed by this or another window stays lit until the pointer or the focus comes to it;
// a deleted row stays in its place, struck through, for a few seconds before it leaves.
const props = defineProps<{ entity: EntityKey }>()

const route = useRoute()
const router = useRouter()
const { api } = useApi()
const { isOwn } = useOwnActions()
const def = entities[props.entity]
const filterColumns = def.columns.filter(column => column.filter)
const SIZES = [5, 10, 20, 50]

function queryString(key: string): string {
  const value = route.query[key]
  return typeof value === 'string' ? value : ''
}

function queryNumber(key: string, fallback: number): number {
  const value = Number(queryString(key))
  return Number.isInteger(value) && value >= 0 && queryString(key) !== '' ? value : fallback
}

const query = reactive({
  page: queryNumber('page', 1) - 1,
  size: SIZES.includes(queryNumber('size', 10)) ? queryNumber('size', 10) : 10,
  sort: def.columns.some(column => column.sort === queryString('sort')) ? queryString('sort') : 'id',
  order: queryString('order') === 'desc' ? 'desc' : 'asc' as 'asc' | 'desc',
})
const filters = reactive<Record<string, string>>(
  Object.fromEntries(filterColumns.map(column => [column.filter!, queryString(column.filter!)])),
)
// What is typed into the filter bar; it becomes the filter when the form is submitted.
const draft = reactive<Record<string, string>>({ ...filters })
const selectedId = ref<number | null>(queryNumber('select', 0) || null)

const hasFilters = computed(() => Object.values(filters).some(value => value !== ''))
const draftChanged = computed(() => Object.keys(draft).some(key => draft[key] !== filters[key]))

watch([query, filters, selectedId], () => {
  const next: Record<string, string> = {}
  if (query.page > 0) next.page = String(query.page + 1)
  if (query.size !== 10) next.size = String(query.size)
  if (query.sort !== 'id') next.sort = query.sort
  if (query.order !== 'asc') next.order = query.order
  for (const [key, value] of Object.entries(filters)) {
    if (value !== '') next[key] = value
  }
  if (selectedId.value !== null) next.select = String(selectedId.value)
  router.replace({ query: next })
})

const data = ref<Page<Row>>()
const failure = ref('')
let requests = 0

async function load() {
  const request = ++requests
  const activeFilters = Object.fromEntries(Object.entries(filters).filter(([, value]) => value !== ''))
  try {
    const page = await api<Page<Row>>(def.path, {
      query: { page: query.page, size: query.size, sort: query.sort, order: query.order, ...activeFilters },
    })
    if (request !== requests) {
      // A newer request has been sent since.
      return
    }
    if (page.content.length === 0 && page.page > 0) {
      // The last page became empty, e.g. after a deletion.
      query.page = Math.max(page.totalPages - 1, 0)
      return
    }
    rememberNames(def, page.content)
    data.value = page
    failure.value = ''
  }
  catch (e) {
    failure.value = (e as ApiError).message
  }
}

function toggleSort(sort: string) {
  if (query.sort === sort) {
    query.order = query.order === 'asc' ? 'desc' : 'asc'
  }
  else {
    query.sort = sort
    query.order = 'asc'
  }
}

function applyFilters() {
  Object.assign(filters, draft)
  query.page = 0
}

/** A select applies its own value at once; what is typed into the text filters waits for Apply. */
function applyFilter(key: string) {
  filters[key] = draft[key]!
  query.page = 0
}

function resetFilters() {
  for (const key of Object.keys(draft)) {
    draft[key] = ''
  }
  applyFilters()
}

function text(column: ColumnDef, row: Row): string {
  const value = column.value(row)
  return value === null || value === '' ? '—' : String(value)
}

// Rows changed a moment ago, by this or another window.
interface Mark {
  note: string
  /** Labels of the columns whose value changed. */
  cells: Set<string>
}
interface Ghost {
  row: Row
  index: number
  note: string
}
const marks = ref(new Map<number, Mark>())
const ghosts = ref(new Map<number, Ghost>())
const GHOST_TIME = 8000

// Changes made by the user here (paging, sorting, filtering) start from a clean board.
watch([query, filters], () => {
  marks.value = new Map()
  ghosts.value = new Map()
  load()
}, { immediate: true })

function where(events: ChangeEvent[], id?: number): string {
  const own = id !== undefined ? isOwn(def.event, id) : events.some(event => isOwn(event.entity, event.id))
  return own ? 'here' : 'in another window'
}

function noticed(id: number) {
  if (marks.value.has(id)) {
    const next = new Map(marks.value)
    next.delete(id)
    marks.value = next
  }
  if (ghosts.value.has(id)) {
    dropGhost(id)
  }
}

function dropGhost(id: number) {
  const next = new Map(ghosts.value)
  next.delete(id)
  ghosts.value = next
}

useChangeEvents(async (events) => {
  if (events.length > 0 && !events.some(event => def.reloadOn.includes(event.entity))) {
    return
  }
  const time = formatTime(new Date())
  const shown = data.value?.content ?? []
  const before = new Map(shown.map(row => [row.id, row]))

  const nextGhosts = new Map(ghosts.value)
  for (const event of events) {
    const row = before.get(event.id)
    if (event.entity !== def.event || event.action !== 'DELETED' || !row) {
      continue
    }
    const cause = cascadeCause(events, def.event)
    const note = cause
      ? `Deleted with ${eventTitle(cause)} ${where(events)} · ${time}`
      : `Deleted ${where(events, event.id)} · ${time}`
    nextGhosts.set(event.id, { row, index: shown.indexOf(row), note })
    setTimeout(() => dropGhost(event.id), GHOST_TIME)
  }
  ghosts.value = nextGhosts

  await load()

  const nextMarks = new Map(marks.value)
  for (const row of data.value?.content ?? []) {
    const previous = before.get(row.id)
    const created = events.some(event => event.entity === def.event && event.id === row.id && event.action === 'CREATED')
    if (!previous && created) {
      nextMarks.set(row.id, { note: `Created ${where(events, row.id)} · ${time}`, cells: new Set() })
    }
    else if (previous) {
      const cells = new Set(def.columns.filter(column => text(column, previous) !== text(column, row))
        .map(column => column.label))
      if (cells.size > 0) {
        const touched = events.some(event => event.entity === def.event && event.id === row.id)
        nextMarks.set(row.id, {
          note: `${touched ? 'Edited' : `${formatList([...cells])} changed`} ${where(events, touched ? row.id : undefined)} · ${time}`,
          cells: new Set([...(marks.value.get(row.id)?.cells ?? []), ...cells]),
        })
      }
    }
  }
  marks.value = nextMarks
  refreshSelected(events)
})

/** The rows of the page with the rows deleted a moment ago kept in their places. */
const rows = computed(() => {
  const list: { row: Row, ghost?: Ghost }[] = (data.value?.content ?? []).map(row => ({ row }))
  for (const ghost of [...ghosts.value.values()].sort((a, b) => a.index - b.index)) {
    if (!list.some(item => item.row.id === ghost.row.id)) {
      list.splice(Math.min(ghost.index, list.length), 0, { row: ghost.row, ghost })
    }
  }
  return list
})

// The chosen object, shown as a pass next to the board. Without a choice it is the first row.
const selected = ref<Row | null>(null)
const selectedDeleted = ref('')
const shownId = computed(() => selectedId.value ?? data.value?.content[0]?.id ?? null)

async function fetchSelected() {
  const id = shownId.value
  if (id === null) {
    selected.value = null
    return
  }
  const fromPage = data.value?.content.find(row => row.id === id)
  if (fromPage) {
    selected.value = fromPage
    return
  }
  try {
    const row = await api<Row>(`${def.path}/${id}`)
    if (shownId.value === id) {
      selected.value = row
    }
  }
  catch {
    if (shownId.value === id && selected.value?.id !== id) {
      selected.value = null
      selectedDeleted.value = ''
    }
  }
}

watch(shownId, () => {
  selectedDeleted.value = ''
  fetchSelected()
}, { immediate: true })
watch(data, fetchSelected)

function refreshSelected(events: ChangeEvent[]) {
  const id = shownId.value
  const removal = events.find(event => event.entity === def.event && event.id === id && event.action === 'DELETED')
  if (removal && selected.value) {
    const cause = cascadeCause(events, def.event)
    selectedDeleted.value = cause
      ? `Deleted ${where(events)} together with ${eventTitle(cause)} at ${formatTime(new Date())}.`
      : `Deleted ${where(events, removal.id)} at ${formatTime(new Date())}.`
  }
}

function select(row: Row) {
  selectedId.value = row.id
}

// Under 1100px the pass is under the board. While it is out of sight, its stub at the bottom of
// the screen names the chosen object and leads to the pass.
const passElement = useTemplateRef<HTMLElement>('pass')
const passInView = ref(true)
let passObserver: IntersectionObserver | undefined

watch(passElement, (element) => {
  passObserver?.disconnect()
  passInView.value = true
  if (element) {
    // The bottom margin is the room the stub takes.
    passObserver = new IntersectionObserver(([entry]) => {
      passInView.value = entry!.isIntersecting
    }, { rootMargin: '0px 0px -80px 0px' })
    passObserver.observe(element)
  }
})
onBeforeUnmount(() => passObserver?.disconnect())

function showPass() {
  const reduced = matchMedia('(prefers-reduced-motion: reduce)').matches
  passElement.value?.scrollIntoView({ behavior: reduced ? 'auto' : 'smooth', block: 'start' })
  passElement.value?.focus({ preventScroll: true })
}

// A click on a row shows the object in the pass; a double click opens the window that edits it,
// as the Edit link of the row does. Clicks on the links and buttons of the row do their own work.
function onRowClick(row: Row, event: MouseEvent) {
  // The end of a text selection is not a choice of the row.
  if ((event.target as HTMLElement).closest('a, button') || window.getSelection()?.toString()) {
    return
  }
  select(row)
}

function onRowDoubleClick(row: Row, event: MouseEvent) {
  if ((event.target as HTMLElement).closest('a, button:not(.row-select)')) {
    return
  }
  select(row)
  openForm(row)
}

/** Keeps a double click from selecting the word under the pointer. */
function onRowMouseDown(event: MouseEvent) {
  if (event.detail > 1) {
    event.preventDefault()
  }
}

// Widths of the columns resized by the user, in pixels by column. They are kept in this browser
// only. The ID column keeps its width: the name column is pinned right after it.
const MIN_WIDTH = 48
const MAX_WIDTH = 960
const widthsKey = `column-widths:${def.key}`
const widths = ref<Record<string, number>>({})
/** Widths the columns had when their handles were last focused, for the screen readers. */
const measured = ref<Record<string, number>>({})

/** A sortable column is known by its sort parameter, which does not change with its label. */
function columnKey(column: ColumnDef): string {
  return column.sort ?? column.label
}

onMounted(() => {
  try {
    widths.value = JSON.parse(localStorage.getItem(widthsKey) ?? '{}')
  }
  catch {
    widths.value = {}
  }
})

function saveWidths() {
  try {
    localStorage.setItem(widthsKey, JSON.stringify(widths.value))
  }
  catch {
    // Without the storage the widths last until the page is left.
  }
}

function resizable(column: ColumnDef): boolean {
  return column !== def.columns[0]
}

function widthStyle(column: ColumnDef) {
  const width = widths.value[columnKey(column)]
  return width ? { '--column-width': `${width}px` } : undefined
}

function setWidth(column: ColumnDef, width: number) {
  widths.value = { ...widths.value, [columnKey(column)]: Math.min(MAX_WIDTH, Math.max(MIN_WIDTH, Math.round(width))) }
}

function measure(column: ColumnDef, handle: HTMLElement) {
  const cell = handle.parentElement!
  measured.value = { ...measured.value, [columnKey(column)]: Math.round(cell.getBoundingClientRect().width) }
}

function shownWidth(column: ColumnDef): number | undefined {
  return widths.value[columnKey(column)] ?? measured.value[columnKey(column)]
}

function startResize(column: ColumnDef, event: PointerEvent) {
  const handle = event.currentTarget as HTMLElement
  const start = event.clientX
  const startWidth = handle.parentElement!.getBoundingClientRect().width
  handle.setPointerCapture(event.pointerId)
  const move = (moved: PointerEvent) => setWidth(column, startWidth + moved.clientX - start)
  const stop = () => {
    handle.removeEventListener('pointermove', move)
    handle.removeEventListener('pointerup', stop)
    handle.removeEventListener('pointercancel', stop)
    saveWidths()
  }
  handle.addEventListener('pointermove', move)
  handle.addEventListener('pointerup', stop)
  handle.addEventListener('pointercancel', stop)
}

function nudgeWidth(column: ColumnDef, delta: number, event: KeyboardEvent) {
  const cell = (event.currentTarget as HTMLElement).parentElement!
  setWidth(column, cell.getBoundingClientRect().width + delta)
  saveWidths()
}

function resetWidth(column: ColumnDef, event?: Event) {
  const { [columnKey(column)]: _, ...rest } = widths.value
  widths.value = rest
  saveWidths()
  if (event?.currentTarget instanceof HTMLElement) {
    // The width the column takes again is known once the table is laid out anew.
    const handle = event.currentTarget
    nextTick(() => measure(column, handle))
  }
}

const formRow = ref<Row | null>(null)
const formOpen = ref(false)
const deleteRow = ref<Row | null>(null)
const deleteOpen = ref(false)

function openForm(row: Row | null) {
  formRow.value = row
  formOpen.value = true
}

function openDelete(row: Row) {
  deleteRow.value = row
  deleteOpen.value = true
}

function onSaved(row: Row) {
  if (!formRow.value) {
    selectedId.value = row.id
  }
  load()
}

const findId = ref('')
const findError = ref('')

function openById() {
  const id = findId.value.trim()
  if (!/^\d+$/.test(id) || Number(id) < 1) {
    findError.value = 'Enter a whole number greater than 0.'
    return
  }
  findError.value = ''
  navigateTo(`/${def.key}/${Number(id)}`)
}

const firstShown = computed(() => (data.value ? data.value.page * data.value.size + 1 : 0))
const lastShown = computed(() => (data.value ? data.value.page * data.value.size + data.value.content.length : 0))
</script>

<template>
  <section class="board-page">
    <header class="page-head">
      <h1>
        {{ def.plural }}
        <span
          v-if="data"
          class="page-head__count"
        >
          {{ data.totalElements }} {{ hasFilters ? (data.totalElements === 1 ? 'matches' : 'match') : 'in total' }}
        </span>
      </h1>
      <div class="page-head__actions">
        <form
          v-if="def.details"
          class="find"
          novalidate
          @submit.prevent="openById"
        >
          <label
            class="visually-hidden"
            :for="`${def.key}-find`"
          >{{ def.singular }} ID</label>
          <input
            :id="`${def.key}-find`"
            v-model="findId"
            class="input mono find__input"
            inputmode="numeric"
            placeholder="ID"
            autocomplete="off"
            :aria-invalid="findError !== ''"
            :aria-describedby="findError ? `${def.key}-find-error` : undefined"
          >
          <button class="button">
            Open by ID
          </button>
          <p
            v-if="findError"
            :id="`${def.key}-find-error`"
            class="find__error"
            role="alert"
          >
            {{ findError }}
          </p>
        </form>
        <button
          class="button button--primary"
          @click="openForm(null)"
        >
          New
        </button>
      </div>
    </header>

    <form
      v-if="filterColumns.length > 0"
      class="filters"
      aria-label="Filters"
      @submit.prevent="applyFilters"
    >
      <p class="filters__title">
        Exact match
      </p>
      <div class="filters__fields">
        <div
          v-for="column in filterColumns"
          :key="column.filter"
          class="filters__field"
        >
          <label
            class="visually-hidden"
            :for="`${def.key}-filter-${column.filter}`"
          >{{ column.label }}</label>
          <select
            v-if="column.options"
            :id="`${def.key}-filter-${column.filter}`"
            v-model="draft[column.filter!]"
            class="input"
            :class="{ 'is-set': filters[column.filter!] }"
            @change="applyFilter(column.filter!)"
          >
            <option value="">
              Any {{ column.label.toLowerCase() }}
            </option>
            <option
              v-for="option in column.options"
              :key="option"
              :value="option"
            >
              {{ formatEnum(option) }}
            </option>
          </select>
          <input
            v-else
            :id="`${def.key}-filter-${column.filter}`"
            v-model="draft[column.filter!]"
            class="input"
            :class="{ 'is-set': filters[column.filter!] }"
            :placeholder="column.label"
            autocomplete="off"
          >
        </div>
      </div>
      <div class="filters__actions">
        <button
          class="button"
          type="button"
          :disabled="!hasFilters && !draftChanged"
          @click="resetFilters"
        >
          Reset
        </button>
        <button
          class="button"
          :class="{ 'button--ready': draftChanged }"
          :disabled="!draftChanged"
        >
          Apply filters
        </button>
      </div>
    </form>

    <div
      class="board-layout"
      :class="{ 'board-layout--compact': def.columns.length <= 4 }"
    >
      <div class="board">
        <div class="board__scroll">
          <table class="table">
            <thead>
              <tr>
                <th
                  v-for="column in def.columns"
                  :key="column.label"
                  scope="col"
                  :class="{ 'num': column.numeric, 'sticky': column.sticky, 'fill': column.fill, 'is-sized': widths[columnKey(column)] }"
                  :style="widthStyle(column)"
                  :aria-sort="query.sort === column.sort ? (query.order === 'asc' ? 'ascending' : 'descending') : undefined"
                >
                  <button
                    v-if="column.sort"
                    class="sort"
                    :class="{ 'is-active': query.sort === column.sort }"
                    @click="toggleSort(column.sort)"
                  >
                    {{ column.label }}
                    <AppIcon :name="query.sort !== column.sort ? 'sort' : query.order === 'asc' ? 'sort-asc' : 'sort-desc'" />
                  </button>
                  <template v-else>
                    {{ column.label }}
                  </template>
                  <span
                    v-if="resizable(column)"
                    class="col-resize"
                    role="separator"
                    aria-orientation="vertical"
                    :aria-label="`Width of the ${column.label} column`"
                    :aria-valuemin="MIN_WIDTH"
                    :aria-valuemax="MAX_WIDTH"
                    :aria-valuenow="shownWidth(column)"
                    :aria-valuetext="shownWidth(column) === undefined ? undefined : `${shownWidth(column)} pixels${widths[columnKey(column)] ? '' : ', automatic'}`"
                    title="Drag or use the arrow keys to resize. Double-click or press Enter to reset."
                    tabindex="0"
                    @pointerdown.prevent="startResize(column, $event)"
                    @dblclick="resetWidth(column)"
                    @focus="measure(column, $event.currentTarget as HTMLElement)"
                    @keydown.left.prevent="nudgeWidth(column, -16, $event)"
                    @keydown.right.prevent="nudgeWidth(column, 16, $event)"
                    @keydown.enter.prevent="resetWidth(column, $event)"
                  />
                </th>
                <th
                  scope="col"
                  class="actions"
                >
                  <span class="visually-hidden">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody v-if="!data && !failure">
              <tr
                v-for="n in 6"
                :key="n"
                class="skeleton"
                aria-hidden="true"
              >
                <td
                  v-for="column in def.columns"
                  :key="column.label"
                  :class="{ sticky: column.sticky }"
                >
                  <span />
                </td>
                <td class="actions" />
              </tr>
            </tbody>
            <TransitionGroup
              v-else
              tag="tbody"
              name="row"
            >
              <template
                v-for="{ row, ghost } in rows"
                :key="row.id"
              >
                <tr
                  :class="{
                    'is-marked': marks.has(row.id),
                    'is-gone': ghost,
                    'is-selected': row.id === shownId && !ghost,
                  }"
                  @click="ghost ? undefined : onRowClick(row, $event)"
                  @dblclick="ghost ? undefined : onRowDoubleClick(row, $event)"
                  @mousedown="onRowMouseDown"
                  @pointerenter="noticed(row.id)"
                  @focusin="noticed(row.id)"
                >
                  <td
                    v-for="column in def.columns"
                    :key="column.label"
                    :class="{
                      num: column.numeric,
                      mono: column.mono,
                      clip: column.clip,
                      fill: column.fill,
                      sticky: column.sticky,
                      'is-sized': widths[columnKey(column)],
                      'is-changed': marks.get(row.id)?.cells.has(column.label),
                    }"
                    :style="widthStyle(column)"
                    :title="column.clip || widths[columnKey(column)] ? text(column, row) : undefined"
                    :data-label="column.label"
                  >
                    <button
                      v-if="column === def.columns[0] && !ghost"
                      class="row-select"
                      :aria-current="row.id === shownId ? 'true' : undefined"
                      :aria-label="`Show ${titleOf(def, row)}`"
                      @click="select(row)"
                    >
                      {{ text(column, row) }}
                    </button>
                    <template v-else>
                      {{ text(column, row) }}
                    </template>
                  </td>
                  <td class="actions">
                    <template v-if="!ghost">
                      <NuxtLink
                        v-if="def.details"
                        class="link actions__view"
                        :to="`/${def.key}/${row.id}`"
                        :aria-label="`View ${titleOf(def, row)}`"
                      >
                        View
                      </NuxtLink>
                      <button
                        class="link"
                        :aria-label="`Edit ${titleOf(def, row)}`"
                        title="Or double-click the row"
                        @click="openForm(row)"
                      >
                        Edit
                      </button>
                      <button
                        class="link link--danger"
                        :aria-label="`Delete ${titleOf(def, row)}`"
                        @click="openDelete(row)"
                      >
                        Delete
                      </button>
                    </template>
                  </td>
                </tr>
                <tr
                  v-if="ghost || marks.has(row.id)"
                  :key="`${row.id}-note`"
                  class="row-note"
                  :class="{ 'row-note--gone': ghost }"
                  @pointerenter="noticed(row.id)"
                >
                  <td :colspan="def.columns.length + 1">
                    <span class="row-note__text">{{ ghost ? ghost.note : marks.get(row.id)!.note }}</span>
                  </td>
                </tr>
              </template>
            </TransitionGroup>
          </table>
        </div>

        <p
          v-if="failure"
          class="board__state board__state--error"
          role="alert"
        >
          <AppIcon name="error" />
          {{ failure }}.
          <button
            class="link"
            @click="load"
          >
            Try again
          </button>
        </p>
        <div
          v-else-if="data && data.content.length === 0 && ghosts.size === 0"
          class="board__state"
        >
          <template v-if="hasFilters">
            <p>No {{ def.singular.toLowerCase() }} has exactly these values.</p>
            <p class="muted">
              Filters compare whole values: “Library” does not find “Library catalogue”.
            </p>
            <button
              class="button"
              @click="resetFilters"
            >
              Reset filters
            </button>
          </template>
          <template v-else>
            <p>No {{ def.plural.toLowerCase() }} yet.</p>
            <button
              class="button button--primary"
              @click="openForm(null)"
            >
              Create
            </button>
          </template>
        </div>

        <nav
          v-if="data && data.totalElements > 0"
          class="pager"
          aria-label="Pages"
        >
          <p
            class="pager__status"
            aria-live="polite"
          >
            Page {{ data.page + 1 }} of {{ Math.max(data.totalPages, 1) }}
            <span class="muted">· rows {{ firstShown }}–{{ lastShown }} of {{ data.totalElements }}</span>
          </p>
          <label class="pager__size">
            <span class="muted">Rows per page</span>
            <select
              v-model.number="query.size"
              class="input"
              @change="query.page = 0"
            >
              <option
                v-for="size in SIZES"
                :key="size"
              >
                {{ size }}
              </option>
            </select>
          </label>
          <div class="pager__buttons">
            <button
              class="button"
              :disabled="query.page === 0"
              @click="query.page--"
            >
              <AppIcon name="chevron-left" />
              Previous
            </button>
            <button
              class="button"
              :disabled="query.page + 1 >= data.totalPages"
              @click="query.page++"
            >
              Next
              <AppIcon name="chevron-right" />
            </button>
          </div>
        </nav>
      </div>

      <Transition name="stub">
        <div
          v-if="selected && !passInView"
          class="stub"
        >
          <span class="stub__num mono">#{{ selected.id }}</span>
          <span class="stub__name">{{ def.name(selected) || def.singular }}</span>
          <button
            class="link"
            @click="showPass"
          >
            Show
            <AppIcon name="chevron-down" />
          </button>
          <button
            class="button"
            :disabled="Boolean(selectedDeleted)"
            @click="openForm(selected)"
          >
            Edit
          </button>
        </div>
      </Transition>

      <aside
        v-if="selected"
        ref="pass"
        class="board-layout__pass"
        tabindex="-1"
        :aria-label="`Chosen ${def.singular.toLowerCase()}`"
      >
        <EntityPass
          :entity="entity"
          :row="selected"
          :deleted="selectedDeleted || undefined"
        >
          <NuxtLink
            v-if="def.details"
            class="button"
            :to="`/${def.key}/${selected.id}`"
          >
            Open page
            <AppIcon name="arrow" />
          </NuxtLink>
          <button
            class="button"
            @click="openForm(selected)"
          >
            Edit
          </button>
          <button
            class="button button--danger-quiet"
            @click="openDelete(selected)"
          >
            Delete
          </button>
        </EntityPass>
      </aside>
    </div>

    <EntityFormDialog
      v-model:open="formOpen"
      :entity="entity"
      :row="formRow"
      @saved="onSaved"
    />
    <DeleteDialog
      v-model:open="deleteOpen"
      :entity="entity"
      :row="deleteRow"
      @deleted="load"
    />
  </section>
</template>
