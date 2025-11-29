package org.micro.lemon.console;

import lombok.extern.slf4j.Slf4j;
import org.micro.lemon.common.LemonConfig;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 控制台服务器类
 * 用于提供前端页面的访问
 *
 * @author lry
 */
@Slf4j
public class ConsoleServer implements Runnable {

    private static final String CONSOLE_RESOURCE_PATH = "/console/";
    private static final String INDEX_HTML = "index.html";

    private final LemonConfig config;
    private ServerSocket serverSocket;
    private boolean running = false;

    public ConsoleServer(LemonConfig config) {
        this.config = config;
    }

    /**
     * 启动控制台服务器
     */
    public void start() {
        Thread thread = new Thread(this);
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * 停止控制台服务器
     */
    public void stop() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                log.error("关闭控制台服务器失败：", e);
            }
        }
    }

    @Override
    public void run() {
        try {
            // 获取控制台服务器端口，如果配置中没有指定，则使用默认端口 8081
            int port = config.getConsolePort() != 0 ? config.getConsolePort() : 8081;

            serverSocket = new ServerSocket(port);
            running = true;

            log.info("控制台服务器已启动，端口：{}", port);
            log.info("访问地址：http://localhost:{}", port);

            while (running) {
                try {
                    Socket socket = serverSocket.accept();
                    handleRequest(socket);
                } catch (IOException e) {
                    if (running) {
                        log.error("处理控制台请求失败：", e);
                    }
                }
            }
        } catch (IOException e) {
            log.error("启动控制台服务器失败：", e);
        } finally {
            log.info("控制台服务器已停止");
        }
    }

    /**
     * 处理HTTP请求
     *
     * @param socket 客户端Socket
     */
    private void handleRequest(Socket socket) {
        try (InputStream inputStream = socket.getInputStream();
             OutputStream outputStream = socket.getOutputStream();
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {

            // 读取HTTP请求行
            String requestLine = reader.readLine();
            if (requestLine == null) {
                return;
            }

            log.debug("收到控制台请求：{}", requestLine);

            // 解析请求行
            String[] requestParts = requestLine.split(" ");
            if (requestParts.length < 2) {
                sendBadRequestResponse(writer);
                return;
            }

            String method = requestParts[0];
            String path = requestParts[1];

            // 只处理GET请求
            if (!"GET".equalsIgnoreCase(method)) {
                sendMethodNotAllowedResponse(writer);
                return;
            }

            // 处理根路径请求，返回index.html
            if (path.equals("/") || path.equals("/index.html")) {
                sendFileResponse(writer, INDEX_HTML);
            } else {
                // 处理其他资源请求
                String resourcePath = path.startsWith("/") ? path.substring(1) : path;
                sendFileResponse(writer, resourcePath);
            }
        } catch (IOException e) {
            log.error("处理控制台请求失败：", e);
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                log.error("关闭客户端Socket失败：", e);
            }
        }
    }

    /**
     * 发送文件响应
     *
     * @param writer  响应写入器
     * @param filePath 文件路径
     */
    private void sendFileResponse(BufferedWriter writer, String filePath) throws IOException {
        // 构建资源文件的完整路径
        String resourcePath = CONSOLE_RESOURCE_PATH + filePath;

        // 从类路径中获取资源文件
        InputStream resourceStream = getClass().getResourceAsStream(resourcePath);
        if (resourceStream == null) {
            // 如果资源文件不存在，返回404错误
            sendNotFoundResponse(writer);
            return;
        }

        // 读取资源文件内容
        String content = readResourceContent(resourceStream);

        // 确定文件的MIME类型
        String mimeType = getMimeType(filePath);

        // 发送HTTP响应头
        writer.write("HTTP/1.1 200 OK\r\n");
        writer.write("Content-Type: " + mimeType + "; charset=UTF-8\r\n");
        writer.write("Content-Length: " + content.getBytes(StandardCharsets.UTF_8).length + "\r\n");
        writer.write("\r\n");

        // 发送文件内容
        writer.write(content);
        writer.flush();

        log.debug("发送文件响应：{}，大小：{}字节", filePath, content.length());
    }

    /**
     * 读取资源文件内容
     *
     * @param resourceStream 资源文件输入流
     * @return 资源文件内容
     */
    private String readResourceContent(InputStream resourceStream) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resourceStream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }

    /**
     * 确定文件的MIME类型
     *
     * @param filePath 文件路径
     * @return MIME类型
     */
    private String getMimeType(String filePath) {
        if (filePath.endsWith(".html") || filePath.endsWith(".htm")) {
            return "text/html";
        } else if (filePath.endsWith(".css")) {
            return "text/css";
        } else if (filePath.endsWith(".js")) {
            return "application/javascript";
        } else if (filePath.endsWith(".json")) {
            return "application/json";
        } else if (filePath.endsWith(".png")) {
            return "image/png";
        } else if (filePath.endsWith(".jpg") || filePath.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (filePath.endsWith(".gif")) {
            return "image/gif";
        } else if (filePath.endsWith(".svg")) {
            return "image/svg+xml";
        } else {
            // 默认MIME类型
            return "application/octet-stream";
        }
    }

    /**
     * 发送400 Bad Request响应
     *
     * @param writer 响应写入器
     */
    private void sendBadRequestResponse(BufferedWriter writer) throws IOException {
        writer.write("HTTP/1.1 400 Bad Request\r\n");
        writer.write("Content-Type: text/html; charset=UTF-8\r\n");
        writer.write("\r\n");
        writer.write("<html><body><h1>400 Bad Request</h1></body></html>");
        writer.flush();
    }

    /**
     * 发送405 Method Not Allowed响应
     *
     * @param writer 响应写入器
     */
    private void sendMethodNotAllowedResponse(BufferedWriter writer) throws IOException {
        writer.write("HTTP/1.1 405 Method Not Allowed\r\n");
        writer.write("Content-Type: text/html; charset=UTF-8\r\n");
        writer.write("Allow: GET\r\n");
        writer.write("\r\n");
        writer.write("<html><body><h1>405 Method Not Allowed</h1></body></html>");
        writer.flush();
    }

    /**
     * 发送404 Not Found响应
     *
     * @param writer 响应写入器
     */
    private void sendNotFoundResponse(BufferedWriter writer) throws IOException {
        writer.write("HTTP/1.1 404 Not Found\r\n");
        writer.write("Content-Type: text/html; charset=UTF-8\r\n");
        writer.write("\r\n");
        writer.write("<html><body><h1>404 Not Found</h1></body></html>");
        writer.flush();
    }
}