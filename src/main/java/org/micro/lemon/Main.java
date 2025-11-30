package org.micro.lemon;

import org.micro.lemon.console.engine.ConsoleEngine;
import org.micro.lemon.console.websocket.WebSocketServer;
import org.micro.lemon.server.LemonServer;

/**
 * Main
 *
 * @author lry
 */
public class Main {

    public static void main(String[] args) {
        // Start console engine
        ConsoleEngine consoleEngine = ConsoleEngine.getInstance();
        consoleEngine.start();

        // Start WebSocket server
        WebSocketServer webSocketServer = new WebSocketServer(8081);
        new Thread(webSocketServer::start).start();

        // Start Lemon server
        new LemonServer().initialize();
    }

}
