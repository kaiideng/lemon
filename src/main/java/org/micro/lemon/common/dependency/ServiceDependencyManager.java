package org.micro.lemon.common.dependency;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.micro.lemon.common.LemonStatusCode;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 服务依赖管理类
 * 用于管理服务状态、依赖关系和故障传播
 *
 * @author lry
 */
@Slf4j
public class ServiceDependencyManager {

    private static ServiceDependencyManager instance;

    /**
     * 服务状态枚举
     */
    public enum ServiceStatus {
        HEALTHY,   // 健康
        FAILED,    // 故障
        INTERCEPTED// 已拦截
    }

    /**
     * 服务信息类
     */
    @Data
    public static class ServiceInfo {
        private String id;
        private String name;
        private ServiceStatus status;
        private List<String> dependencies; // 依赖的服务ID列表
        private long lastUpdateTime;
    }

    /**
     * 故障传播路径类
     */
    @Data
    public static class FailurePath {
        private String startServiceId;
        private List<String> path; // 故障传播路径上的服务ID列表
        private List<Long> estimatedTimes; // 每个服务预计故障时间
    }

    /**
     * 拦截策略类
     */
    @Data
    public static class InterceptionStrategy {
        private String id;
        private String serviceId; // 要拦截的服务ID
        private String userId; // 制定策略的用户ID
        private String userName; // 制定策略的用户名
        private long createTime;
        private List<String> protectedServices; // 该策略保护的服务ID列表
        private List<String> affectedServices; // 该策略影响的服务ID列表
    }

    /**
     * 策略冲突类
     */
    @Data
    public static class StrategyConflict {
        private String id;
        private InterceptionStrategy strategy1;
        private InterceptionStrategy strategy2;
        private List<String> conflictingServices; // 冲突的服务ID列表
        private long conflictTime;
    }

    // 服务信息映射：服务ID -> 服务信息
    private final Map<String, ServiceInfo> serviceMap = new ConcurrentHashMap<>();
    // 拦截策略映射：策略ID -> 拦截策略
    private final Map<String, InterceptionStrategy> strategyMap = new ConcurrentHashMap<>();
    // 策略冲突列表
    private final List<StrategyConflict> conflictList = Collections.synchronizedList(new ArrayList<>());

    // 定时任务执行器，用于模拟服务状态更新
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    private ServiceDependencyManager() {
        // 初始化服务数据
        initServices();
        // 启动定时更新服务状态
        startServiceStatusUpdate();
    }

    /**
     * 获取单例实例
     */
    public static synchronized ServiceDependencyManager getInstance() {
        if (instance == null) {
            instance = new ServiceDependencyManager();
        }
        return instance;
    }

    /**
     * 初始化服务数据
     */
    private void initServices() {
        for (int i = 1; i <= 200; i++) {
            ServiceInfo service = new ServiceInfo();
            service.setId(String.valueOf(i));
            service.setName("服务" + i);
            // 随机设置服务状态，7.5% 故障概率
            service.setStatus(Math.random() > 0.075 ? ServiceStatus.HEALTHY : ServiceStatus.FAILED);
            // 随机设置依赖关系，每个服务有 0-4 个依赖
            List<String> dependencies = new ArrayList<>();
            int dependencyCount = (int) (Math.random() * 5);
            for (int j = 0; j < dependencyCount; j++) {
                // 避免自依赖和重复依赖
                int dependencyId = (int) (Math.random() * 200) + 1;
                if (dependencyId != i && !dependencies.contains(String.valueOf(dependencyId))) {
                    dependencies.add(String.valueOf(dependencyId));
                }
            }
            service.setDependencies(dependencies);
            service.setLastUpdateTime(System.currentTimeMillis());

            serviceMap.put(service.getId(), service);
        }

        log.info("初始化服务数据完成，共 {} 个服务", serviceMap.size());
    }

    /**
     * 启动定时更新服务状态
     */
    private void startServiceStatusUpdate() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                // 随机更新 5 个服务的状态
                for (int i = 0; i < 5; i++) {
                    String[] serviceIds = serviceMap.keySet().toArray(new String[0]);
                    String randomServiceId = serviceIds[(int) (Math.random() * serviceIds.length)];
                    ServiceInfo service = serviceMap.get(randomServiceId);

                    // 随机改变服务状态
                    ServiceStatus[] statuses = ServiceStatus.values();
                    service.setStatus(statuses[(int) (Math.random() * statuses.length)]);
                    service.setLastUpdateTime(System.currentTimeMillis());

                    log.debug("服务状态更新：{} - {}", service.getName(), service.getStatus());
                }
            } catch (Exception e) {
                log.error("更新服务状态失败：", e);
            }
        }, 10, 10, TimeUnit.SECONDS); // 每 10 秒更新一次

        log.info("服务状态定时更新任务已启动");
    }

    /**
     * 获取所有服务信息
     */
    public List<ServiceInfo> getAllServices() {
        return new ArrayList<>(serviceMap.values());
    }

    /**
     * 根据服务ID获取服务信息
     */
    public ServiceInfo getServiceById(String serviceId) {
        return serviceMap.get(serviceId);
    }

    /**
     * 获取服务状态统计信息
     */
    public Map<String, Integer> getServiceStatusStats() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("healthy", 0);
        stats.put("failed", 0);
        stats.put("intercepted", 0);

        for (ServiceInfo service : serviceMap.values()) {
            switch (service.getStatus()) {
                case HEALTHY:
                    stats.put("healthy", stats.get("healthy") + 1);
                    break;
                case FAILED:
                    stats.put("failed", stats.get("failed") + 1);
                    break;
                case INTERCEPTED:
                    stats.put("intercepted", stats.get("intercepted") + 1);
                    break;
            }
        }

        return stats;
    }

    /**
     * 预测故障传播路径
     *
     * @param startServiceId 故障起始服务ID
     * @return 故障传播路径信息
     */
    public FailurePath predictFailurePath(String startServiceId) {
        if (!serviceMap.containsKey(startServiceId)) {
            log.error("服务不存在：{} - {}", LemonStatusCode.SERVICE_NOT_FOUND, startServiceId);
            return null;
        }

        FailurePath failurePath = new FailurePath();
        failurePath.setStartServiceId(startServiceId);

        List<String> path = new ArrayList<>();
        List<Long> estimatedTimes = new ArrayList<>();

        // 使用广度优先搜索算法查找故障传播路径
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        queue.offer(startServiceId);
        visited.add(startServiceId);

        int level = 0;
        while (!queue.isEmpty()) {
            int size = queue.size();
            for (int i = 0; i < size; i++) {
                String currentServiceId = queue.poll();
                path.add(currentServiceId);
                // 每个服务预计故障时间间隔为 3 秒
                estimatedTimes.add(System.currentTimeMillis() + level * 3000);

                // 查找依赖于当前服务的所有服务
                for (ServiceInfo service : serviceMap.values()) {
                    if (service.getDependencies().contains(currentServiceId) && !visited.contains(service.getId())) {
                        queue.offer(service.getId());
                        visited.add(service.getId());
                    }
                }
            }
            level++;

            // 最多预测 10 个服务的故障传播路径
            if (level >= 10) {
                break;
            }
        }

        failurePath.setPath(path);
        failurePath.setEstimatedTimes(estimatedTimes);

        log.info("故障传播路径预测完成：起始服务={}，路径长度={}", startServiceId, path.size());

        return failurePath;
    }

    /**
     * 模拟拦截策略效果
     *
     * @param serviceId 要拦截的服务ID
     * @param userId    制定策略的用户ID
     * @param userName  制定策略的用户名
     * @return 拦截策略效果信息
     */
    public InterceptionStrategy simulateInterceptionStrategy(String serviceId, String userId, String userName) {
        if (!serviceMap.containsKey(serviceId)) {
            log.error("服务不存在：{} - {}", LemonStatusCode.SERVICE_NOT_FOUND, serviceId);
            return null;
        }

        InterceptionStrategy strategy = new InterceptionStrategy();
        strategy.setId(UUID.randomUUID().toString());
        strategy.setServiceId(serviceId);
        strategy.setUserId(userId);
        strategy.setUserName(userName);
        strategy.setCreateTime(System.currentTimeMillis());

        List<String> protectedServices = new ArrayList<>();
        List<String> affectedServices = new ArrayList<>();

        // 查找依赖于要拦截服务的所有服务（这些服务将受到影响）
        for (ServiceInfo service : serviceMap.values()) {
            if (service.getDependencies().contains(serviceId)) {
                affectedServices.add(service.getId());
            }
        }

        // 查找被要拦截服务依赖的所有服务（这些服务将得到保护）
        ServiceInfo interceptedService = serviceMap.get(serviceId);
        protectedServices.addAll(interceptedService.getDependencies());

        strategy.setProtectedServices(protectedServices);
        strategy.setAffectedServices(affectedServices);

        // 检查是否与现有策略冲突
        checkStrategyConflicts(strategy);

        // 保存策略
        strategyMap.put(strategy.getId(), strategy);

        log.info("拦截策略模拟完成：策略ID={}，拦截服务={}，保护服务数={}，影响服务数={}",
                strategy.getId(), serviceId, protectedServices.size(), affectedServices.size());

        return strategy;
    }

    /**
     * 检查策略冲突
     *
     * @param newStrategy 新的拦截策略
     */
    private void checkStrategyConflicts(InterceptionStrategy newStrategy) {
        for (InterceptionStrategy existingStrategy : strategyMap.values()) {
            // 如果两个策略不是同一个用户制定的，并且有冲突的服务，则认为存在冲突
            if (!existingStrategy.getUserId().equals(newStrategy.getUserId())) {
                List<String> conflictingServices = new ArrayList<>();

                // 检查保护的服务是否有冲突
                for (String protectedService : newStrategy.getProtectedServices()) {
                    if (existingStrategy.getAffectedServices().contains(protectedService)) {
                        conflictingServices.add(protectedService);
                    }
                }

                // 检查影响的服务是否有冲突
                for (String affectedService : newStrategy.getAffectedServices()) {
                    if (existingStrategy.getProtectedServices().contains(affectedService)) {
                        conflictingServices.add(affectedService);
                    }
                }

                // 如果存在冲突的服务，则记录冲突
                if (!conflictingServices.isEmpty()) {
                    StrategyConflict conflict = new StrategyConflict();
                    conflict.setId(UUID.randomUUID().toString());
                    conflict.setStrategy1(existingStrategy);
                    conflict.setStrategy2(newStrategy);
                    conflict.setConflictingServices(conflictingServices);
                    conflict.setConflictTime(System.currentTimeMillis());

                    conflictList.add(conflict);

                    log.warn("策略冲突检测到：冲突ID={}，用户1={}，用户2={}，冲突服务数={}",
                            conflict.getId(), existingStrategy.getUserName(), newStrategy.getUserName(), conflictingServices.size());
                }
            }
        }
    }

    /**
     * 获取所有拦截策略
     */
    public List<InterceptionStrategy> getAllStrategies() {
        return new ArrayList<>(strategyMap.values());
    }

    /**
     * 获取所有策略冲突
     */
    public List<StrategyConflict> getAllConflicts() {
        return new ArrayList<>(conflictList);
    }

    /**
     * 重置所有模拟数据
     */
    public void resetSimulation() {
        // 清空服务状态，重新初始化
        serviceMap.clear();
        initServices();

        // 清空策略和冲突数据
        strategyMap.clear();
        conflictList.clear();

        log.info("模拟数据重置完成");
    }

    /**
     * 关闭服务依赖管理器
     */
    public void shutdown() {
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        log.info("服务依赖管理器已关闭");
    }
}