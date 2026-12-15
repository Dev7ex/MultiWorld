package com.dev7ex.multiworld.api.world.generator.terrain.layer;

import org.jetbrains.annotations.NotNull;

/**
 * Represents a condition that determines whether a generation layer
 * should be applied to a specific terrain column.
 *
 * <p>Conditions can be combined to define complex generation
 * requirements based on the provided generation context.</p>
 *
 * @author Dev7ex
 * @since 15.12.2026
 */
@FunctionalInterface
public interface GenerationLayerCondition {

    GenerationLayerCondition ALWAYS = (context, localX, localZ) -> true;
    GenerationLayerCondition NEVER = (context, localX, localZ) -> false;

    /**
     * Determines whether this condition is satisfied at the specified
     * chunk-local coordinates.
     *
     * @param context the generation layer context
     * @param localX the chunk-local x-coordinate
     * @param localZ the chunk-local z-coordinate
     * @return whether the condition is satisfied
     */
    boolean matches(@NotNull final GenerationLayerContext context, final int localX, final int localZ);

    /**
     * Combines this condition with another condition using logical AND.
     *
     * @param condition the condition to combine with
     * @return the combined condition
     */
    @NotNull
    default GenerationLayerCondition and(@NotNull final GenerationLayerCondition condition) {
        return (context, localX, localZ) -> this.matches(context, localX, localZ)
                && condition.matches(context, localX, localZ);
    }

    /**
     * Combines this condition with another condition using logical OR.
     *
     * @param condition the condition to combine with
     * @return the combined condition
     */
    @NotNull
    default GenerationLayerCondition or(@NotNull final GenerationLayerCondition condition) {
        return (context, localX, localZ) -> this.matches(context, localX, localZ)
                || condition.matches(context, localX, localZ);
    }

    /**
     * Returns the logical negation of this condition.
     *
     * @return the negated condition
     */
    @NotNull
    default GenerationLayerCondition negate() {
        return (context, localX, localZ) -> !this.matches(context, localX, localZ);
    }

}