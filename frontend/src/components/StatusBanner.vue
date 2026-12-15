<template>
  <div
    v-if="message"
    class="status-banner"
    :class="`status-banner-${variant}`"
    role="status"
  >
    {{ message }}
  </div>
</template>

<script setup lang="ts">
defineProps<{
  variant: 'error' | 'success' | 'info'
  message: string
}>()
</script>
