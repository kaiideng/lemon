package org.micro.lemon.monitor;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Protection strategy for a service
 * 
 * @author lry
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProtectionStrategy {
    
    /**
     * User who set this strategy
     */
    private String user;
    
    /**
     * Type of protection strategy (e.g., circuit-breaker, rate-limiter, timeout)
     */
    private String type;
    
    /**
     * Strategy configuration value
     */
    private long value;
    
}