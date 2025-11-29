package org.micro.lemon.console.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.micro.lemon.common.dependency.ServiceDependencyManager;
import org.micro.lemon.common.dependency.ServiceDependencyManager.*;

import javax.websocket.*;
import javax.websocket.server.ServerEndpoint;
import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 服务监控WebSocket端点
 * 用于将后端的服务状态更新实时推送到前端页面
 *
 * @author lry
 */
@Slf4j
@ServerEndpoint("/service-monitor")
public class ServiceMonitorWebSocket {

    // 存储所有连接的WebSocket会话
    private static final Set<Session> sessions = Collections.synchronizedSet(new HashSet<>());
    // 服务依赖管理器实例
    private static final ServiceDependencyManager dependencyManager = ServiceDependencyManager.getInstance();

    /**
     * 当WebSocket连接建立时调用
     *
     * @param session WebSocket会话
     */
    @OnOpen
    public void onOpen(Session session) {
        sessions.add(session);
        log.info("WebSocket连接建立：会话ID={}，当前连接数={}", session.getId(), sessions.size());

        // 连接建立后，立即发送当前的服务状态和统计信息
        sendServiceStatusUpdate(session);
        sendServiceStatsUpdate(session);
    }

    /**
     * 当WebSocket连接关闭时调用
     *
     * @param session WebSocket会话
     */
    @OnClose
    public void onClose(Session session) {
        sessions.remove(session);
        log.info("WebSocket连接关闭：会话ID={}，当前连接数={}", session.getId(), sessions.size());
    }

    /**
     * 当收到WebSocket消息时调用
     *
     * @param message 收到的消息
     * @param session WebSocket会话
     */
    @OnMessage
    public void onMessage(String message, Session session) {
        log.info("收到WebSocket消息：会话ID={}，消息={}", session.getId(), message);

        try {
            // 解析收到的消息
            JSONObject jsonMessage = JSON.parseObject(message);
            String action = jsonMessage.getString("action");

            switch (action) {
                case "getServices":
                    // 获取所有服务信息
                    sendServiceStatusUpdate(session);
                    break;
                case "getStats":
                    // 获取服务状态统计信息
                    sendServiceStatsUpdate(session);
                    break;
                case "predictFailurePath":
                    // 预测故障传播路径
                    String startServiceId = jsonMessage.getString("serviceId");
                    sendFailurePathPrediction(session, startServiceId);
                    break;
                case "simulateInterception":
                    // 模拟拦截策略效果
                    String interceptServiceId = jsonMessage.getString("serviceId");
                    String userId = jsonMessage.getString("userId");
                    String userName = jsonMessage.getString("userName");
                    sendInterceptionSimulationResult(session, interceptServiceId, userId, userName);
                    break;
                case "resetSimulation":
                    // 重置模拟数据
                    resetSimulation(session);
                    break;
                default:
                    log.warn("未知的WebSocket消息动作：{}", action);
                    break;
            }
        } catch (Exception e) {
            log.error("处理WebSocket消息失败：", e);
        }
    }

    /**
     * 当WebSocket连接发生错误时调用
     *
     * @param session WebSocket会话
     * @param error   错误信息
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket连接错误：会话ID={}", session.getId(), error);
        sessions.remove(session);
    }

    /**
     * 发送服务状态更新消息
     *
     * @param session WebSocket会话
     */
    private void sendServiceStatusUpdate(Session session) {
        try {
            List<ServiceInfo> services = dependencyManager.getAllServices();
            JSONObject response = new JSONObject();
            response.put("type", "serviceStatus");
            response.put("data", services);

            session.getBasicRemote().sendText(response.toJSONString());
            log.debug("发送服务状态更新消息：会话ID={}，服务数={}", session.getId(), services.size());
        } catch (IOException e) {
            log.error("发送服务状态更新消息失败：会话ID={}", session.getId(), e);
        }
    }

    /**
     * 发送服务状态统计信息更新消息
     *
     * @param session WebSocket会话
     */
    private void sendServiceStatsUpdate(Session session) {
        try {
            JSONObject stats = new JSONObject(dependencyManager.getServiceStatusStats());
            JSONObject response = new JSONObject();
            response.put("type", "serviceStats");
            response.put("data", stats);

            session.getBasicRemote().sendText(response.toJSONString());
            log.debug("发送服务状态统计信息更新消息：会话ID={}", session.getId());
        } catch (IOException e) {
            log.error("发送服务状态统计信息更新消息失败：会话ID={}", session.getId(), e);
        }
    }

    /**
     * 发送故障传播路径预测结果消息
     *
     * @param session           WebSocket会话
     * @param startServiceId    故障起始服务ID
     */
    private void sendFailurePathPrediction(Session session, String startServiceId) {
        try {
            FailurePath failurePath = dependencyManager.predictFailurePath(startServiceId);
            JSONObject response = new JSONObject();
            response.put("type", "failurePath");
            response.put("data", failurePath);

            session.getBasicRemote().sendText(response.toJSONString());
            log.debug("发送故障传播路径预测结果消息：会话ID={}，起始服务ID={}", session.getId(), startServiceId);
        } catch (IOException e) {
            log.error("发送故障传播路径预测结果消息失败：会话ID={}", session.getId(), e);
        }
    }

    /**
     * 发送拦截策略模拟结果消息
     *
     * @param session           WebSocket会话
     * @param serviceId         要拦截的服务ID
     * @param userId            制定策略的用户ID
     * @param userName          制定策略的用户名
     */
    private void sendInterceptionSimulationResult(Session session, String serviceId, String userId, String userName) {
        try {
            InterceptionStrategy strategy = dependencyManager.simulateInterceptionStrategy(serviceId, userId, userName);
            JSONObject response = new JSONObject();
            response.put("type", "interceptionResult");
            response.put("data", strategy);

            session.getBasicRemote().sendText(response.toJSONString());
            log.debug("发送拦截策略模拟结果消息：会话ID={}，拦截服务ID={}", session.getId(), serviceId);

            // 检查是否有策略冲突，如果有则发送冲突警告
            List<StrategyConflict> conflicts = dependencyManager.getAllConflicts();
            if (!conflicts.isEmpty()) {
                StrategyConflict latestConflict = conflicts.get(conflicts.size() - 1);
                sendConflictWarning(session, latestConflict);
            }
        } catch (IOException e) {
            log.error("发送拦截策略模拟结果消息失败：会话ID={}", session.getId(), e);
        }
    }

    /**
     * 发送策略冲突警告消息
     *
     * @param session   WebSocket会话
     * @param conflict  策略冲突信息
     */
    private void sendConflictWarning(Session session, StrategyConflict conflict) {
        try {
            JSONObject response = new JSONObject();
            response.put("type", "conflictWarning");
            response.put("data", conflict);

            session.getBasicRemote().sendText(response.toJSONString());
            log.debug("发送策略冲突警告消息：会话ID={}，冲突ID={}", session.getId(), conflict.getId());
        } catch (IOException e) {
            log.error("发送策略冲突警告消息失败：会话ID={}", session.getId(), e);
        }
    }

    /**
     * 重置模拟数据
     *
     * @param session WebSocket会话
     */
    private void resetSimulation(Session session) {
        try {
            dependencyManager.resetSimulation();
            JSONObject response = new JSONObject();
            response.put("type", "simulationReset");
            response.put("data", "模拟数据已重置");

            session.getBasicRemote().sendText(response.toJSONString());
            log.debug("发送模拟数据重置消息：会话ID={}", session.getId());

            // 重置后，立即发送更新后的服务状态和统计信息
            sendServiceStatusUpdate(session);
            sendServiceStatsUpdate(session);
        } catch (IOException e) {
            log.error("发送模拟数据重置消息失败：会话ID={}", session.getId(), e);
        }
    }

    /**
     * 向所有连接的客户端广播消息
     *
     * @param message 要广播的消息
     */
    public static void broadcastMessage(String message) {
        synchronized (sessions) {
            for (Session session : sessions) {
                if (session.isOpen()) {
                    try {
                        session.getBasicRemote().sendText(message);
                    } catch (IOException e) {
                        log.error("广播消息失败：会话ID={}", session.getId(), e);
                    }
                } else {
                    sessions.remove(session);
                }
            }
        }
        log.debug("广播消息：消息={}，连接数={}", message, sessions.size());
    }
}