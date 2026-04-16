import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useMessageStore = defineStore('message', () => {
  const messages = ref({})
  const loading = ref(false)
  const error = ref(null)

  const getMessages = (targetId) => {
    return messages.value[targetId] || []
  }

  const setMessages = (targetId, messageList) => {
    messages.value[targetId] = messageList || []
  }

  const addMessage = (targetId, message) => {
    if (!messages.value[targetId]) {
      messages.value[targetId] = []
    }
    messages.value[targetId].push(message)
  }

  const updateMessage = (targetId, messageId, updates) => {
    const msgs = messages.value[targetId]
    if (msgs) {
      const msg = msgs.find(m => m.id === messageId)
      if (msg) {
        Object.assign(msg, updates)
      }
    }
  }

  const clearMessages = (targetId) => {
    messages.value[targetId] = []
  }

  const markAsRead = (targetId, messageId) => {
    const msgs = messages.value[targetId]
    if (msgs) {
      const msg = msgs.find(m => m.id === messageId)
      if (msg) {
        msg.status = 1
      }
    }
  }

  return {
    messages,
    loading,
    error,
    getMessages,
    setMessages,
    addMessage,
    updateMessage,
    clearMessages,
    markAsRead
  }
})
