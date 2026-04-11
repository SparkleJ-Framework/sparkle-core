package ru.fokinatorr.sparkle.variable;

import java.util.Collections;
import java.util.Map;

/**
 * Provides an implementation of {@link VariableStorage}.
 * @param <ID> the type of variable ID
 */
public abstract class AbstractVariableStorage<ID> implements VariableStorage<ID> {

    protected final Map<ID, Variable<?>> variables = createVariables();
    protected final Map<ID, Variable<?>> variablesView = Collections.unmodifiableMap(variables);

    /**
     * Constructor for subclasses to call.
     */
    protected AbstractVariableStorage() {
    }

    /**
     * Creates a new {@link Map} to store variables in.
     * @return a new variable map
     */
    protected abstract Map<ID, Variable<?>> createVariables();

    /**
     * {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public Map<ID, Variable<?>> getVariables() {
        return variablesView;
    }

    /**
     * {@inheritDoc}
     * @param id {@inheritDoc}
     * @param variable {@inheritDoc}
     * @throws UnsupportedOperationException if {@code put} operation is not supported by the backing map
     */
    @Override
    public void registerVariable(ID id, Variable<?> variable) {
        variables.put(id, variable);
    }

    /**
     * {@inheritDoc}
     * @param id {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public Variable<?> getVariable(ID id) {
        return variables.get(id);
    }
}
