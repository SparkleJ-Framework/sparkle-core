package ru.fokinatorr.sparkle.variable;

import java.util.Map;

/**
 * An object that stores variables mapped to IDs.
 * @param <ID> the type of variable ID
 */
public interface VariableStorage<ID> {
    /**
     * Returns an unmodifiable view over this storage's variables.
     * @return an immutable view over registered variables
     */
    Map<ID, Variable<?>> getVariables();

    /**
     * Registers a variable under the given ID.
     * @param id the ID of the variable
     * @param variable the variable
     * @throws IllegalArgumentException if a variable with the given ID is already present
     */
    void registerVariable(ID id, Variable<?> variable);

    /**
     * Returns a variable with the given ID.
     * <p>Equivalent to {@code getVariables().get(id)}.
     * @param id the ID
     * @return the respective variable
     */
    Variable<?> getVariable(ID id);
}
