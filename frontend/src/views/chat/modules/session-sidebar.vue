<script setup lang="ts">
import { NButton, NInput, NScrollbar, NPopconfirm } from 'naive-ui';

const sessionStore = useSessionStore();
const { sessions, currentSessionId, loading } = storeToRefs(sessionStore);

const editingId = ref<number | null>(null);
const editingTitle = ref('');

onMounted(() => {
  sessionStore.fetchSessions();
});

function handleCreateSession() {
  sessionStore.createSession();
}

function handleSelectSession(id: number) {
  if (editingId.value !== id) {
    sessionStore.selectSession(id);
  }
}

function startEdit(session: Api.Chat.Session) {
  editingId.value = session.id;
  editingTitle.value = session.title;
}

function cancelEdit() {
  editingId.value = null;
  editingTitle.value = '';
}

async function saveEdit() {
  if (editingId.value && editingTitle.value.trim()) {
    await sessionStore.updateSessionTitle(editingId.value, editingTitle.value.trim());
  }
  cancelEdit();
}

async function handleDelete(id: number) {
  await sessionStore.deleteSession(id);
}

function formatDate(dateStr: string) {
  return dayjs(dateStr).format('MM-DD HH:mm');
}
</script>

<template>
  <div class="h-full flex-col bg-white dark:bg-#18181c border-r border-gray-200 dark:border-gray-700">
    <!-- 头部：新建对话按钮 -->
    <div class="p-4">
      <NButton type="primary" block @click="handleCreateSession">
        <template #icon>
          <icon-material-symbols:add-rounded />
        </template>
        新建对话
      </NButton>
    </div>

    <!-- 会话列表 -->
    <NScrollbar class="flex-1 px-2">
      <NSpin :show="loading">
        <div v-if="sessions.length === 0" class="py-8 text-center text-gray-400 text-sm">
          暂无对话记录
        </div>
        <div
          v-for="session in sessions"
          :key="session.id"
          :class="[
            'group p-3 rounded-lg cursor-pointer transition-all duration-200 mb-2',
            currentSessionId === session.id
              ? 'bg-primary-50 dark:bg-primary-900/20 border border-primary-200 dark:border-primary-700'
              : 'hover:bg-gray-100 dark:hover:bg-gray-800/50'
          ]"
          @click="handleSelectSession(session.id)"
        >
          <!-- 编辑状态 -->
          <div v-if="editingId === session.id" class="flex gap-2">
            <NInput
              v-model:value="editingTitle"
              size="small"
              placeholder="输入标题"
              @keydown.enter="saveEdit"
              @keydown.escape="cancelEdit"
            />
            <NButton size="small" type="primary" @click="saveEdit">保存</NButton>
            <NButton size="small" quaternary @click="cancelEdit">取消</NButton>
          </div>
          <!-- 正常状态 -->
          <div v-else class="flex items-center justify-between">
            <div class="flex-1 min-w-0">
              <div class="text-sm font-medium truncate" :class="currentSessionId === session.id ? 'text-primary' : 'text-gray-700 dark:text-gray-300'">
                {{ session.title }}
              </div>
              <div class="text-xs text-gray-400 mt-1">
                {{ formatDate(session.updatedAt) }}
              </div>
            </div>
            <!-- 操作按钮（hover显示） -->
            <div class="hidden group-hover:flex items-center gap-1">
              <NButton quaternary size="tiny" @click.stop="startEdit(session)">
                <template #icon>
                  <icon-material-symbols:edit-outline-rounded class="text-14px" />
                </template>
              </NButton>
              <NPopconfirm @positive-click="handleDelete(session.id)">
                <template #trigger>
                  <NButton quaternary size="tiny" @click.stop>
                    <template #icon>
                      <icon-material-symbols:delete-outline-rounded class="text-14px" />
                    </template>
                  </NButton>
                </template>
                确认删除此对话？
              </NPopconfirm>
            </div>
          </div>
        </div>
      </NSpin>
    </NScrollbar>
  </div>
</template>

<style scoped>
</style>