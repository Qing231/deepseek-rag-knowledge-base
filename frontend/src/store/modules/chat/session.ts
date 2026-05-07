import { request } from '@/service/request';

export const useSessionStore = defineStore('chat-session-store', () => {
  const sessions = ref<Api.Chat.Session[]>([]);
  const currentSessionId = ref<number | null>(null);
  const loading = ref(false);

  async function fetchSessions() {
    loading.value = true;
    const { error, data } = await request<Api.Chat.Session[]>({
      url: 'chat/sessions'
    });
    if (!error) {
      sessions.value = data;
      if (data.length > 0 && currentSessionId.value === null) {
        currentSessionId.value = data[0].id;
      }
    }
    loading.value = false;
  }

  async function createSession(title?: string) {
    const { error, data } = await request<Api.Chat.Session>({
      url: 'chat/sessions',
      method: 'POST',
      data: { title: title || '新对话' }
    });
    if (!error) {
      sessions.value.unshift(data);
      currentSessionId.value = data.id;
    }
    return { error, data };
  }

  async function deleteSession(id: number) {
    const { error } = await request({
      url: `chat/sessions/${id}`,
      method: 'DELETE'
    });
    if (!error) {
      const index = sessions.value.findIndex(s => s.id === id);
      if (index !== -1) {
        sessions.value.splice(index, 1);
      }
      if (currentSessionId.value === id) {
        currentSessionId.value = sessions.value.length > 0 ? sessions.value[0].id : null;
      }
    }
    return { error };
  }

  async function updateSessionTitle(id: number, title: string) {
    const { error, data } = await request<Api.Chat.Session>({
      url: `chat/sessions/${id}/title`,
      method: 'PUT',
      data: { title }
    });
    if (!error) {
      const index = sessions.value.findIndex(s => s.id === id);
      if (index !== -1) {
        sessions.value[index] = data;
      }
    }
    return { error, data };
  }

  function selectSession(id: number) {
    currentSessionId.value = id;
  }

  return {
    sessions,
    currentSessionId,
    loading,
    fetchSessions,
    createSession,
    deleteSession,
    updateSessionTitle,
    selectSession
  };
});