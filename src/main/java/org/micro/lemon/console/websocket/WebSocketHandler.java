package org.micro.lemon.console.websocket;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.codec.http.websocketx.WebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.micro.lemon.console.engine.ConsoleEngine;

import java.util.concurrent.CopyOnWriteArraySet;

/**
 * WebSocket Handler
 *
 * @author lry
 */
@Slf4j
public class WebSocketHandler extends SimpleChannelInboundHandler<WebSocketFrame> {

    private static final CopyOnWriteArraySet<ChannelHandlerContext> channels = new CopyOnWriteArraySet<>();
    private final ConsoleEngine consoleEngine = ConsoleEngine.getInstance();

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        channels.add(ctx);
        log.info("WebSocket channel active: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        channels.remove(ctx);
        log.info("WebSocket channel inactive: {}", ctx.channel().remoteAddress());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, WebSocketFrame frame) throws Exception {
        if (frame instanceof TextWebSocketFrame) {
            String text = ((TextWebSocketFrame) frame).text();
            log.info("Received WebSocket message: {}", text);

            try {
                JSONObject jsonObject = JSON.parseObject(text);
                String type = jsonObject.getString("type");
                JSONObject data = jsonObject.getJSONObject("data");

                switch (type) {
                    case "getAllServices":
                        handleGetAllServices(ctx);
                        break;
                    case "getImpactChain":
                        handleGetImpactChain(ctx, data);
                        break;
                    case "simulateDominoEffect":
                        handleSimulateDominoEffect(ctx, data);
                        break;
                    case "findOptimalCutService":
                        handleFindOptimalCutService(ctx, data);
                        break;
                    case "updateProtectionStrategy":
                        handleUpdateProtectionStrategy(ctx, data);
                        break;
                    default:
                        log.warn("Unknown WebSocket message type: {}", type);
                }
            } catch (Exception e) {
                log.error("Error processing WebSocket message", e);
                sendErrorResponse(ctx, "Error processing message");
            }
        }
    }

    /**
     * Handle get all services request
     *
     * @param ctx channel handler context
     */
    private void handleGetAllServices(ChannelHandlerContext ctx) {
        JSONObject response = new JSONObject();
        response.put("type", "allServices");
        response.put("data", consoleEngine.getAllServiceNodes());
        sendResponse(ctx, response);
    }

    /**
     * Handle get impact chain request
     *
     * @param ctx  channel handler context
     * @param data request data
     */
    private void handleGetImpactChain(ChannelHandlerContext ctx, JSONObject data) {
        String serviceId = data.getString("serviceId");
        if (serviceId == null) {
            sendErrorResponse(ctx, "Missing serviceId");
            return;
        }

        JSONObject response = new JSONObject();
        response.put("type", "impactChain");
        response.put("data", consoleEngine.getImpactChain(serviceId));
        sendResponse(ctx, response);
    }

    /**
     * Handle simulate domino effect request
     *
     * @param ctx  channel handler context
     * @param data request data
     */
    private void handleSimulateDominoEffect(ChannelHandlerContext ctx, JSONObject data) {
        String serviceId = data.getString("serviceId");
        if (serviceId == null) {
            sendErrorResponse(ctx, "Missing serviceId");
            return;
        }

        JSONObject response = new JSONObject();
        response.put("type", "dominoSimulationResult");
        response.put("data", consoleEngine.simulateDominoEffect(serviceId));
        sendResponse(ctx, response);
    }

    /**
     * Handle find optimal cut service request
     *
     * @param ctx  channel handler context
     * @param data request data
     */
    private void handleFindOptimalCutService(ChannelHandlerContext ctx, JSONObject data) {
        String serviceId = data.getString("serviceId");
        if (serviceId == null) {
            sendErrorResponse(ctx, "Missing serviceId");
            return;
        }

        JSONObject response = new JSONObject();
        response.put("type", "optimalCutService");
        response.put("data", consoleEngine.findOptimalCutService(serviceId));
        sendResponse(ctx, response);
    }

    /**
     * Handle update protection strategy request
     *
     * @param ctx  channel handler context
     * @param data request data
     */
    private void handleUpdateProtectionStrategy(ChannelHandlerContext ctx, JSONObject data) {
        String serviceId = data.getString("serviceId");
        String strategy = data.getString("strategy");
        String user = data.getString("user");

        if (serviceId == null || strategy == null || user == null) {
            sendErrorResponse(ctx, "Missing required parameters");
            return;
        }

        JSONObject response = new JSONObject();
        response.put("type", "strategyUpdateResult");
        response.put("data", consoleEngine.updateServiceProtectionStrategy(serviceId, strategy, user));
        sendResponse(ctx, response);
    }

    /**
     * Send response to client
     *
     * @param ctx      channel handler context
     * @param response response object
     */
    private void sendResponse(ChannelHandlerContext ctx, JSONObject response) {
        ctx.writeAndFlush(new TextWebSocketFrame(response.toJSONString()));
    }

    /**
     * Send error response to client
     *
     * @param ctx   channel handler context
     * @param error error message
     */
    private void sendErrorResponse(ChannelHandlerContext ctx, String error) {
        JSONObject response = new JSONObject();
        response.put("type", "error");
        response.put("data", error);
        sendResponse(ctx, response);
    }

    /**
     * Broadcast message to all connected clients
     *
     * @param message message to broadcast
     */
    public static void broadcast(String message) {
        for (ChannelHandlerContext ctx : channels) {
            if (ctx.channel().isActive()) {
                ctx.writeAndFlush(new TextWebSocketFrame(message));
            }
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) throws Exception {
        log.error("WebSocket exception caught", cause);
        ctx.close();
    }

}
