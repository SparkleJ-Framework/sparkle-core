package net.fokinatorr.sparkle.variable;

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
     * Returns a variable with the given ID. Equivalent to {@code getVariables().get(id)}, except
     * it can return a generically typed variable.
     * @param id the ID
     * @return the respective variable
     * @param <T> the requested variable type
     * @throws ClassCastException if the variable's actual type does not match the requested one.
     * <i>Note: Java erases generic types at runtime, so the error might appear only when an attempt is made
     * to read or write the variable's value, not when the variable itself is retrieved.</i>
     */
    <T> Variable<T> getVariable(ID id);
}
