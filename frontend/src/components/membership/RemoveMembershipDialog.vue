<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue'
import { useMembershipStore } from '@/stores/membershipStore'
import { useInviteLinkStore } from '@/stores/inviteLinkStore'
import { extractErrorMessage } from '@/api/errorMessage'
import { formatDisplayName } from '@/utils/formatDisplayName'
import type { MembershipResponse } from '@/types/membership'

const membershipStore = useMembershipStore()
const inviteLinkStore = useInviteLinkStore()
const dialog = useTemplateRef<HTMLDialogElement>('dialog')

const props = defineProps<{
  projectId: number
  membership: MembershipResponse
}>()

const emit = defineEmits<{ close: [] }>()

const hasActiveLink = ref(false)
const shouldRenewLink = ref(false)
const isSubmitting = ref(false)
const errorMessage = ref<string | null>(null)

onMounted(async () => {
  dialog.value?.showModal()
  try {
    await inviteLinkStore.loadInviteLink(props.projectId)
    hasActiveLink.value = Boolean(inviteLinkStore.inviteLink?.token)
  } catch {
    // Without the link status only the checkbox is missing; removing still works.
  }
})

async function handleRemove() {
  errorMessage.value = null
  isSubmitting.value = true
  try {
    if (shouldRenewLink.value) {
      await inviteLinkStore.createInviteLink(props.projectId)
    }
    await membershipStore.removeMembership(props.projectId, props.membership.id)
    dialog.value?.close()
  } catch (error) {
    errorMessage.value = extractErrorMessage(error, 'Could not remove the member.')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <dialog
    ref="dialog"
    aria-labelledby="remove-membership-heading"
    class="m-auto w-full max-w-md rounded-lg border border-slate-700 bg-slate-800 p-6 text-slate-100 backdrop:bg-black/60"
    @close="emit('close')"
  >
    <form @submit.prevent="handleRemove" class="space-y-4">
      <h2 id="remove-membership-heading" class="break-words text-lg font-semibold">
        Remove {{ formatDisplayName(membership) }}?
      </h2>

      <label v-if="hasActiveLink" class="flex items-start gap-2 text-sm text-slate-300">
        <input v-model="shouldRenewLink" type="checkbox" class="mt-1" />
        Also renew the invite link, so they cannot rejoin with the old one.
      </label>

      <p v-if="errorMessage" role="alert" class="text-red-400">{{ errorMessage }}</p>

      <div class="flex justify-end gap-3">
        <button
          @click="dialog?.close()"
          type="button"
          class="px-4 py-2 text-slate-300 hover:underline"
        >
          Cancel
        </button>
        <button
          :disabled="isSubmitting"
          type="submit"
          class="rounded-md bg-red-600 px-4 py-2 font-medium text-white hover:bg-red-500 disabled:opacity-50"
        >
          Remove
        </button>
      </div>
    </form>
  </dialog>
</template>
