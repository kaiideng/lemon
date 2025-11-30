package org.micro.lemon.console.engine;

import org.micro.lemon.console.domino.ServiceDependencyGraph;
import org.micro.lemon.console.domino.ServiceMonitor;

import java.util.Collection;
import java.util.List;

/**
 * Console Engine
 *
 * @author lry
 */
public class ConsoleEngine {

    private static ConsoleEngine instance;
    private final ServiceDependencyGraph dependencyGraph;
    private final ServiceMonitor serviceMonitor;

    private ConsoleEngine() {
        this.dependencyGraph = new ServiceDependencyGraph();
        this.serviceMonitor = new ServiceMonitor(dependencyGraph);
    }

    /**
     * Get singleton instance
     *
     * @return ConsoleEngine instance
     */
    public static synchronized ConsoleEngine getInstance() {
        if (instance == null) {
            instance = new ConsoleEngine();
        }
        return instance;
    }

    /**
     * Start console engine
     */
    public void start() {
        serviceMonitor.initializeSampleServices();
        serviceMonitor.start();
    }

    /**
     * Stop console engine
     */
    public void stop() {
        serviceMonitor.stop();
    }

    /**
     * Get all service nodes
     *
     * @return all service nodes
     */
    public Collection<?> getAllServiceNodes() {
        return dependencyGraph.getAllServiceNodes();
    }

    /**
     * Get service impact chain
     *
     * @param serviceId service ID
     * @return impact chain
     */
    public List<String> getImpactChain(String serviceId) {
        return dependencyGraph.getImpactChain(serviceId);
    }

    /**
     * Simulate domino effect
     *
     * @param failedServiceId failed service ID
     * @return simulation result
     */
    public ServiceDependencyGraph.DominoSimulationResult simulateDominoEffect(String failedServiceId) {
        return dependencyGraph.simulateDominoEffect(failedServiceId);
    }

    /**
     * Find optimal cut service
     *
     * @param failedServiceId failed service ID
     * @return optimal cut service ID
     */
    public String findOptimalCutService(String failedServiceId) {
        return dependencyGraph.findOptimalCutService(failedServiceId);
    }

    /**
     * Update service protection strategy
     *
     * @param serviceId         service ID
     * @param protectionStrategy protection strategy
     * @param updateUser         update user
     * @return list of conflicts
     */
    public List<ServiceDependencyGraph.ConflictInfo> updateServiceProtectionStrategy(String serviceId, String protectionStrategy, String updateUser) {
        try {
            List<ServiceDependencyGraph.ConflictInfo> conflicts = dependencyGraph.checkStrategyConflict(serviceId, org.micro.lemon.console.domino.ServiceNode.ProtectionStrategy.valueOf(protectionStrategy));
            if (conflicts.isEmpty()) {
                dependencyGraph.updateServiceProtectionStrategy(serviceId, org.micro.lemon.console.domino.ServiceNode.ProtectionStrategy.valueOf(protectionStrategy), updateUser);
            }
            return conflicts;
        } catch (IllegalArgumentException e) {
            // Invalid protection strategy
            return null;
        }
    }

}
