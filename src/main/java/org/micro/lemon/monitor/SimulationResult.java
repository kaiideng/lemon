package org.micro.lemon.monitor;

import lombok.Data;
import java.util.List;

/**
 * Result of service cut simulation
 * 
 * @author lry
 */
@Data
public class SimulationResult {
    
    /**
     * Service that was cut
     */
    private String cutService;
    
    /**
     * Services that would be saved from failure
     */
    private List<String> savedServices;
    
    /**
     * Services that would still fail
     */
    private List<String> lostServices;
    
    /**
     * Success rate (percentage of services saved)
     */
    private double successRate;
    
}