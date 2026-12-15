<template>
  <section>
    <div class="page-heading">
      <div>
        <h1>AI assistant</h1>
        <p>Ask about opportunities, returns, risk, and suitability for your profile.</p>
      </div>
      <button type="button" class="btn btn-secondary" :disabled="sending || loadingHistory" @click="startNewConversation">
        New conversation
      </button>
    </div>

    <StatusBanner v-if="errorMessage" variant="error" :message="errorMessage" />
    <StatusBanner v-if="successMessage" variant="success" :message="successMessage" />

    <article v-if="profile" class="panel chat-panel">
      <div class="chat-header">
        <div>
          <h2>{{ conversationId ? `Conversation #${conversationId}` : 'New conversation' }}</h2>
          <p class="chat-meta">
            Chatting as {{ profile.name }} ({{ profile.riskTolerance }} risk, {{ profile.investmentHorizon }})
          </p>
        </div>
        <div class="chat-history-controls">
          <div class="field chat-id-field">
            <label for="chat-conversation-id">Load conversation by ID</label>
            <input
              id="chat-conversation-id"
              v-model="historyIdInput"
              type="number"
              min="1"
              step="1"
              placeholder="e.g. 1"
              :disabled="loadingHistory || sending"
            />
          </div>
          <button
            type="button"
            class="btn btn-secondary"
            :disabled="loadingHistory || sending || historyIdNumber === null"
            @click="loadHistory"
          >
            {{ loadingHistory ? 'Loading…' : 'Load history' }}
          </button>
          <button
            v-if="conversationId"
            type="button"
            class="btn btn-secondary"
            :disabled="loadingHistory || sending"
            @click="reloadCurrentConversation"
          >
            Reload
          </button>
        </div>
      </div>

      <div ref="messagesContainer" class="chat-messages" aria-live="polite">
        <div v-if="loadingHistory" class="loading-text" role="status">Loading conversation history…</div>

        <div v-else-if="messages.length === 0" class="chat-empty">
          <h3>No messages yet</h3>
          <p>Send a message below, or try one of these questions:</p>
          <div class="chat-suggestions">
            <button
              v-for="suggestion in suggestions"
              :key="suggestion"
              type="button"
              class="suggestion-chip"
              :disabled="sending"
              @click="onSuggestionClick(suggestion)"
            >
              {{ suggestion }}
            </button>
          </div>
        </div>

        <template v-else>
          <div
            v-for="message in messages"
            :key="message.key"
            class="chat-message"
            :class="message.sender === 'user' ? 'chat-message-user' : 'chat-message-assistant'"
          >
            <div class="chat-bubble">
              <span class="chat-role">{{ message.sender === 'user' ? 'You' : 'SmartInvest AI' }}</span>
              <span v-if="message.sender === 'user'" class="chat-content">{{ message.content }}</span>
              <span v-else class="chat-content markdown-body" v-html="renderMarkdown(message.content)"></span>
              <span v-if="message.createdAt" class="chat-time">{{ formatDateTime(message.createdAt) }}</span>
            </div>
          </div>

          <div v-if="sending" class="chat-typing" role="status">SmartInvest AI is thinking…</div>
        </template>
      </div>

      <form class="chat-form" novalidate @submit.prevent="onSend">
        <label for="chat-message-input" class="chat-form-label">Your message</label>
        <div class="chat-input-row">
          <textarea
            id="chat-message-input"
            v-model="draft"
            rows="2"
            maxlength="2000"
            placeholder="e.g. Which opportunities suit a Medium risk, long-term investor?"
            :disabled="sending"
            @keydown.enter.exact.prevent="onSend"
          ></textarea>
          <button type="submit" class="btn btn-primary" :disabled="!canSend">
            {{ sending ? 'Sending…' : 'Send' }}
          </button>
        </div>
        <p class="chat-hint">Press Enter to send, Shift + Enter for a new line. Educational information only — not financial advice.</p>
      </form>
    </article>

    <div v-else class="empty-state">
      <h2>No investor profile found</h2>
      <p>Create an investor profile first so the assistant can tailor its answers.</p>
      <RouterLink to="/profile" class="btn btn-primary">Create profile</RouterLink>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { getConversation, sendChatMessage } from '../api/chat'
import { getErrorMessage } from '../api/client'
import StatusBanner from '../components/StatusBanner.vue'
import { useSession } from '../session/session'
import { formatDateTime } from '../utils/format'
import { renderMarkdown } from '../utils/markdown'
import type { ChatMessage, ConversationDetail } from '../types/api'

const { profile } = useSession()

const suggestions = [
  'Which opportunities match my risk tolerance?',
  'Compare the available opportunities for me.',
  'What lock-in periods should I consider?',
  'Explain the expected returns in simple terms.',
] as const

const messages = ref<ChatMessage[]>([])
const draft = ref('')
const conversationId = ref<number | null>(null)
const sending = ref(false)
const loadingHistory = ref(false)
const errorMessage = ref('')
const successMessage = ref('')
const historyIdInput = ref('')
const messagesContainer = ref<HTMLElement | null>(null)

let nextKey = 1

const historyIdNumber = computed<number | null>(() => {
  const parsed = Number.parseInt(historyIdInput.value.trim(), 10)
  return Number.isInteger(parsed) && parsed > 0 ? parsed : null
})

const canSend = computed(
  () => !sending.value && profile.value !== null && draft.value.trim() !== '',
)

function scrollToBottom(): void {
  void nextTick(() => {
    const container = messagesContainer.value
    if (container) {
      container.scrollTop = container.scrollHeight
    }
  })
}

function toChatMessages(conversation: ConversationDetail): ChatMessage[] {
  return conversation.messages.map((message) => ({
    key: nextKey++,
    sender: message.senderType.trim().toLowerCase() === 'user' ? 'user' : 'assistant',
    content: message.content,
    createdAt: message.createdAt,
  }))
}

async function loadConversationById(id: number): Promise<void> {
  loadingHistory.value = true
  errorMessage.value = ''
  successMessage.value = ''
  try {
    const conversation = await getConversation(id)
    conversationId.value = conversation.id
    messages.value = toChatMessages(conversation)
    successMessage.value = `Conversation #${conversation.id} loaded (${messages.value.length} message${messages.value.length === 1 ? '' : 's'}).`
    scrollToBottom()
  } catch (error) {
    errorMessage.value = getErrorMessage(error, `Could not load conversation #${id}.`)
  } finally {
    loadingHistory.value = false
  }
}

function loadHistory(): void {
  if (historyIdNumber.value !== null && !loadingHistory.value && !sending.value) {
    void loadConversationById(historyIdNumber.value)
  }
}

function reloadCurrentConversation(): void {
  if (conversationId.value !== null && !loadingHistory.value && !sending.value) {
    void loadConversationById(conversationId.value)
  }
}

function startNewConversation(): void {
  if (sending.value || loadingHistory.value) {
    return
  }
  messages.value = []
  conversationId.value = null
  draft.value = ''
  historyIdInput.value = ''
  errorMessage.value = ''
  successMessage.value = 'Started a new conversation. Your next message will create a new one.'
}

function onSuggestionClick(suggestion: string): void {
  draft.value = suggestion
}

async function onSend(): Promise<void> {
  const currentProfile = profile.value
  const text = draft.value.trim()
  if (!currentProfile || text === '' || sending.value) {
    return
  }

  errorMessage.value = ''
  successMessage.value = ''
  sending.value = true

  const userMessage: ChatMessage = {
    key: nextKey++,
    sender: 'user',
    content: text,
  }
  messages.value = [...messages.value, userMessage]
  draft.value = ''
  scrollToBottom()

  try {
    const response = await sendChatMessage({
      message: text,
      profileId: currentProfile.id,
      conversationId: conversationId.value,
    })
    conversationId.value = response.conversationId
    historyIdInput.value = String(response.conversationId)
    messages.value = [
      ...messages.value,
      {
        key: nextKey++,
        sender: 'assistant',
        content: response.response,
      },
    ]
    scrollToBottom()
  } catch (error) {
    messages.value = messages.value.filter((message) => message.key !== userMessage.key)
    draft.value = text
    errorMessage.value = getErrorMessage(error, 'Could not send your message. Please try again.')
    scrollToBottom()
  } finally {
    sending.value = false
  }
}
</script>
