package com.yizhaoqi.smartpai.controller;

import com.yizhaoqi.smartpai.entity.ChatSession;
import com.yizhaoqi.smartpai.exception.CustomException;
import com.yizhaoqi.smartpai.repository.ChatSessionRepository;
import com.yizhaoqi.smartpai.utils.JwtUtils;
import com.yizhaoqi.smartpai.utils.LogUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/chat/sessions")
public class ChatSessionController {

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private ChatSessionRepository chatSessionRepository;

    /**
     * 获取用户的会话列表
     */
    @GetMapping
    public ResponseEntity<?> getSessions(@RequestHeader("Authorization") String token) {
        LogUtils.PerformanceMonitor monitor = LogUtils.startPerformanceMonitor("GET_CHAT_SESSIONS");
        String username = null;
        try {
            username = jwtUtils.extractUsernameFromToken(token.replace("Bearer ", ""));
            if (username == null || username.isEmpty()) {
                monitor.end("获取会话列表失败：无效token");
                throw new CustomException("无效的token", HttpStatus.UNAUTHORIZED);
            }

            String userIdStr = jwtUtils.extractUserIdFromToken(token.replace("Bearer ", ""));
            if (userIdStr == null) {
                monitor.end("获取会话列表失败：无法提取用户ID");
                throw new CustomException("无法提取用户ID", HttpStatus.UNAUTHORIZED);
            }

            Long userId = Long.parseLong(userIdStr);
            List<ChatSession> sessions = chatSessionRepository.findByUserIdOrderByUpdatedAtDesc(userId);

            LogUtils.logUserOperation(username, "GET_CHAT_SESSIONS", "list_sessions", "SUCCESS");
            monitor.end("获取会话列表成功");

            return ResponseEntity.ok(Map.of(
                "code", 200,
                "message", "获取会话列表成功",
                "data", sessions
            ));
        } catch (CustomException e) {
            LogUtils.logBusinessError("GET_CHAT_SESSIONS", username, "获取会话列表失败: %s", e, e.getMessage());
            monitor.end("获取会话列表失败: " + e.getMessage());
            return ResponseEntity.status(e.getStatus()).body(Map.of("code", e.getStatus().value(), "message", e.getMessage()));
        } catch (Exception e) {
            LogUtils.logBusinessError("GET_CHAT_SESSIONS", username, "获取会话列表异常: %s", e, e.getMessage());
            monitor.end("获取会话列表异常: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("code", 500, "message", "服务器内部错误"));
        }
    }

    /**
     * 创建新会话
     */
    @PostMapping
    public ResponseEntity<?> createSession(
            @RequestHeader("Authorization") String token,
            @RequestBody(required = false) CreateSessionRequest request) {
        LogUtils.PerformanceMonitor monitor = LogUtils.startPerformanceMonitor("CREATE_CHAT_SESSION");
        String username = null;
        try {
            username = jwtUtils.extractUsernameFromToken(token.replace("Bearer ", ""));
            if (username == null || username.isEmpty()) {
                monitor.end("创建会话失败：无效token");
                throw new CustomException("无效的token", HttpStatus.UNAUTHORIZED);
            }

            String userIdStr = jwtUtils.extractUserIdFromToken(token.replace("Bearer ", ""));
            if (userIdStr == null) {
                monitor.end("创建会话失败：无法提取用户ID");
                throw new CustomException("无法提取用户ID", HttpStatus.UNAUTHORIZED);
            }

            Long userId = Long.parseLong(userIdStr);
            ChatSession session = new ChatSession();
            session.setUserId(userId);
            session.setTitle(request != null && request.title() != null ? request.title() : "新对话");

            ChatSession savedSession = chatSessionRepository.save(session);

            LogUtils.logUserOperation(username, "CREATE_CHAT_SESSION", "create_session", "SUCCESS");
            monitor.end("创建会话成功");

            return ResponseEntity.ok(Map.of(
                "code", 200,
                "message", "创建会话成功",
                "data", savedSession
            ));
        } catch (CustomException e) {
            LogUtils.logBusinessError("CREATE_CHAT_SESSION", username, "创建会话失败: %s", e, e.getMessage());
            monitor.end("创建会话失败: " + e.getMessage());
            return ResponseEntity.status(e.getStatus()).body(Map.of("code", e.getStatus().value(), "message", e.getMessage()));
        } catch (Exception e) {
            LogUtils.logBusinessError("CREATE_CHAT_SESSION", username, "创建会话异常: %s", e, e.getMessage());
            monitor.end("创建会话异常: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("code", 500, "message", "服务器内部错误"));
        }
    }

    /**
     * 更新会话标题
     */
    @PutMapping("/{id}/title")
    public ResponseEntity<?> updateSessionTitle(
            @RequestHeader("Authorization") String token,
            @PathVariable Long id,
            @RequestBody UpdateTitleRequest request) {
        LogUtils.PerformanceMonitor monitor = LogUtils.startPerformanceMonitor("UPDATE_SESSION_TITLE");
        String username = null;
        try {
            username = jwtUtils.extractUsernameFromToken(token.replace("Bearer ", ""));
            if (username == null || username.isEmpty()) {
                monitor.end("更新标题失败：无效token");
                throw new CustomException("无效的token", HttpStatus.UNAUTHORIZED);
            }

            String userIdStr = jwtUtils.extractUserIdFromToken(token.replace("Bearer ", ""));
            if (userIdStr == null) {
                monitor.end("更新标题失败：无法提取用户ID");
                throw new CustomException("无法提取用户ID", HttpStatus.UNAUTHORIZED);
            }

            Long userId = Long.parseLong(userIdStr);
            ChatSession session = chatSessionRepository.findById(id)
                    .orElseThrow(() -> new CustomException("会话不存在", HttpStatus.NOT_FOUND));

            if (!session.getUserId().equals(userId)) {
                monitor.end("更新标题失败：无权限");
                throw new CustomException("无权限修改此会话", HttpStatus.FORBIDDEN);
            }

            session.setTitle(request.title());
            ChatSession savedSession = chatSessionRepository.save(session);

            LogUtils.logUserOperation(username, "UPDATE_SESSION_TITLE", "update_title", "SUCCESS");
            monitor.end("更新标题成功");

            return ResponseEntity.ok(Map.of(
                "code", 200,
                "message", "更新标题成功",
                "data", savedSession
            ));
        } catch (CustomException e) {
            LogUtils.logBusinessError("UPDATE_SESSION_TITLE", username, "更新标题失败: %s", e, e.getMessage());
            monitor.end("更新标题失败: " + e.getMessage());
            return ResponseEntity.status(e.getStatus()).body(Map.of("code", e.getStatus().value(), "message", e.getMessage()));
        } catch (Exception e) {
            LogUtils.logBusinessError("UPDATE_SESSION_TITLE", username, "更新标题异常: %s", e, e.getMessage());
            monitor.end("更新标题异常: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("code", 500, "message", "服务器内部错误"));
        }
    }

    /**
     * 删除会话
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteSession(
            @RequestHeader("Authorization") String token,
            @PathVariable Long id) {
        LogUtils.PerformanceMonitor monitor = LogUtils.startPerformanceMonitor("DELETE_CHAT_SESSION");
        String username = null;
        try {
            username = jwtUtils.extractUsernameFromToken(token.replace("Bearer ", ""));
            if (username == null || username.isEmpty()) {
                monitor.end("删除会话失败：无效token");
                throw new CustomException("无效的token", HttpStatus.UNAUTHORIZED);
            }

            String userIdStr = jwtUtils.extractUserIdFromToken(token.replace("Bearer ", ""));
            if (userIdStr == null) {
                monitor.end("删除会话失败：无法提取用户ID");
                throw new CustomException("无法提取用户ID", HttpStatus.UNAUTHORIZED);
            }

            Long userId = Long.parseLong(userIdStr);
            ChatSession session = chatSessionRepository.findById(id)
                    .orElseThrow(() -> new CustomException("会话不存在", HttpStatus.NOT_FOUND));

            if (!session.getUserId().equals(userId)) {
                monitor.end("删除会话失败：无权限");
                throw new CustomException("无权限删除此会话", HttpStatus.FORBIDDEN);
            }

            chatSessionRepository.delete(session);

            LogUtils.logUserOperation(username, "DELETE_CHAT_SESSION", "delete_session", "SUCCESS");
            monitor.end("删除会话成功");

            return ResponseEntity.ok(Map.of(
                "code", 200,
                "message", "删除会话成功"
            ));
        } catch (CustomException e) {
            LogUtils.logBusinessError("DELETE_CHAT_SESSION", username, "删除会话失败: %s", e, e.getMessage());
            monitor.end("删除会话失败: " + e.getMessage());
            return ResponseEntity.status(e.getStatus()).body(Map.of("code", e.getStatus().value(), "message", e.getMessage()));
        } catch (Exception e) {
            LogUtils.logBusinessError("DELETE_CHAT_SESSION", username, "删除会话异常: %s", e, e.getMessage());
            monitor.end("删除会话异常: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("code", 500, "message", "服务器内部错误"));
        }
    }
}

record CreateSessionRequest(String title) {}
record UpdateTitleRequest(String title) {}