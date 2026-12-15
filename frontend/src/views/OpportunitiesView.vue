<template>
  <section>
    <div class="page-heading">
      <div>
        <h1>Investment opportunities</h1>
        <p>Browse active opportunities, select 2–5 to compare them side by side.</p>
      </div>
      <button type="button" class="btn btn-secondary" :disabled="loading" @click="loadOpportunities">
        {{ loading ? 'Refreshing…' : 'Refresh' }}
      </button>
    </div>

    <StatusBanner v-if="errorMessage" variant="error" :message="errorMessage" />

    <div v-if="loading" class="loading-text" role="status">Loading opportunities…</div>

    <div v-else-if="!errorMessage && opportunities.length === 0" class="empty-state">
      <h2>No opportunities available</h2>
      <p>There are currently no active opportunities to display. Please check back later.</p>
    </div>

    <template v-else-if="opportunities.length > 0">
      <div class="opportunity-grid">
        <article v-for="opportunity in opportunities" :key="opportunity.id" class="opportunity-card">
          <div class="card-top">
            <span class="code-chip">{{ opportunity.code }}</span>
            <span :class="riskBadgeClass(opportunity.riskLevel)">{{ opportunity.riskLevel }} risk</span>
          </div>

          <h2>{{ opportunity.name }}</h2>
          <p class="card-description">{{ opportunity.description }}</p>

          <dl class="stat-list">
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
              <dt>Lock-in</dt>
              <dd>{{ opportunity.lockInMonths }} months</dd>
            </div>
          </dl>

          <div class="card-actions">
            <label class="compare-toggle">
              <input
                type="checkbox"
                :checked="selectedCodes.includes(opportunity.code)"
                :disabled="isCompareToggleDisabled(opportunity.code)"
                @change="onCompareToggle(opportunity.code, $event)"
              />
              Compare
            </label>
            <RouterLink :to="{ name: 'opportunity-detail', params: { code: opportunity.code } }" class="btn btn-ghost btn-small">
              View details
            </RouterLink>
          </div>
        </article>
      </div>

      <section class="panel compare-panel" aria-label="Compare selected opportunities">
        <div class="compare-controls">
          <div>
            <h2>Compare opportunities</h2>
            <p>
              {{ selectedCodes.length }} selected
              <span v-if="selectedCodes.length > 0">({{ selectedCodes.join(', ') }})</span>
              — choose between 2 and 5.
            </p>
          </div>
          <div class="compare-buttons">
            <button
              type="button"
              class="btn btn-primary"
              :disabled="!canCompare || comparing"
              @click="onCompare"
            >
              {{ comparing ? 'Comparing…' : 'Compare selected' }}
            </button>
            <button
              type="button"
              class="btn btn-secondary"
              :disabled="selectedCodes.length === 0 && comparedOpportunities.length === 0"
              @click="clearComparison"
            >
              Clear
            </button>
          </div>
        </div>

        <StatusBanner v-if="compareErrorMessage" variant="error" :message="compareErrorMessage" />
        <div v-if="comparing" class="loading-text" role="status">Comparing opportunities…</div>

        <div v-else-if="comparedOpportunities.length > 0" class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Name</th>
                <th>Unit price</th>
                <th>Expected return</th>
                <th>Risk</th>
                <th>Units left</th>
                <th>Lock-in</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="opportunity in comparedOpportunities" :key="opportunity.id">
                <td>{{ opportunity.code }}</td>
                <td>{{ opportunity.name }}</td>
                <td>{{ formatCurrency(opportunity.unitPrice) }}</td>
                <td>{{ opportunity.expectedReturnPercent }}</td>
                <td><span :class="riskBadgeClass(opportunity.riskLevel)">{{ opportunity.riskLevel }}</span></td>
                <td>{{ opportunity.unitsLeft }}</td>
                <td>{{ opportunity.lockInMonths }} months</td>
                <td>
                  <RouterLink :to="{ name: 'opportunity-detail', params: { code: opportunity.code } }" class="btn btn-ghost btn-small">
                    Details
                  </RouterLink>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { compareOpportunities, listOpportunities } from '../api/opportunities'
import { getErrorMessage } from '../api/client'
import StatusBanner from '../components/StatusBanner.vue'
import { formatCurrency, riskBadgeClass } from '../utils/format'
import type { Opportunity } from '../types/api'

const MIN_COMPARE = 2
const MAX_COMPARE = 5

const opportunities = ref<Opportunity[]>([])
const loading = ref(false)
const errorMessage = ref('')

const selectedCodes = ref<string[]>([])
const comparedOpportunities = ref<Opportunity[]>([])
const comparing = ref(false)
const compareErrorMessage = ref('')

const canCompare = computed(
  () => selectedCodes.value.length >= MIN_COMPARE && selectedCodes.value.length <= MAX_COMPARE,
)

function isCompareToggleDisabled(code: string): boolean {
  return !selectedCodes.value.includes(code) && selectedCodes.value.length >= MAX_COMPARE
}

function onCompareToggle(code: string, event: Event): void {
  const input = event.target
  if (!(input instanceof HTMLInputElement)) {
    return
  }
  if (input.checked) {
    if (!selectedCodes.value.includes(code) && selectedCodes.value.length < MAX_COMPARE) {
      selectedCodes.value = [...selectedCodes.value, code]
    }
  } else {
    selectedCodes.value = selectedCodes.value.filter((selected) => selected !== code)
  }
}

async function loadOpportunities(): Promise<void> {
  loading.value = true
  errorMessage.value = ''
  try {
    opportunities.value = await listOpportunities()
    const availableCodes = new Set(opportunities.value.map((opportunity) => opportunity.code))
    selectedCodes.value = selectedCodes.value.filter((code) => availableCodes.has(code))
  } catch (error) {
    opportunities.value = []
    errorMessage.value = getErrorMessage(error, 'Could not load opportunities. Please try again.')
  } finally {
    loading.value = false
  }
}

async function onCompare(): Promise<void> {
  if (!canCompare.value || comparing.value) {
    return
  }
  comparing.value = true
  compareErrorMessage.value = ''
  try {
    comparedOpportunities.value = await compareOpportunities([...selectedCodes.value])
  } catch (error) {
    comparedOpportunities.value = []
    compareErrorMessage.value = getErrorMessage(error, 'Could not compare the selected opportunities.')
  } finally {
    comparing.value = false
  }
}

function clearComparison(): void {
  selectedCodes.value = []
  comparedOpportunities.value = []
  compareErrorMessage.value = ''
}

onMounted(() => {
  void loadOpportunities()
})
</script>
