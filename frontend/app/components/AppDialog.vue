<script setup lang="ts">
// A modal window built on the native <dialog> element: the browser keeps the focus inside it
// and closes it on Escape. The first field (or button) gets the focus once the content is shown.
const props = defineProps<{ title: string, wide?: boolean }>()
const open = defineModel<boolean>('open', { required: true })

const dialog = useTemplateRef('dialog')
const titleId = useId()

watch(open, async (isOpen) => {
  if (isOpen) {
    dialog.value?.showModal()
    await nextTick()
    const first = dialog.value?.querySelector<HTMLElement>('[data-autofocus]')
      ?? dialog.value?.querySelector<HTMLElement>('input, select, textarea')
    first?.focus()
  }
  else {
    dialog.value?.close()
  }
})
</script>

<template>
  <dialog
    ref="dialog"
    class="dialog"
    :class="{ 'dialog--wide': props.wide }"
    :aria-labelledby="titleId"
    @close="open = false"
  >
    <template v-if="open">
      <header class="dialog__head">
        <h2 :id="titleId">
          {{ title }}
        </h2>
        <button
          class="icon-button"
          type="button"
          aria-label="Close"
          @click="open = false"
        >
          <AppIcon name="close" />
        </button>
      </header>
      <slot />
    </template>
  </dialog>
</template>
