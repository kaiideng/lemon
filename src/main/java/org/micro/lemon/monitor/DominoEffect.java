package org.micro.lemon.monitor;

import lombok.Data;
import java.util.List;

/**
 * Result of domino effect simulation
 * 
 * @author lry
 */
@Data
public class DominoEffect {
    
    /**
     * The service that initially failed
     */
    private String rootCauseService;
    
    /**
     * List of services that would fail in sequence
     */
    private List<String> failingServices;
    
    /**
     * Estimated time (in milliseconds) for each failure
     */
    private List<Long> failureTimes;
    
    /**
     * Total number of services affected
     */
    private int totalAffected;
    
}