package org.micro.lemon.common.dependency;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * 服务依赖管理器测试类
 * 用于测试服务依赖管理器的核心功能
 *
 * @author lry
 */
public class ServiceDependencyManagerTest {

    private static ServiceDependencyManager dependencyManager;

    @BeforeClass
    public static void setUp() {
        // 初始化服务依赖管理器
        dependencyManager = ServiceDependencyManager.getInstance();
    }

    @AfterClass
    public static void tearDown() {
        // 关闭服务依赖管理器
        dependencyManager.shutdown();
    }

    /**
     * 测试获取所有服务信息
     */
    @Test
    public void testGetAllServices() {
        List<ServiceDependencyManager.ServiceInfo> services = dependencyManager.getAllServices();
        assertNotNull(services);
        assertEquals(200, services.size());
        System.out.println("测试获取所有服务信息：成功，共 " + services.size() + " 个服务");
    }

    /**
     * 测试获取服务状态统计信息
     */
    @Test
    public void testGetServiceStatusStats() {
        Map<String, Integer> stats = dependencyManager.getServiceStatusStats();
        assertNotNull(stats);
        assertTrue(stats.containsKey("healthy"));
        assertTrue(stats.containsKey("failed"));
        assertTrue(stats.containsKey("intercepted"));

        int total = stats.get("healthy") + stats.get("failed") + stats.get("intercepted");
        assertEquals(200, total);
        System.out.println("测试获取服务状态统计信息：成功，健康服务数=" + stats.get("healthy") + ", 故障服务数=" + stats.get("failed") + ", 已拦截服务数=" + stats.get("intercepted"));
    }

    /**
     * 测试预测故障传播路径
     */
    @Test
    public void testPredictFailurePath() {
        String startServiceId = "1";
        ServiceDependencyManager.FailurePath failurePath = dependencyManager.predictFailurePath(startServiceId);
        assertNotNull(failurePath);
        assertEquals(startServiceId, failurePath.getStartServiceId());
        assertNotNull(failurePath.getPath());
        assertFalse(failurePath.getPath().isEmpty());
        assertNotNull(failurePath.getEstimatedTimes());
        assertEquals(failurePath.getPath().size(), failurePath.getEstimatedTimes().size());
        System.out.println("测试预测故障传播路径：成功，起始服务=" + startServiceId + ", 路径长度=" + failurePath.getPath().size());
    }

    /**
     * 测试模拟拦截策略效果
     */
    @Test
    public void testSimulateInterceptionStrategy() {
        String serviceId = "1";
        String userId = "user1";
        String userName = "用户1";
        ServiceDependencyManager.InterceptionStrategy strategy = dependencyManager.simulateInterceptionStrategy(serviceId, userId, userName);
        assertNotNull(strategy);
        assertEquals(serviceId, strategy.getServiceId());
        assertEquals(userId, strategy.getUserId());
        assertEquals(userName, strategy.getUserName());
        assertNotNull(strategy.getProtectedServices());
        assertNotNull(strategy.getAffectedServices());
        System.out.println("测试模拟拦截策略效果：成功，拦截服务=" + serviceId + ", 保护服务数=" + strategy.getProtectedServices().size() + ", 影响服务数=" + strategy.getAffectedServices().size());
    }

    /**
     * 测试重置模拟数据
     */
    @Test
    public void testResetSimulation() {
        // 先模拟一个拦截策略
        String serviceId = "1";
        String userId = "user1";
        String userName = "用户1";
        dependencyManager.simulateInterceptionStrategy(serviceId, userId, userName);

        // 重置模拟数据
        dependencyManager.resetSimulation();

        // 验证所有策略都已清空
        List<ServiceDependencyManager.InterceptionStrategy> strategies = dependencyManager.getAllStrategies();
        assertTrue(strategies.isEmpty());

        // 验证所有冲突都已清空
        List<ServiceDependencyManager.StrategyConflict> conflicts = dependencyManager.getAllConflicts();
        assertTrue(conflicts.isEmpty());

        System.out.println("测试重置模拟数据：成功");
    }
}