<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useMembershipStore } from '@/stores/membershipStore'
import { extractErrorMessage } from '@/api/errorMessage'
import { formatDisplayName } from '@/utils/formatDisplayName'
import { formatMembershipRole } from '@/utils/formatMembershipRole'

const membershipStore = useMembershipStore()

const props = defineProps<{
  projectId: number
}>()

const isLoading = ref(true)
const errorMessage = ref<string | null>(null)

onMounted(async () => {
  try {
    await membershipStore.loadMemberships(props.projectId)
  } catch (error) {
    errorMessage.value = extractErrorMessage(error, 'Could not load members.')
  } finally {
    isLoading.value = false
  }
})
</script>

<template>
  <section aria-labelledby="members-heading" class="space-y-4">
    <h2 id="members-heading" class="text-xl font-semibold text-slate-100">Members</h2>

    <p v-if="isLoading" class="text-slate-400">Loading members…</p>

    <p v-else-if="errorMessage" role="alert" class="text-red-400">{{ errorMessage }}</p>

    <ul v-else class="divide-y divide-slate-700">
      <li
        v-for="membership in membershipStore.memberships"
        :key="membership.id"
        class="flex items-center justify-between gap-4 py-3"
      >
        <div class="min-w-0">
          <p class="break-words font-medium text-slate-100">
            {{ formatDisplayName(membership) }}
            <span v-if="membership.isCurrentUser" class="text-slate-400">(you)</span>
          </p>
          <p v-if="membership.nickName" class="break-words text-sm text-slate-400">
            {{ membership.userName }}
          </p>
        </div>

        <span class="shrink-0 text-sm text-slate-400">
          {{ formatMembershipRole(membership.membershipRole) }}
        </span>
      </li>
    </ul>
  </section>
</template>
