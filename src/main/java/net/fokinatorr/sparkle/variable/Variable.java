package net.fokinatorr.sparkle.variable;

/**
 * Base interface for all variables stored within a sprite or a stage.
 * <p><i>Note for Scratchers: This interface and its implementations match the functionality of the "Variables"
 * block section in Scratch.</i>
 * @param <T> the type of the variable
 */
@SuppressWarnings("UnnecessaryUnboxing")
public interface Variable<T> {

    /**
     * Returns the current value of this variable.
     * @return the value
     */
    T getValue();

    /**
     * Sets the value of this variable to the given one.
     * @param newValue the new value
     */
    void setValue(T newValue);

    /**
     * Returns whether the current value of this variable can be <i>exactly</i> represented
     * as the class represented by the given {@link Class} object. Primitive classes should also be accepted.
     * @param cls the class
     * @return {@code true} if the current value is an instance of the given class, {@code false} otherwise
     * @throws NullPointerException if the given class object is {@code null} (optional)
     */
    boolean is(Class<?> cls);

    /**
     * Creates and returns a shallow copy of this variable. The copy should not reflect changes to
     * the source {@code Variable}, however, the value's state may be shared.
     * @return a copy of this variable
     */
    Variable<T> copy();

    /**
     * Returns the current value as {@code boolean}, if possible, else
     * throws an exception.
     * @return the current value as {@code boolean} if applicable
     * @throws ClassCastException if current value can not be represented as {@code boolean}
     */
    default boolean getValueAsBoolean() {
        T value = getValue();
        if (value instanceof Boolean b) {
            return b.booleanValue();
        } else if (value instanceof String s) {
            if ("true".equalsIgnoreCase(s)) {
                return true;
            } else if ("false".equalsIgnoreCase(s)) {
                return false;
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to boolean");
    }

    /**
     * Returns the current value as {@code byte}, if possible, else
     * throws an exception.
     * @return the current value as {@code byte} if applicable
     * @throws ClassCastException if current value can not be represented as {@code byte}
     */
    default byte getValueAsByte() {
        T value = getValue();
        if (value instanceof Number n) {
            return n.byteValue();
        } else if (value instanceof String s) {
            try {
                return Byte.parseByte(s);
            } catch (NumberFormatException _) {
                // pass through
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to byte");
    }

    /**
     * Returns the current value as {@code short}, if possible, else
     * throws an exception.
     * @return the current value as {@code short} if applicable
     * @throws ClassCastException if current value can not be represented as {@code short}
     */
    default short getValueAsShort() {
        T value = getValue();
        if (value instanceof Number n) {
            return n.shortValue();
        } else if (value instanceof String s) {
            try {
                return Short.parseShort(s);
            } catch (NumberFormatException _) {
                // pass through
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to short");
    }

    /**
     * Returns the current value as {@code int}, if possible, else
     * throws an exception.
     * @return the current value as {@code int} if applicable
     * @throws ClassCastException if current value can not be represented as {@code int}
     */
    default int getValueAsInt() {
        T value = getValue();
        if (value instanceof Number n) {
            return n.intValue();
        } else if (value instanceof String s) {
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException _) {
                // pass through
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to int");
    }

    /**
     * Returns the current value as {@code long}, if possible, else
     * throws an exception.
     * @return the current value as {@code long} if applicable
     * @throws ClassCastException if current value can not be represented as {@code long}
     */
    default long getValueAsLong() {
        T value = getValue();
        if (value instanceof Number n) {
            return n.longValue();
        } else if (value instanceof String s) {
            try {
                return Long.parseLong(s);
            } catch (NumberFormatException _) {
                // pass through
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to long");
    }

    /**
     * Returns the current value as {@code float}, if possible, else
     * throws an exception.
     * @return the current value as {@code float} if applicable
     * @throws ClassCastException if current value can not be represented as {@code float}
     */
    default float getValueAsFloat() {
        T value = getValue();
        if (value instanceof Number n) {
            return n.floatValue();
        } else if (value instanceof String s) {
            try {
                return Float.parseFloat(s);
            } catch (NumberFormatException _) {
                // pass through
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to float");
    }

    /**
     * Returns the current value as {@code double}, if possible, else
     * throws an exception.
     * @return the current value as {@code double} if applicable
     * @throws ClassCastException if current value can not be represented as {@code double}
     */
    default double getValueAsDouble() {
        T value = getValue();
        if (value instanceof Number n) {
            return n.doubleValue();
        } else if (value instanceof String s) {
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException _) {
                // pass through
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to double");
    }

    /**
     * Returns the current value as {@code char}, if possible, else
     * throws an exception.
     * @return the current value as {@code char} if applicable
     * @throws ClassCastException if current value can not be represented as {@code char}
     */
    default char getValueAsChar() {
        T value = getValue();
        if (value instanceof Character c) {
            return c.charValue();
        } else if (value instanceof String s) {
            if (s.length() == 1) {
                return s.charAt(0);
            }
        }
        throw new ClassCastException("Cannot convert " + getClassNameOrNull(value) + " to char");
    }

    /**
     * Sets the current value as {@code boolean} (optional operation).
     * @param newValue the new {@code boolean} value
     * @throws UnsupportedOperationException if setting the value as {@code boolean} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setBooleanValue(boolean newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code byte} (optional operation).
     * @param newValue the new {@code byte} value
     * @throws UnsupportedOperationException if setting the value as {@code byte} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setByteValue(byte newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code short} (optional operation).
     * @param newValue the new {@code short} value
     * @throws UnsupportedOperationException if setting the value as {@code short} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setShortValue(short newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code int} (optional operation).
     * @param newValue the new {@code int} value
     * @throws UnsupportedOperationException if setting the value as {@code int} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setIntValue(int newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code long} (optional operation).
     * @param newValue the new {@code long} value
     * @throws UnsupportedOperationException if setting the value as {@code long} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setLongValue(long newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code float} (optional operation).
     * @param newValue the new {@code float} value
     * @throws UnsupportedOperationException if setting the value as {@code float} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setFloatValue(float newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code double} (optional operation).
     * @param newValue the new {@code double} value
     * @throws UnsupportedOperationException if setting the value as {@code double} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setDoubleValue(double newValue) {
        throw new UnsupportedOperationException();
    }

    /**
     * Sets the current value as {@code char} (optional operation).
     * @param newValue the new {@code char} value
     * @throws UnsupportedOperationException if setting the value as {@code char} is not supported
     * @implNote The default implementation just throws an {@link UnsupportedOperationException}.
     */
    default void setCharValue(char newValue) {
        throw new UnsupportedOperationException();
    }

    private static String getClassNameOrNull(Object value) {
        return value == null ? "null" : value.getClass().getName();
    }
}
