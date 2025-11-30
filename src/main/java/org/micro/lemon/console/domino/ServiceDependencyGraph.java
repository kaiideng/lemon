package org.micro.lemon.console.domino;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service Dependency Graph
 *
 * @author lry
 */
@Slf4j
public class ServiceDependencyGraph {

    private final Map<String, ServiceNode> serviceMap = new ConcurrentHashMap<>();

    /**
     * Add service node
     *
     * @param node service node
     */
    public void addServiceNode(ServiceNode node) {
        if (node == null || node.getId() == null) {
            return;
        }

        serviceMap.put(node.getId(), node);
        // Update dependents for dependencies
        if (node.getDependencies() != null) {
            for (String dependencyId : node.getDependencies()) {
                ServiceNode dependencyNode = serviceMap.get(dependencyId);
                if (dependencyNode != null && dependencyNode.getDependents() != null) {
                    dependencyNode.getDependents().add(node.getId());
                }
            }
        }
    }

    /**
     * Remove service node
     *
     * @param serviceId service ID
     */
    public void removeServiceNode(String serviceId) {
        if (serviceId == null) {
            return;
        }

        ServiceNode node = serviceMap.remove(serviceId);
        if (node != null && node.getDependencies() != null) {
            // Update dependents for dependencies
            for (String dependencyId : node.getDependencies()) {
                ServiceNode dependencyNode = serviceMap.get(dependencyId);
                if (dependencyNode != null && dependencyNode.getDependents() != null) {
                    dependencyNode.getDependents().remove(serviceId);
                }
            }
        }
    }

    /**
     * Update service status
     *
     * @param serviceId service ID
     * @param status    service status
     */
    public void updateServiceStatus(String serviceId, ServiceNode.Status status) {
        if (serviceId == null || status == null) {
            return;
        }

        ServiceNode node = serviceMap.get(serviceId);
        if (node != null) {
            node.setStatus(status);
            node.setLastUpdateTime(new Date());
        }
    }

    /**
     * Update service protection strategy
     *
     * @param serviceId         service ID
     * @param protectionStrategy protection strategy
     * @param updateUser         update user
     */
    public void updateServiceProtectionStrategy(String serviceId, ServiceNode.ProtectionStrategy protectionStrategy, String updateUser) {
        if (serviceId == null || protectionStrategy == null) {
            return;
        }

        ServiceNode node = serviceMap.get(serviceId);
        if (node != null) {
            node.setProtectionStrategy(protectionStrategy);
            node.setStrategyUpdateUser(updateUser);
            node.setStrategyUpdateTime(new Date());
        }
    }

    /**
     * Get service node by ID
     *
     * @param serviceId service ID
     * @return service node
     */
    public ServiceNode getServiceNode(String serviceId) {
        return serviceMap.get(serviceId);
    }

    /**
     * Get all service nodes
     *
     * @return all service nodes
     */
    public Collection<ServiceNode> getAllServiceNodes() {
        return serviceMap.values();
    }

    /**
     * Get service dependency chain
     *
     * @param serviceId service ID
     * @return dependency chain
     */
    public List<String> getDependencyChain(String serviceId) {
        if (serviceId == null) {
            return Collections.emptyList();
        }

        List<String> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        dfsDependencyChain(serviceId, chain, visited);
        return chain;
    }

    private void dfsDependencyChain(String serviceId, List<String> chain, Set<String> visited) {
        if (visited.contains(serviceId)) {
            return;
        }

        visited.add(serviceId);
        ServiceNode node = serviceMap.get(serviceId);
        if (node == null) {
            return;
        }

        chain.add(serviceId);
        if (node.getDependencies() != null) {
            for (String dependencyId : node.getDependencies()) {
                dfsDependencyChain(dependencyId, chain, visited);
            }
        }
    }

    /**
     * Get service impact chain (domino effect)
     *
     * @param serviceId service ID
     * @return impact chain
     */
    public List<String> getImpactChain(String serviceId) {
        if (serviceId == null) {
            return Collections.emptyList();
        }

        List<String> chain = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        dfsImpactChain(serviceId, chain, visited);
        return chain;
    }

    private void dfsImpactChain(String serviceId, List<String> chain, Set<String> visited) {
        if (visited.contains(serviceId)) {
            return;
        }

        visited.add(serviceId);
        ServiceNode node = serviceMap.get(serviceId);
        if (node == null) {
            return;
        }

        chain.add(serviceId);
        if (node.getDependents() != null) {
            for (String dependentId : node.getDependents()) {
                dfsImpactChain(dependentId, chain, visited);
            }
        }
    }

    /**
     * Simulate domino effect when a service fails
     *
     * @param failedServiceId failed service ID
     * @return simulation result
     */
    public DominoSimulationResult simulateDominoEffect(String failedServiceId) {
        if (failedServiceId == null) {
            return new DominoSimulationResult();
        }

        DominoSimulationResult result = new DominoSimulationResult();
        result.setFailedServiceId(failedServiceId);

        List<ImpactEvent> impactEvents = new ArrayList<>();
        Queue<ImpactEvent> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();

        // Add initial failed service
        ServiceNode failedNode = serviceMap.get(failedServiceId);
        if (failedNode == null) {
            return result;
        }

        ImpactEvent initialEvent = new ImpactEvent();
        initialEvent.setServiceId(failedServiceId);
        initialEvent.setImpactTime(new Date());
        initialEvent.setReason("Service failed");
        impactEvents.add(initialEvent);
        queue.offer(initialEvent);
        visited.add(failedServiceId);

        // Simulate domino effect
        while (!queue.isEmpty()) {
            ImpactEvent currentEvent = queue.poll();
            ServiceNode currentNode = serviceMap.get(currentEvent.getServiceId());
            if (currentNode == null || currentNode.getDependents() == null) {
                continue;
            }

            // Simulate propagation delay (1-5 seconds)
            long delay = 1000 + (long) (Math.random() * 4000);
            Date nextImpactTime = new Date(currentEvent.getImpactTime().getTime() + delay);

            for (String dependentId : currentNode.getDependents()) {
                if (visited.contains(dependentId)) {
                    continue;
                }

                ServiceNode dependentNode = serviceMap.get(dependentId);
                if (dependentNode == null) {
                    continue;
                }

                // Check if dependent service has protection strategy
                if (dependentNode.getProtectionStrategy() == ServiceNode.ProtectionStrategy.ISOLATE ||
                        dependentNode.getProtectionStrategy() == ServiceNode.ProtectionStrategy.CIRCUIT_BREAKER) {
                    continue;
                }

                ImpactEvent impactEvent = new ImpactEvent();
                impactEvent.setServiceId(dependentId);
                impactEvent.setImpactTime(nextImpactTime);
                impactEvent.setReason("Dependency failed: " + currentEvent.getServiceId());
                impactEvents.add(impactEvent);
                queue.offer(impactEvent);
                visited.add(dependentId);
            }
        }

        result.setImpactEvents(impactEvents);
        return result;
    }

    /**
     * Find optimal service to cut to prevent domino effect
     *
     * @param failedServiceId failed service ID
     * @return optimal cut service ID
     */
    public String findOptimalCutService(String failedServiceId) {
        if (failedServiceId == null) {
            return null;
        }

        List<String> impactChain = getImpactChain(failedServiceId);
        if (impactChain.size() <= 1) {
            return null;
        }

        // Calculate impact score for each service in the chain (excluding the failed service)
        Map<String, Integer> impactScoreMap = new HashMap<>();
        for (int i = 1; i < impactChain.size(); i++) {
            String serviceId = impactChain.get(i);
            int score = calculateImpactScore(serviceId);
            impactScoreMap.put(serviceId, score);
        }

        // Find service with highest impact score
        return impactScoreMap.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    /**
     * Calculate impact score for a service
     *
     * @param serviceId service ID
     * @return impact score
     */
    private int calculateImpactScore(String serviceId) {
        if (serviceId == null) {
            return 0;
        }

        List<String> impactChain = getImpactChain(serviceId);
        return impactChain.size() - 1; // Exclude the service itself
    }

    /**
     * Check if a strategy update will conflict with others
     *
     * @param serviceId         service ID
     * @param protectionStrategy protection strategy
     * @return list of conflicting strategies
     */
    public List<ConflictInfo> checkStrategyConflict(String serviceId, ServiceNode.ProtectionStrategy protectionStrategy) {
        if (serviceId == null || protectionStrategy == null) {
            return Collections.emptyList();
        }

        List<ConflictInfo> conflicts = new ArrayList<>();
        ServiceNode node = serviceMap.get(serviceId);
        if (node == null) {
            return conflicts;
        }

        // Check if this strategy will affect dependent services' strategies
        if (node.getDependents() != null) {
            for (String dependentId : node.getDependents()) {
                ServiceNode dependentNode = serviceMap.get(dependentId);
                if (dependentNode == null || dependentNode.getProtectionStrategy() == ServiceNode.ProtectionStrategy.NONE) {
                    continue;
                }

                // If current service is isolated or circuit broken, dependent services' strategies may be affected
                if (protectionStrategy == ServiceNode.ProtectionStrategy.ISOLATE ||
                        protectionStrategy == ServiceNode.ProtectionStrategy.CIRCUIT_BREAKER) {
                    ConflictInfo conflict = new ConflictInfo();
                    conflict.setAffectedServiceId(dependentId);
                    conflict.setAffectedUser(dependentNode.getStrategyUpdateUser());
                    conflict.setConflictReason("Service " + serviceId + " is being " + protectionStrategy + ", which may make service " + dependentId + "'s strategy ineffective");
                    conflicts.add(conflict);
                }
            }
        }

        // Check if this strategy will be affected by dependency services' strategies
        if (node.getDependencies() != null) {
            for (String dependencyId : node.getDependencies()) {
                ServiceNode dependencyNode = serviceMap.get(dependencyId);
                if (dependencyNode == null || dependencyNode.getProtectionStrategy() == ServiceNode.ProtectionStrategy.NONE) {
                    continue;
                }

                // If dependency service is degraded, current service's strategy may be affected
                if (dependencyNode.getProtectionStrategy() == ServiceNode.ProtectionStrategy.DEGRADE) {
                    ConflictInfo conflict = new ConflictInfo();
                    conflict.setAffectedServiceId(serviceId);
                    conflict.setAffectedUser(node.getStrategyUpdateUser());
                    conflict.setConflictReason("Service " + dependencyId + " is being degraded, which may make service " + serviceId + "'s strategy ineffective");
                    conflicts.add(conflict);
                }
            }
        }

        return conflicts;
    }

    /**
     * Domino Simulation Result
     */
    @Data
    public static class DominoSimulationResult {
        private String failedServiceId;
        private List<ImpactEvent> impactEvents;
    }

    /**
     * Impact Event
     */
    @Data
    public static class ImpactEvent {
        private String serviceId;
        private Date impactTime;
        private String reason;
    }

    /**
     * Conflict Info
     */
    @Data
    public static class ConflictInfo {
        private String affectedServiceId;
        private String affectedUser;
        private String conflictReason;
    }

}
