<template>
  <section>
    <RouterLink to="/opportunities" class="back-link">← Back to opportunities</RouterLink>

    <StatusBanner v-if="errorMessage" variant="error" :message="errorMessage" />
    <div v-if="loading" class="loading-text" role="status">Loading opportunity…</div>

    <article v-else-if="opportunity" class="panel detail-panel">
      <div class="card-top">
        <span class="code-chip">{{ opportunity.code }}</span>
        <span :class="riskBadgeClass(opportunity.riskLevel)">{{ opportunity.riskLevel }} risk</span>
        <span class="badge badge-neutral">{{ opportunity.status }}</span>
      </div>

      <h1>{{ opportunity.name }}</h1>
      <p class="detail-description">{{ opportunity.description }}</p>

      <dl class="detail-stats">
        <div>
          <dt>Unit price</dt>
          <dd>{{ formatCurrency(opportunity.unitPrice) }}</dd>
        </div>
        <div>
          <dt>Expected return</dt>
          <dd>{{ opportunity.expectedReturnPercent }}</dd>
        </div>
        <div>
          <dt>Units left</dt>
          <dd>{{ opportunity.unitsLeft }}</dd>
        </div>
        <div>
          <dt>Lock-in period</dt>
          <dd>{{ opportunity.lockInMonths }} months</dd>
        </div>
        <div>
          <dt>Created</dt>
          <dd>{{ formatDateTime(opportunity.createdAt) }}</dd>
        </div>
        <div>
          <dt>Last updated</dt>
          <dd>{{ formatDateTime(opportunity.updatedAt) }}</dd>
        </div>
      </dl>

      <h2>Exit conditions</h2>
      <p>{{ opportunity.exitConditions }}</p>

      <div class="detail-actions">
        <RouterLink to="/chat" class="btn btn-primary">Ask the AI assistant</RouterLink>
        <RouterLink to="/opportunities" class="btn btn-secondary">Browse more opportunities</RouterLink>
      </div>
    </article>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { getOpportunity } from '../api/opportunities'
import { getErrorMessage } from '../api/client'
import StatusBanner from '../components/StatusBanner.vue'
import { formatCurrency, formatDateTime, riskBadgeClass } from '../utils/format'
import type { Opportunity } from '../types/api'

const route = useRoute()

const opportunity = ref<Opportunity | null>(null)
const loading = ref(false)
const errorMessage = ref('')

function routeCode(): string {
  const param = route.params.code
  if (Array.isArray(param)) {
    return param[0] ?? ''
  }
  return param ?? ''
}

async function loadOpportunity(): Promise<void> {
  const code = routeCode()
  if (code.trim() === '') {
    errorMessage.value = 'No opportunity code was provided.'
    return
  }
  loading.value = true
  errorMessage.value = ''
  try {
    opportunity.value = await getOpportunity(code)
  } catch (error) {
    opportunity.value = null
    errorMessage.value = getErrorMessage(error, `Could not load opportunity "${code}".`)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void loadOpportunity()
})
</script>
