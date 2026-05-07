<script setup lang="ts">
const chatStore = useChatStore();
const { input, list, wsStatus, wsData } = storeToRefs(chatStore);

const latestMessage = computed(() => {
  return list.value[list.value.length - 1] ?? {};
});

const isSending = computed(() => {
  return (
    latestMessage.value?.role === 'assistant' && ['loading', 'pending'].includes(latestMessage.value?.status || '')
  );
});

const sendable = computed(
  () => (!input.value.message && !isSending) || ['CLOSED', 'CONNECTING'].includes(wsStatus.value)
);

watch(wsData, val => {
  const data = JSON.parse(val);
  const assistant = list.value[list.value.length - 1];

  if (data.type === 'completion' && data.status === 'finished' && assistant.status !== 'error')
    assistant.status = 'finished';
  if (data.error) assistant.status = 'error';
  else if (data.chunk) {
    assistant.status = 'loading';
    assistant.content += data.chunk;
  }
});

const handleSend = async () => {
  //  判断是否正在发送, 如果发送中，则停止ai继续响应
  if (isSending.value) {
    const { error, data } = await request<Api.Chat.Token>({ url: 'chat/websocket-token', baseURL: 'proxy-api' });
    if (error) return;

    chatStore.wsSend(JSON.stringify({ type: 'stop', _internal_cmd_token: data.cmdToken }));

    list.value[list.value.length - 1].status = 'finished';
    if (!latestMessage.value.content) list.value.pop();
    return;
  }

  list.value.push({
    content: input.value.message,
    role: 'user'
  });
  chatStore.sendMessage(input.value.message);
  list.value.push({
    content: '',
    role: 'assistant',
    status: 'pending'
  });
  input.value.message = '';
};

const inputRef = ref();
// 手动插入换行符（确保所有浏览器兼容）
const insertNewline = () => {
  const textarea = inputRef.value;
  const start = textarea.selectionStart;
  const end = textarea.selectionEnd;

  // 在光标位置插入换行符
  input.value.message = `${input.value.message.substring(0, start)}\n${input.value.message.substring(end)}`;

  // 更新光标位置（在插入的换行符之后）
  nextTick(() => {
    textarea.selectionStart = start + 1;
    textarea.selectionEnd = start + 1;
    textarea.focus(); // 确保保持焦点
  });
};

// ctrl + enter 换行
// enter 发送
const handShortcut = (e: KeyboardEvent) => {
  if (e.key === 'Enter') {
    e.preventDefault();

    if (!e.shiftKey && !e.ctrlKey) {
      handleSend();
    } else insertNewline();
  }
};
</script>

<template>
  <div class="relative w-full rounded-2xl border-2 border-primary/20 dark:border-primary/40 bg-white dark:bg-#1c1c1c shadow-lg p-4 overflow-hidden">
    <!-- 顶部渐变装饰线 -->
    <div class="absolute top-0 left-0 right-0 h-1 bg-gradient-to-r from-primary-400 via-primary-500 to-primary-600"></div>

    <textarea
      ref="inputRef"
      v-model.trim="input.message"
      placeholder="给 派聪明 发送消息..."
      class="min-h-12 w-full cursor-text resize-none border-none bg-transparent text-base text-gray-700 dark:text-gray-200 outline-none placeholder:text-gray-400"
      @keydown="handShortcut"
    />

    <div class="flex items-center justify-between pt-3 mt-2 border-t border-gray-100 dark:border-gray-700">
      <div class="flex items-center gap-2">
        <NText class="text-12px text-gray-400">
          <span class="px-1.5 py-0.5 rounded bg-gray-100 dark:bg-gray-700">Enter</span> 发送
          <span class="px-1.5 py-0.5 rounded bg-gray-100 dark:bg-gray-700 ml-2">Shift+Enter</span> 换行
        </NText>
        <div class="flex items-center text-16px ml-2">
          <NText class="text-12px">连接：</NText>
          <icon-eos-icons:loading v-if="wsStatus === 'CONNECTING'" class="color-yellow animate-spin" />
          <icon-fluent:plug-connected-checkmark-20-filled v-else-if="wsStatus === 'OPEN'" class="color-green" />
          <icon-tabler:plug-connected-x v-else class="color-red" />
        </div>
      </div>
      <NButton
        :disabled="sendable"
        strong
        circle
        type="primary"
        size="large"
        class="transition-all duration-200 hover:scale-105"
        @click="handleSend"
      >
        <template #icon>
          <icon-material-symbols:stop-rounded v-if="isSending" class="text-20px animate-pulse" />
          <icon-guidance:send v-else class="text-20px" />
        </template>
      </NButton>
    </div>
  </div>
</template>

<style scoped>
textarea:focus {
  outline: none;
}

.animate-spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}
</style>
