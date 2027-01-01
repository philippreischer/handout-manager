<script setup lang="ts">
import { onMounted, ref, useTemplateRef } from 'vue'
import { useMembershipStore } from '@/stores/membershipStore'
import { extractErrorMessage } from '@/api/errorMessage'
import { useRouter } from 'vue-router'

const router = useRouter()
const membershipStore = useMembershipStore()
const dialog = useTemplateRef<HTMLDialogElement>('dialog')

const props = defineProps<{
  projectId: number
  projectName: string
}>()

const emit = defineEmits<{ close: [] }>()

const isSubmitting = ref(false)
const errorMessage = ref<string | null>(null)

onMounted(async () => {
  dialog.value?.showModal()
})

async function handleLeave() {
  errorMessage.value = null
  isSubmitting.value = true
  try {
    await membershipStore.leaveProject(props.projectId)
    await router.replace({ name: 'projects' })
  } catch (error) {
    errorMessage.value = extractErrorMessage(error, 'Could not leave the project.')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <dialog
    ref="dialog"
    aria-labelledby="leave-project-heading"
    class="m-auto w-full max-w-md rounded-lg border border-slate-700 bg-slate-800 p-6 text-slate-100 backdrop:bg-black/60"
    @close="emit('close')"
  >
    <form @submit.prevent="handleLeave" class="space-y-4">
      <h2 id="leave-project-heading" class="break-words text-lg font-semibold">
        Leave {{ projectName }}?
      </h2>
      <p class="flex items-start gap-2 text-sm text-slate-300">
        You need a valid invite link to come back.
      </p>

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
          Leave
        </button>
      </div>
    </form>
  </dialog>
</template>
