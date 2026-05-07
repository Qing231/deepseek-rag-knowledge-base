<script setup lang="ts">
import SessionSidebar from './modules/session-sidebar.vue';
import ChatList from './modules/chat-list.vue';
import InputBox from './modules/input-box.vue';
</script>

<template>
  <div class="h-full flex">
    <!-- 左侧：会话列表侧边栏 -->
    <div class="w-260px lt-lg:w-0 lt-lg:hidden">
      <SessionSidebar class="h-full" />
    </div>
    <!-- 右侧：聊天区域 -->
    <div class="flex-1 flex-col-stretch gap-4 min-w-0">
      <ChatList />
      <InputBox />
    </div>
  </div>
</template>

<style scoped></style>
