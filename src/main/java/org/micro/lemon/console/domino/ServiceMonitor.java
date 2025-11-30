package org.micro.lemon.console.domino;

import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Service Monitor
 *
 * @author lry
 */
@Slf4j
public class ServiceMonitor {

    private final ServiceDependencyGraph dependencyGraph;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final Random random = new Random();
    private boolean running = false;

    public ServiceMonitor(ServiceDependencyGraph dependencyGraph) {
        this.dependencyGraph = dependencyGraph;
    }

    /**
     * Start service monitor
     */
    public void start() {
        if (running) {
            return;
        }

        running = true;
        // Simulate service status changes every 5 seconds
        scheduler.scheduleAtFixedRate(this::simulateServiceStatusChanges, 0, 5, TimeUnit.SECONDS);
        log.info("Service monitor started");
    }

    /**
     * Stop service monitor
     */
    public void stop() {
        if (!running) {
            return;
        }

        running = false;
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("Service monitor stopped");
    }

    /**
     * Simulate service status changes
     */
    private void simulateServiceStatusChanges() {
        try {
            List<ServiceNode> allServices = dependencyGraph.getAllServiceNodes().stream()
                    .collect(java.util.stream.Collectors.toList());
            if (allServices.isEmpty()) {
                return;
            }

            // Randomly select a service to change status
            ServiceNode randomService = allServices.get(random.nextInt(allServices.size()));
            ServiceNode.Status newStatus;

            // Randomly change status with some probability
            double randomValue = random.nextDouble();
            if (randomValue < 0.1) {
                // 10% chance to set to DOWN
                newStatus = ServiceNode.Status.DOWN;
            } else if (randomValue < 0.2) {
                // 10% chance to set to WARNING
                newStatus = ServiceNode.Status.WARNING;
            } else {
                // 80% chance to set to UP
                newStatus = ServiceNode.Status.UP;
            }

            if (randomService.getStatus() != newStatus) {
                dependencyGraph.updateServiceStatus(randomService.getId(), newStatus);
                log.info("Service status changed: {} -> {}", randomService.getName(), newStatus);

                // If service is DOWN, simulate domino effect
                if (newStatus == ServiceNode.Status.DOWN) {
                    ServiceDependencyGraph.DominoSimulationResult simulationResult = dependencyGraph.simulateDominoEffect(randomService.getId());
                    log.info("Domino effect simulation result for service {}: {}", randomService.getId(), simulationResult.getImpactEvents().size() - 1 + " services affected");
                }
            }
        } catch (Exception e) {
            log.error("Error simulating service status changes", e);
        }
    }

    /**
     * Initialize sample services for demonstration
     */
    public void initializeSampleServices() {
        // Create sample service nodes
        ServiceNode serviceA = new ServiceNode();
        serviceA.setId("serviceA");
        serviceA.setName("Service A");
        serviceA.setStatus(ServiceNode.Status.UP);
        serviceA.setDependencies(null);
        serviceA.setDependents(new java.util.HashSet<>());
        serviceA.setLastUpdateTime(new Date());
        serviceA.setProtectionStrategy(ServiceNode.ProtectionStrategy.NONE);

        ServiceNode serviceB = new ServiceNode();
        serviceB.setId("serviceB");
        serviceB.setName("Service B");
        serviceB.setStatus(ServiceNode.Status.UP);
        serviceB.setDependencies(java.util.Collections.singletonList("serviceA"));
        serviceB.setDependents(new java.util.HashSet<>());
        serviceB.setLastUpdateTime(new Date());
        serviceB.setProtectionStrategy(ServiceNode.ProtectionStrategy.NONE);

        ServiceNode serviceC = new ServiceNode();
        serviceC.setId("serviceC");
        serviceC.setName("Service C");
        serviceC.setStatus(ServiceNode.Status.UP);
        serviceC.setDependencies(java.util.Collections.singletonList("serviceB"));
        serviceC.setDependents(new java.util.HashSet<>());
        serviceC.setLastUpdateTime(new Date());
        serviceC.setProtectionStrategy(ServiceNode.ProtectionStrategy.NONE);

        ServiceNode serviceD = new ServiceNode();
        serviceD.setId("serviceD");
        serviceD.setName("Service D");
        serviceD.setStatus(ServiceNode.Status.UP);
        serviceD.setDependencies(java.util.Collections.singletonList("serviceB"));
        serviceD.setDependents(new java.util.HashSet<>());
        serviceD.setLastUpdateTime(new Date());
        serviceD.setProtectionStrategy(ServiceNode.ProtectionStrategy.NONE);

        ServiceNode serviceE = new ServiceNode();
        serviceE.setId("serviceE");
        serviceE.setName("Service E");
        serviceE.setStatus(ServiceNode.Status.UP);
        serviceE.setDependencies(java.util.Arrays.asList("serviceC", "serviceD"));
        serviceE.setDependents(new java.util.HashSet<>());
        serviceE.setLastUpdateTime(new Date());
        serviceE.setProtectionStrategy(ServiceNode.ProtectionStrategy.NONE);

        // Add services to dependency graph
        dependencyGraph.addServiceNode(serviceA);
        dependencyGraph.addServiceNode(serviceB);
        dependencyGraph.addServiceNode(serviceC);
        dependencyGraph.addServiceNode(serviceD);
        dependencyGraph.addServiceNode(serviceE);

        log.info("Sample services initialized");
    }

}
