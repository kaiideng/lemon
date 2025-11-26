package org.micro.lemon.monitor;

import lombok.Data;
import java.util.List;

/**
 * Result of strategy conflict check
 * 
 * @author lry
 */
@Data
public class ConflictResult {
    
    /**
     * Whether there is a conflict
     */
    private boolean hasConflict;
    
    /**
     * List of conflicting services
     */
    private List<String> conflictingServices;
    
    /**
     * Details about the conflicts
     */
    private List<String> conflictDetails;
    
    /**
     * Users whose strategies would be affected
     */
    private List<String> affectedUsers;
    
}