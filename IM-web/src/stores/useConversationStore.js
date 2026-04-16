import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getConversationList } from '@/services/conversation'

export const useConversationStore = defineStore('conversation', () => {
  const conversations = ref([])
  const loading = ref(false)
  const error = ref(null)
  const activeId = ref(null)
  const activeType = ref(null)

  const loadConversations = async () => {
    loading.value = true
    error.value = null
    try {
      const list = await getConversationList()
      const uniqueConversations = []
      const seen = new Set()
      for (const conv of (list || [])) {
        const key = `${conv.type}-${conv.targetId}`
        if (!seen.has(key)) {
          seen.add(key)
          uniqueConversations.push(conv)
        }
      }
      conversations.value = uniqueConversations
    } catch (e) {
      error.value = e.message || 'Failed to load conversations'
      throw e
    } finally {
      loading.value = false
    }
  }

  const setActiveConversation = (id, type) => {
    activeId.value = id
    activeType.value = type
  }

  const clearActiveConversation = () => {
    activeId.value = null
    activeType.value = null
  }

  const updateConversation = (targetId, type, updates) => {
    const conv = conversations.value.find(c => c.targetId === targetId && c.type === type)
    if (conv) {
      Object.assign(conv, updates)
    }
  }

  const addConversation = (conversation) => {
    const exists = conversations.value.find(
      c => c.targetId === conversation.targetId && c.type === conversation.type
    )
    if (!exists) {
      conversations.value.unshift(conversation)
    }
  }

  return {
    conversations,
    loading,
    error,
    activeId,
    activeType,
    loadConversations,
    setActiveConversation,
    clearActiveConversation,
    updateConversation,
    addConversation
  }
})
