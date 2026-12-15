<template>
  <section>
    <div class="page-heading">
      <div>
        <h1>Investor profile</h1>
        <p>Create a profile so the AI assistant can tailor its answers to your risk tolerance and horizon.</p>
      </div>
    </div>

    <article v-if="profile" class="panel current-profile">
      <h2>Current profile</h2>
      <dl class="stat-list">
        <div>
          <dt>Name</dt>
          <dd>{{ profile.name }}</dd>
        </div>
        <div>
          <dt>Email</dt>
          <dd>{{ profile.email }}</dd>
        </div>
        <div>
          <dt>Risk tolerance</dt>
          <dd>{{ profile.riskTolerance }}</dd>
        </div>
        <div>
          <dt>Investment horizon</dt>
          <dd>{{ profile.investmentHorizon }}</dd>
        </div>
      </dl>
      <div class="detail-actions">
        <RouterLink to="/chat" class="btn btn-primary">Go to AI assistant</RouterLink>
        <button type="button" class="btn btn-secondary" @click="startNewProfile">Create a different profile</button>
      </div>
    </article>

    <form v-if="showForm" class="panel profile-form" novalidate @submit.prevent="onSubmit">
      <h2>{{ profile ? 'Create a new profile' : 'Create your profile' }}</h2>

      <StatusBanner v-if="serverErrorMessage" variant="error" :message="serverErrorMessage" />
      <StatusBanner v-if="successMessage" variant="success" :message="successMessage" />

      <div class="field">
        <label for="profile-name">Full name</label>
        <input
          id="profile-name"
          v-model.trim="form.name"
          type="text"
          maxlength="255"
          placeholder="e.g. Alex Morgan"
          autocomplete="name"
        />
        <p v-if="fieldErrors.name" class="field-error">{{ fieldErrors.name }}</p>
      </div>

      <div class="field">
        <label for="profile-email">Email</label>
        <input
          id="profile-email"
          v-model.trim="form.email"
          type="email"
          maxlength="255"
          placeholder="e.g. alex@example.com"
          autocomplete="email"
        />
        <p v-if="fieldErrors.email" class="field-error">{{ fieldErrors.email }}</p>
      </div>

      <div class="field-row">
        <div class="field">
          <label for="profile-risk">Risk tolerance</label>
          <select id="profile-risk" v-model="form.riskTolerance">
            <option value="">Select a risk tolerance</option>
            <option v-for="option in riskOptions" :key="option" :value="option">{{ option }}</option>
          </select>
          <p v-if="fieldErrors.riskTolerance" class="field-error">{{ fieldErrors.riskTolerance }}</p>
        </div>

        <div class="field">
          <label for="profile-horizon">Investment horizon</label>
          <select id="profile-horizon" v-model="form.investmentHorizon">
            <option value="">Select an investment horizon</option>
            <option v-for="option in horizonOptions" :key="option" :value="option">{{ option }}</option>
          </select>
          <p v-if="fieldErrors.investmentHorizon" class="field-error">{{ fieldErrors.investmentHorizon }}</p>
        </div>
      </div>

      <div class="form-actions">
        <button type="submit" class="btn btn-primary" :disabled="submitting">
          {{ submitting ? 'Creating profile…' : 'Create profile' }}
        </button>
        <button v-if="profile" type="button" class="btn btn-secondary" @click="showForm = false">
          Cancel
        </button>
      </div>
    </form>
  </section>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { createInvestorProfile } from '../api/profiles'
import { getErrorMessage } from '../api/client'
import StatusBanner from '../components/StatusBanner.vue'
import { useSession } from '../session/session'
import type { CreateInvestorProfileRequest } from '../types/api'

const router = useRouter()
const { profile, setProfile } = useSession()

// Values recognised by the backend suitability checks.
const riskOptions = ['Low', 'Medium', 'High'] as const
const horizonOptions = ['Short-term', 'Medium-term', 'Long-term'] as const

const showForm = ref(profile.value === null)
const submitting = ref(false)
const serverErrorMessage = ref('')
const successMessage = ref('')

const form = reactive<CreateInvestorProfileRequest>({
  name: '',
  email: '',
  riskTolerance: '',
  investmentHorizon: '',
})

const fieldErrors = reactive({
  name: '',
  email: '',
  riskTolerance: '',
  investmentHorizon: '',
})

function validateForm(): boolean {
  fieldErrors.name = ''
  fieldErrors.email = ''
  fieldErrors.riskTolerance = ''
  fieldErrors.investmentHorizon = ''

  if (form.name.trim() === '') {
    fieldErrors.name = 'Name is required.'
  }
  if (form.email.trim() === '') {
    fieldErrors.email = 'Email is required.'
  } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) {
    fieldErrors.email = 'Please enter a valid email address.'
  }
  if (form.riskTolerance === '') {
    fieldErrors.riskTolerance = 'Please select a risk tolerance.'
  }
  if (form.investmentHorizon === '') {
    fieldErrors.investmentHorizon = 'Please select an investment horizon.'
  }

  return (
    fieldErrors.name === '' &&
    fieldErrors.email === '' &&
    fieldErrors.riskTolerance === '' &&
    fieldErrors.investmentHorizon === ''
  )
}

function startNewProfile(): void {
  form.name = ''
  form.email = ''
  form.riskTolerance = ''
  form.investmentHorizon = ''
  serverErrorMessage.value = ''
  successMessage.value = ''
  showForm.value = true
}

async function onSubmit(): Promise<void> {
  serverErrorMessage.value = ''
  successMessage.value = ''
  if (!validateForm() || submitting.value) {
    return
  }
  submitting.value = true
  try {
    const created = await createInvestorProfile({
      name: form.name.trim(),
      email: form.email.trim(),
      riskTolerance: form.riskTolerance,
      investmentHorizon: form.investmentHorizon,
    })
    setProfile(created)
    successMessage.value = 'Profile created successfully. You can now use the AI assistant.'
    showForm.value = false
    await router.push({ name: 'chat' })
  } catch (error) {
    serverErrorMessage.value = getErrorMessage(error, 'Could not create your profile. Please try again.')
  } finally {
    submitting.value = false
  }
}
</script>
