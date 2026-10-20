<script setup lang="ts">
// The result area of one special operation: the result, the error, or what to do first.
// A result computed before the data changed says so.
defineProps<{
  /** What the operation still needs before it can run; it explains why its button is disabled. */
  waiting?: string
  operation: {
    result: unknown
    error: string
    pending: boolean
    ranAt: Date | null
    staleSince: Date | null
    execute: () => void
  }
}>()
</script>

<template>
  <div
    class="result"
    :class="{ 'result--stale': operation.staleSince, 'result--empty': !operation.error && !operation.result }"
    aria-live="polite"
  >
    <p
      v-if="operation.error"
      class="result__error"
      role="alert"
    >
      <AppIcon name="error" />
      {{ operation.error }}
    </p>
    <template v-else-if="operation.result">
      <slot />
      <p
        v-if="operation.staleSince"
        class="result__stale"
      >
        <AppIcon name="alert" />
        Data changed at {{ formatTime(operation.staleSince) }}, after this result.
        <button
          class="link"
          @click="operation.execute"
        >
          Run again
        </button>
      </p>
      <p
        v-else-if="operation.ranAt"
        class="result__time"
      >
        Calculated at {{ formatTime(operation.ranAt) }}
      </p>
    </template>
    <p
      v-else
      class="result__empty"
    >
      {{ operation.pending ? 'Running…' : waiting ?? 'No result yet.' }}
    </p>
  </div>
</template>
