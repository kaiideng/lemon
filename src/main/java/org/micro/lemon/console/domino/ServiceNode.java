package org.micro.lemon.console.domino;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * Service Node
 *
 * @author lry
 */
@Data
@ToString
@EqualsAndHashCode(of = "id")
public class ServiceNode {

    /**
     * Service ID
     */
    private String id;
    /**
     * Service name
     */
    private String name;
    /**
     * Service status: UP, DOWN, WARNING
     */
    private Status status;
    /**
     * Service dependencies
     */
    private List<String> dependencies;
    /**
     * Service dependents
     */
    private Set<String> dependents;
    /**
     * Last update time
     */
    private Date lastUpdateTime;
    /**
     * Protection strategy
     */
    private ProtectionStrategy protectionStrategy;
    /**
     * Strategy update user
     */
    private String strategyUpdateUser;
    /**
     * Strategy update time
     */
    private Date strategyUpdateTime;

    public enum Status {
        UP, DOWN, WARNING
    }

    public enum ProtectionStrategy {
        NONE, ISOLATE, DEGRADE, CIRCUIT_BREAKER
    }

}
