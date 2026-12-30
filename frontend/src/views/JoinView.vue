<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { isAxiosError } from 'axios'
import { extractErrorMessage } from '@/api/errorMessage'
import { useInviteLinkStore } from '@/stores/inviteLinkStore'
import ProjectNickNameField from '@/components/ui/ProjectNickNameField.vue'

const inviteLinkStore = useInviteLinkStore()
const route = useRoute()
const router = useRouter()

const token = String(route.params.token)

const isLoading = ref(true)
const isSubmitting = ref(false)
const loadErrorMessage = ref<string | null>(null)
const errorMessage = ref<string | null>(null)
const nickName = ref('')

function inviteErrorMessage(error: unknown, fallback: string): string {
  const status = isAxiosError(error) ? error.response?.status : undefined
  if (status === 404) {
    return 'This invite link is not valid.'
  }
  if (status === 410) {
    return 'This invite link has expired. Ask your game master for a new one.'
  }
  return extractErrorMessage(error, fallback)
}

onMounted(async () => {
  try {
    await inviteLinkStore.loadInvitePreview(token)
    const preview = inviteLinkStore.invitePreview
    if (preview?.isMember) {
      await router.replace({ name: 'project', params: { projectId: preview.projectId } })
    }
  } catch (error) {
    loadErrorMessage.value = inviteErrorMessage(error, 'Could not load the invitation.')
  } finally {
    isLoading.value = false
  }
})

async function handleJoin() {
  errorMessage.value = null
  isSubmitting.value = true
  try {
    const project = await inviteLinkStore.joinProject(token, nickName.value)
    await router.replace({ name: 'project', params: { projectId: project.id } })
  } catch (error) {
    errorMessage.value = inviteErrorMessage(error, 'Could not join the project.')
  } finally {
    isSubmitting.value = false
  }
}
</script>

<template>
  <div class="mx-auto min-h-[calc(100vh-3.5rem)] w-full max-w-md space-y-6 p-4">
    <p v-if="isLoading" class="pt-4 text-slate-400">Loading invitation…</p>

    <div v-else-if="loadErrorMessage" class="space-y-4 pt-4">
      <p role="alert" class="text-red-400">{{ loadErrorMessage }}</p>
      <RouterLink
        :to="{ name: 'projects' }"
        class="text-sm text-slate-300 underline hover:text-slate-100"
      >
        Back to projects
      </RouterLink>
    </div>

    <template v-else-if="inviteLinkStore.invitePreview">
      <header class="pt-4">
        <h1 class="break-words text-2xl font-bold text-slate-100">
          Join: {{ inviteLinkStore.invitePreview.projectName }}
        </h1>
        <p v-if="inviteLinkStore.invitePreview.gameSystem" class="mt-1 break-words text-slate-300">
          {{ inviteLinkStore.invitePreview.gameSystem }}
        </p>
      </header>

      <form class="space-y-4" @submit.prevent="handleJoin">
        <ProjectNickNameField id="join-nickname" v-model="nickName" />

        <p v-if="errorMessage" role="alert" class="text-red-400">{{ errorMessage }}</p>

        <div class="flex items-center gap-4">
          <button
            type="submit"
            class="rounded-md bg-slate-600 px-4 py-2 text-slate-100 hover:bg-slate-500 disabled:opacity-50"
            :disabled="isSubmitting"
          >
            Join
          </button>
          <RouterLink
            :to="{ name: 'projects' }"
            class="text-sm text-slate-300 underline hover:text-slate-100"
          >
            Cancel
          </RouterLink>
        </div>
      </form>
    </template>
  </div>
</template>
