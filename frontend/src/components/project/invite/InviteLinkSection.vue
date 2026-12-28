<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useInviteLinkStore } from '@/stores/inviteLinkStore'
import { extractErrorMessage } from '@/api/errorMessage'
import { formatDateTime } from '@/utils/formatDateTime'

const props = defineProps<{
  projectId: number
}>()

const inviteLinkStore = useInviteLinkStore()

const isLoading = ref(true)
const isSubmitting = ref(false)
const isCopied = ref(false)
const errorMessage = ref<string | null>(null)
const loadErrorMessage = ref<string | null>(null)

const inviteUrl = computed(() => {
  const token = inviteLinkStore.inviteLink?.token
  return token ? `${window.location.origin}/join/${token}` : null
})

onMounted(async () => {
  try {
    await inviteLinkStore.loadInviteLink(props.projectId)
  } catch (error) {
    loadErrorMessage.value = extractErrorMessage(error, 'Could not load the invite link.')
  } finally {
    isLoading.value = false
  }
})

async function handleCreate() {
  errorMessage.value = null
  isSubmitting.value = true
  try {
    await inviteLinkStore.createInviteLink(props.projectId)
    isCopied.value = false
  } catch (error) {
    errorMessage.value = extractErrorMessage(error, 'Could not create the invite link.')
  } finally {
    isSubmitting.value = false
  }
}

async function handleDelete() {
  errorMessage.value = null
  isSubmitting.value = true
  try {
    await inviteLinkStore.deleteInviteLink(props.projectId)
    isCopied.value = false
  } catch (error) {
    errorMessage.value = extractErrorMessage(error, 'Could not disable the invite link.')
  } finally {
    isSubmitting.value = false
  }
}

async function handleCopy() {
  if (!inviteUrl.value) return

  errorMessage.value = null
  try {
    await navigator.clipboard.writeText(inviteUrl.value)
    isCopied.value = true
  } catch {
    errorMessage.value = 'Could not copy the link.'
  }
}
</script>

<template>
  <section aria-labelledby="invite-link-heading" class="space-y-3">
    <h3 id="invite-link-heading" class="text-lg font-semibold text-slate-100">Invite link</h3>

    <p v-if="isLoading" class="text-slate-400">Loading invite link…</p>

    <p v-else-if="loadErrorMessage" role="alert" class="text-red-400">{{ loadErrorMessage }}</p>

    <template v-else>
      <template v-if="inviteUrl">
        <div class="flex gap-2">
          <input
            readonly
            :value="inviteUrl"
            aria-label="Invite link"
            class="min-w-0 flex-1 rounded-md border border-slate-600 bg-slate-800 px-3 py-2 text-sm text-slate-100"
          />
          <button
            type="button"
            class="shrink-0 rounded-md bg-slate-600 px-3 py-2 text-sm text-slate-100 hover:bg-slate-500"
            @click="handleCopy"
          >
            {{ isCopied ? 'Copied' : 'Copy' }}
          </button>
        </div>

        <p v-if="inviteLinkStore.inviteLink?.expiresAt" class="text-sm text-slate-400">
          Valid until {{ formatDateTime(inviteLinkStore.inviteLink.expiresAt) }}
        </p>
        <p class="text-sm text-slate-400">
          Renewing or disabling makes the current link stop working.
        </p>

        <div class="flex gap-2">
          <button
            type="button"
            :disabled="isSubmitting"
            class="rounded-md bg-slate-600 px-3 py-2 text-sm text-slate-100 hover:bg-slate-500 disabled:opacity-50"
            @click="handleCreate"
          >
            Renew
          </button>
          <button
            type="button"
            :disabled="isSubmitting"
            class="rounded-md bg-slate-600 px-3 py-2 text-sm text-slate-100 hover:bg-slate-500 disabled:opacity-50"
            @click="handleDelete"
          >
            Disable
          </button>
        </div>
      </template>

      <template v-else>
        <p class="text-sm text-slate-400">There is no active invite link.</p>
        <button
          type="button"
          :disabled="isSubmitting"
          class="rounded-md bg-slate-600 px-3 py-2 text-sm text-slate-100 hover:bg-slate-500 disabled:opacity-50"
          @click="handleCreate"
        >
          Create invite link
        </button>
      </template>

      <p v-if="errorMessage" role="alert" class="text-red-400">{{ errorMessage }}</p>
    </template>
  </section>
</template>
