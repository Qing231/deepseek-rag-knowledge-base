<script setup lang="ts">
// eslint-disable-next-line @typescript-eslint/no-unused-vars
import { nextTick, onMounted } from 'vue';
import { VueMarkdownIt } from 'vue-markdown-shiki';
import { formatDate } from '@/utils/common';
import { NCard, NAvatar, NText, NButton } from 'naive-ui';
defineOptions({ name: 'ChatMessage' });

const props = defineProps<{
  msg: Api.Chat.Message,
  sessionId?: string
}>();

const authStore = useAuthStore();

function handleCopy(content: string) {
  navigator.clipboard.writeText(content);
  window.$message?.success('已复制');
}

const chatStore = useChatStore();

// 存储文件名和对应的事件处理
const sourceFiles = ref<Array<{fileName: string, id: string, referenceNumber: number, fileMd5?: string}>>([]);

// 处理来源文件点击事件
async function handleSourceFileClick(fileInfo: { fileName: string, referenceNumber: number, fileMd5?: string }) {
  const { fileName, referenceNumber, fileMd5: extractedMd5 } = fileInfo;
  console.log('点击了来源文件:', fileName, '引用编号:', referenceNumber, '提取的MD5:', extractedMd5, '会话ID:', props.sessionId);

  try {
    window.$message?.loading(`正在获取文件下载链接: ${fileName}`, {
      duration: 0,
      closable: false
    });

    let targetMd5 = null;

    // 方案1：优先使用从引用中直接提取的MD5
    if (extractedMd5) {
      console.log('使用从引用中提取的MD5:', extractedMd5);
      targetMd5 = extractedMd5;
    }
    // 方案2：如果没有提取到MD5，则通过后端API查询
    else if (props.sessionId) {
      try {
        console.log('步骤1: 通过API查询引用MD5', { sessionId: props.sessionId, referenceNumber });
        const { error: md5Error, data: md5Data } = await request<Api.Document.ReferenceMd5Response>({
          url: 'documents/reference-md5',
          params: {
            sessionId: props.sessionId,
            referenceNumber: referenceNumber.toString()
          },
          baseURL: '/proxy-api'
        });

        console.log('引用MD5查询结果:', { error: md5Error, data: md5Data });

        if (!md5Error && md5Data?.fileMd5) {
          targetMd5 = md5Data.fileMd5;
        }
      } catch (md5Err) {
        console.warn('通过API查询MD5失败:', md5Err);
      }
    }

    // 如果获取到了MD5，使用MD5精确下载
    if (targetMd5) {
      console.log('步骤2: 使用MD5下载文件', targetMd5);
      const { error: downloadError, data: downloadData } = await request<Api.Document.DownloadResponse>({
        url: 'documents/download-by-md5',
        params: {
          fileMd5: targetMd5,
          token: authStore.token
        },
        baseURL: '/proxy-api'
      });

      console.log('文件下载结果:', { error: downloadError, data: downloadData });

      window.$message?.destroyAll();

      if (!downloadError && downloadData?.downloadUrl) {
        window.open(downloadData.downloadUrl, '_blank');
        window.$message?.success(`文件下载链接已打开: ${downloadData.fileName || fileName}`);
        return;
      }
    }

    // 降级方案：使用文件名下载（向后兼容）
    console.log('降级方案: 使用文件名下载', fileName);
    const { error, data } = await request<Api.Document.DownloadResponse>({
      url: 'documents/download',
      params: {
        fileName: fileName,
        token: authStore.token
      },
      baseURL: '/proxy-api'
    });

    window.$message?.destroyAll();

    if (error) {
      window.$message?.error(`文件下载失败: ${error.response?.data?.message || '未知错误'}`);
      return;
    }

    if (data?.downloadUrl) {
      window.open(data.downloadUrl, '_blank');
      window.$message?.success(`文件下载链接已打开: ${data.fileName || fileName}`);
    } else {
      window.$message?.error('未能获取到下载链接');
    }
  } catch (err) {
    window.$message?.destroyAll();
    console.error('文件下载失败:', err);
    window.$message?.error(`文件下载失败: ${fileName}`);
  }
}

// 处理内容点击事件（事件委托）
function handleContentClick(event: MouseEvent) {
  const target = event.target as HTMLElement;

  // 检查点击的是否是文件链接（通过文本内容匹配）
  const textContent = target.textContent || '';
  const sourcePattern = /^来源#\d+:/;
  if (sourcePattern.test(textContent)) {
    // 从文本中提取引用编号
    const match = textContent.match(/来源#(\d+):/);
    if (match) {
      const referenceNumber = parseInt(match[1], 10);
      const parentText = target.parentElement?.textContent || textContent;
      // 提取文件名
      const fileNameMatch = parentText.match(/来源#\d+:\s*([^|\n]+)/);
      const fileName = fileNameMatch ? fileNameMatch[1].trim() : '未知文件';

      handleSourceFileClick({
        fileName,
        referenceNumber
      });
    }
  }
}

const content = computed(() => {
  chatStore.scrollToBottom?.();
  return props.msg.content ?? '';
});
</script>

<template>
  <div class="mb-6 flex-col gap-2">
    <!-- 用户消息：右侧显示 -->
    <div v-if="msg.role === 'user'" class="flex items-start gap-3 justify-end">
      <div class="flex-col gap-1 items-end max-w-70%">
        <div class="flex items-center gap-2">
          <NText class="text-3 color-gray-500">{{ formatDate(msg.timestamp) }}</NText>
          <NText class="text-4 font-bold">{{ authStore.userInfo.username }}</NText>
        </div>
        <div class="message-bubble-user px-4 py-3 rounded-2xl rounded-br-sm bg-gradient-to-r from-primary-500 to-primary-600 text-white shadow-lg">
          <NText class="text-4">{{ content }}</NText>
        </div>
      </div>
      <NAvatar round class="bg-success shadow-md" :size="40">
        <SvgIcon icon="ph:user-circle" class="text-icon-large color-white" />
      </NAvatar>
    </div>

    <!-- AI消息：左侧显示 -->
    <div v-else class="flex items-start gap-3">
      <NAvatar round class="bg-primary shadow-md" :size="40">
        <SystemLogo class="text-6 text-white" />
      </NAvatar>
      <div class="flex-col gap-1 max-w-70%">
        <div class="flex items-center gap-2">
          <NText class="text-4 font-bold text-primary">派聪明</NText>
          <NText class="text-3 color-gray-500">{{ formatDate(msg.timestamp) }}</NText>
        </div>
        <!-- 加载状态 -->
        <NText v-if="msg.status === 'pending'">
          <icon-eos-icons:three-dots-loading class="text-8" />
        </NText>
        <!-- 错误状态 -->
        <NCard v-else-if="msg.status === 'error'" embedded class="shadow-sm border border-red-200 dark:border-red-800">
          <NText class="italic text-red-500">服务器繁忙，请稍后再试</NText>
        </NCard>
        <!-- 正常消息 -->
        <NCard v-else embedded class="shadow-md hover:shadow-lg transition-shadow duration-200" @click="handleContentClick">
          <!-- assistant 消息使用 VueMarkdownIt 渲染 -->
          <VueMarkdownIt v-if="msg.role === 'assistant'" :content="msg.content ?? ''" />
          <!-- 用户消息直接显示 -->
          <NText v-else class="text-4">{{ content }}</NText>
        </NCard>
      </div>
    </div>

    <!-- 操作按钮 -->
    <div v-if="msg.status !== 'pending'" class="flex gap-2 ml-12" :class="msg.role === 'user' ? 'justify-end pr-12' : ''">
      <NButton quaternary size="tiny" @click="handleCopy(msg.content)">
        <template #icon>
          <icon-mynaui:copy class="text-14px" />
        </template>
        复制
      </NButton>
    </div>
  </div>
</template>

<style scoped lang="scss">
.message-bubble-user {
  word-wrap: break-word;
  max-width: 100%;
}
</style>
:deep(.n-card__content) {
  padding: 16px !important;
}

:deep(.markdown-body) {
  background: transparent !important;
}
</style>
