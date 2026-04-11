package ru.fokinatorr.sparkle.event.input;

import lombok.NonNull;
import lombok.experimental.NonFinal;
import ru.fokinatorr.sparkle.stage.Stage;

import java.util.Locale;
import java.util.Objects;

/**
 * Base interface for events representing a keyboard event.
 * <p><i>Note for Scratchers: This event is similar to the "when [ v] key pressed" in Scratch. Unfortunately,
 * there is no universal event type for every single key. See the JavaDoc of the subinterfaces & implementations
 * to see which event type you need.</i>
 */
public sealed interface KeyboardEvent extends InputEvent
        permits KeyboardEvent.KeyEvent,
        KeyboardEvent.CharInputEvent {

    /**
     * Returns the stage on which the event was done.
     * @return {@inheritDoc}
     */
    @Override
    Stage stage();

    /**
     * Base interface for events representing a physical key input. This event can be used
     * to detect function keys.
     * <p><i>Important note: This interface should NOT be used to input a character since physical
     * keys can not be mapped 1:1 to characters. The character value depends on the keyboard layout,
     * modifier keys held, etc. Most function keys do not even have a character representation. Use
     * {@link KeyboardEvent.CharInputEvent CharInputEvent} for that purpose.</i>
     */
    non-sealed interface KeyEvent extends KeyboardEvent {
        // Modifier bits
        /**
         * If this bit is set in modifiers, one or more Shift keys were held down.
         */
        int MOD_SHIFT = 0x1;
        /**
         * If this bit is set in modifiers, one or more Control keys were held down.
         */
        int MOD_CONTROL = 0x2;
        /**
         * If this bit is set in modifiers, one or more Alt (AKA Option on Mac) keys were held down.
         */
        int MOD_ALT = 0x4;
        /**
         * If this bit is set in modifiers, one or more Meta (AKA Windows on Windows, Super on Linux, Command on Mac)
         * keys were held down.
         */
        int MOD_META = 0x8;
        /**
         * If this bit is set in modifiers, the Caps Lock key is enabled.
         */
        int MOD_CAPS_LOCK = 0x10;
        /**
         * If this bit is set in modifiers, the Num Lock key is enabled.
         */
        int MOD_NUM_LOCK = 0x20;

        /**
         * Returns the physical key this event is associated with.
         * @return the key
         */
        Key key();

        /**
         * Returns the bitfield describing which modifier keys were held down.
         * <p>Example of checking if a modifier was present:
         * <blockquote><pre>
         *     // ...
         *     int mod = event.modifiers();
         *     if ((mod & KeyEvent.MOD_SHIFT) != 0) {
         *         // do something if the Shift key was down
         *     }
         *     if ((mod & KeyEvent.MOD_NUM_LOCK) != 0) {
         *         // do something if Num Lock was enabled
         *     }
         *     if ((mod & KeyEvent.MOD_ALT) == KeyEvent.MOD_ALT) {
         *         // do something if ONLY the Alt/Option key was down
         *     }
         *     // ...
         * </pre></blockquote>
         * @return the modifier keys that were held/enabled
         * @see #MOD_SHIFT
         * @see #MOD_CONTROL
         * @see #MOD_ALT
         * @see #MOD_META
         * @see #MOD_CAPS_LOCK
         * @see #MOD_NUM_LOCK
         */
        int modifiers();

        /**
         * Returns whether one of the Shift keys was held down.
         * @return whether Shift was held down
         * @see Key
         * @see Key#LEFT_SHIFT
         * @see Key#RIGHT_SHIFT
         */
        default boolean isShiftDown() {
            return (modifiers() & MOD_SHIFT) != 0;
        }

        /**
         * Returns whether one of the Control keys was held down.
         * @return whether Control was held down
         * @see Key
         * @see Key#LEFT_CONTROL
         * @see Key#RIGHT_CONTROL
         */
        default boolean isControlDown() {
            return (modifiers() & MOD_CONTROL) != 0;
        }

        /**
         * Returns whether one of the Alt keys was held down.
         * @return whether Alt was held down
         * @see Key
         * @see Key#LEFT_ALT
         * @see Key#RIGHT_ALT
         */
        default boolean isAltDown() {
            return (modifiers() & MOD_ALT) != 0;
        }

        /**
         * Returns whether one of the Meta keys was held down.
         * @return whether Meta was held down
         * @see Key
         * @see Key#LEFT_META
         * @see Key#RIGHT_META
         */
        default boolean isMetaDown() {
            return (modifiers() & MOD_META) != 0;
        }

        /**
         * {@return whether Caps Lock was enabled}
         * @see Key#CAPS_LOCK
         */
        default boolean isCapsLockOn() {
            return (modifiers() & MOD_CAPS_LOCK) != 0;
        }

        /**
         * {@return whether Num Lock was enabled}
         * @see Key#NUM_LOCK
         */
        default boolean isNumLockOn() {
            return (modifiers() & MOD_NUM_LOCK) != 0;
        }
    }

    /**
     * This event is fired when a key is pressed.
     * @param stage the stage on which the key was pressed
     * @param key the physical key that was pressed
     * @param modifiers the modifier key bitfield
     */
    record KeyPressedEvent(@NonNull Stage stage, @NonNull Key key, int modifiers) implements KeyEvent {
    }

    /**
     * This event is fired when a key is released.
     * @param stage the stage on which the key was released
     * @param key the physical key that was released
     * @param modifiers the modifier key bitfield
     */
    record KeyReleasedEvent(@NonNull Stage stage, @NonNull Key key, int modifiers) implements KeyEvent {
    }

    /**
     * This event is fired when a key was held long enough to be repeated. This event indicates that the
     * key is still held down.
     * @param stage the stage on which the key was repeated
     * @param key the physical key that was repeated
     * @param modifiers the modifier key bitfield
     */
    record KeyRepeatedEvent(@NonNull Stage stage, @NonNull Key key, int modifiers) implements KeyEvent {
    }

    /**
     * This event is fired when a character is emitted because a key was pressed or some key combination was used.
     * @param stage the stage on which the character was emitted
     * @param codePoint the character Unicode code point, always in range between {@link Character#MIN_CODE_POINT}
     *                  and {@link Character#MAX_CODE_POINT} (both inclusive)
     */
    record CharInputEvent(@NonNull Stage stage, int codePoint) implements KeyboardEvent {

        /**
         * Constructs a new {@code CharInputEvent}.
         * @throws NullPointerException if the target stage is {@code null}
         * @param codePoint the character Unicode code point; must be between {@link Character#MIN_CODE_POINT}
         *                  and {@link Character#MAX_CODE_POINT} (both inclusive)
         * @throws IllegalArgumentException if the provided code point is not in the valid range
         */
        public CharInputEvent {
            Objects.requireNonNull(stage, "target stage");
            // Character.isValidCodePoint(int) is an optimized version of:
            //      codePoint >= MIN_CODE_POINT && codePoint <= MAX_CODE_POINT
            if (!Character.isValidCodePoint(codePoint)) {
                throw new IllegalArgumentException(
                        "Invalid Unicode code point: U+" + Integer.toHexString(codePoint).toUpperCase(Locale.ENGLISH)
                );
            }
        }

        /**
         * Returns the character representation of the stored {@link #codePoint() Unicode code point}.
         * For code points within the Basic Multilingual Plane (BMP), i.e. characters within the range
         * {@code [U+0000; U+FFFF]}, there will be a single character in the returned string's char array.
         * For code points outside the BMP, there will be a surrogate character pair in the returned string's char array.
         * @return the {@link String} representation of the stored code point
         */
        @SuppressWarnings("SpellCheckingInspection")
        public String character() {
            return Character.toString(codePoint);
        }
    }
}
