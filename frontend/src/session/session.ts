import { computed, reactive } from 'vue'
import type { ComputedRef } from 'vue'
import type { InvestorProfile } from '../types/api'

const STORAGE_KEY = 'smartinvest.investorProfile'

interface SessionState {
  profile: InvestorProfile | null
}

function isInvestorProfile(value: unknown): value is InvestorProfile {
  if (typeof value !== 'object' || value === null) {
    return false
  }
  const candidate = value as Record<string, unknown>
  return (
    typeof candidate.id === 'number' &&
    typeof candidate.name === 'string' &&
    typeof candidate.email === 'string' &&
    typeof candidate.riskTolerance === 'string' &&
    typeof candidate.investmentHorizon === 'string'
  )
}

function loadStoredProfile(): InvestorProfile | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) {
      return null
    }
    const parsed: unknown = JSON.parse(raw)
    return isInvestorProfile(parsed) ? parsed : null
  } catch {
    return null
  }
}

const state = reactive<SessionState>({
  profile: loadStoredProfile(),
})

function setProfile(profile: InvestorProfile): void {
  state.profile = profile
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(profile))
  } catch {
    // Storage may be unavailable (private mode); the in-memory session still works.
  }
}

function clearProfile(): void {
  state.profile = null
  try {
    localStorage.removeItem(STORAGE_KEY)
  } catch {
    // Ignore storage failures; the in-memory session is already cleared.
  }
}

export function hasProfile(): boolean {
  return state.profile !== null
}

export interface Session {
  profile: ComputedRef<InvestorProfile | null>
  setProfile: (profile: InvestorProfile) => void
  clearProfile: () => void
}

/** Beginner-friendly session accessor: the current investor profile, if any. */
export function useSession(): Session {
  return {
    profile: computed(() => state.profile),
    setProfile,
    clearProfile,
  }
}
