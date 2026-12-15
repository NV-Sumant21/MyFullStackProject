<template>
  <header class="app-header">
    <div class="header-inner">
      <RouterLink to="/opportunities" class="brand">
        <span class="brand-mark" aria-hidden="true">SI</span>
        <span class="brand-text">
          <strong>SmartInvest</strong>
          <small>Investment dashboard</small>
        </span>
      </RouterLink>

      <nav class="main-nav" aria-label="Main navigation">
        <RouterLink to="/opportunities" active-class="nav-link-active">Opportunities</RouterLink>
        <RouterLink to="/profile" active-class="nav-link-active">Investor profile</RouterLink>
        <RouterLink to="/chat" active-class="nav-link-active">AI assistant</RouterLink>
      </nav>

      <div class="session-indicator">
        <template v-if="profile">
          <span class="session-name">{{ profile.name }}</span>
          <span class="session-email">{{ profile.email }}</span>
          <button type="button" class="btn btn-ghost btn-small" @click="onClearProfile">
            Clear profile
          </button>
        </template>
        <RouterLink v-else to="/profile" class="session-link">
          No profile yet — create one
        </RouterLink>
      </div>
    </div>
  </header>
</template>

<script setup lang="ts">
import { RouterLink, useRouter } from 'vue-router'
import { useSession } from '../session/session'

const router = useRouter()
const { profile, clearProfile } = useSession()

async function onClearProfile(): Promise<void> {
  clearProfile()
  await router.push({ name: 'profile' })
}
</script>
