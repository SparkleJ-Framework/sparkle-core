package net.fokinatorr.sparkle.event.input;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

/**
 * Represents a key on the keyboard. This enum class should generally not be used to determine
 * the actual typed character.
 * <p>Note that there are different names and/or typical behaviour for several modifier keys and the
 * {@link #MENU Menu} key, as listed below:
 * <table style="width: 100%; table-layout: fixed;">
 *     <caption><b>Modifier Keys' Typical Behaviour and Name on Various Platforms</b></caption>
 *     <tr>
 *         <td style="width: 13%"><b>Key named as it is in this class</b></td>
 *         <td style="width: 20%"><b>Windows</b></td>
 *         <td style="width: 20%"><b>Linux</b></td>
 *         <td style="width: 20%"><b>macOS</b></td>
 *         <td style="width: 27%"><b>Notes</b></td>
 *     </tr>
 *     <tr>
 *         <td>{@link #LEFT_SHIFT Shift}</td>
 *         <td>Shift</td>
 *         <td>Shift</td>
 *         <td>Shift</td>
 *         <td>Same function across all OSes.</td>
 *     </tr>
 *     <tr>
 *         <td>{@link #LEFT_CONTROL Control}</td>
 *         <td>Control</td>
 *         <td>Control</td>
 *         <td>Control</td>
 *         <td>Less common for app shortcuts on macOS.</td>
 *     </tr>
 *     <tr>
 *         <td>{@link #LEFT_ALT Alt}</td>
 *         <td>Alt</td>
 *         <td>Alt</td>
 *         <td>Option</td>
 *         <td>Generally the same function.</td>
 *     </tr>
 *     <tr>
 *         <td>{@link #LEFT_META Meta}</td>
 *         <td>Windows</td>
 *         <td>Super (typically)</td>
 *         <td>Command</td>
 *         <td>Key used for OS-level functions, the main shortcut key on macOS.</td>
 *     </tr>
 *     <tr>
 *         <td>{@link #MENU Menu}</td>
 *         <td>Context menu/Application key</td>
 *         <td>Menu</td>
 *         <td>N/A</td>
 *         <td>This key is typically not present on macOS, where the context menu functionality is accessed differently.
 *         Pressing this key still can be detected on macOS, though.</td>
 *     </tr>
 * </table>
 */
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public enum Key {

    // printable keys

    // spec. symbol keys
    SPACE(' '),
    APOSTROPHE('\''),
    COMMA(','),
    MINUS('-'),
    PERIOD('.'),
    SLASH('/'),
    SEMICOLON(';'),
    EQUALS('='),
    LEFT_SQUARE_BRACKET('['),
    RIGHT_SQUARE_BRACKET(']'),
    BACKSLASH('\\'),
    GRAVE_ACCENT('`'),
    /**
     * This key does not have a US mapping, and has different meanings on different layouts.
     */
    WORLD_1('\0'), // non-US #1
    /**
     * This key does not have a US mapping, and has different meanings on different layouts.
     */
    WORLD_2('\0'), // non-US #2

    // digit keys
    KEY_0('0'),
    KEY_1('1'),
    KEY_2('2'),
    KEY_3('3'),
    KEY_4('4'),
    KEY_5('5'),
    KEY_6('6'),
    KEY_7('7'),
    KEY_8('8'),
    KEY_9('9'),

    // letter keys
    A('A'),
    B('B'),
    C('C'),
    D('D'),
    E('E'),
    F('F'),
    G('G'),
    H('H'),
    I('I'),
    J('J'),
    K('K'),
    L('L'),
    M('M'),
    N('N'),
    O('O'),
    P('P'),
    Q('Q'),
    R('R'),
    S('S'),
    T('T'),
    U('U'),
    V('V'),
    W('W'),
    X('X'),
    Y('Y'),
    Z('Z'),

    // function keys

    ESCAPE,
    ENTER,
    TAB('\t', true),
    BACKSPACE,
    INSERT,
    DELETE,
    // arrow keys
    RIGHT, LEFT, UP, DOWN,
    // navigation keys
    PAGE_UP, PAGE_DOWN, HOME, END,
    // ... Lock keys
    CAPS_LOCK, SCROLL_LOCK, NUM_LOCK,
    PRINT_SCREEN,
    PAUSE,
    // F... keys
    F1, F2, F3, F4, F5, F6, F7, F8, F9, F10, F11, F12, F13, F14, F15, F16, F17, F18, F19, F20, F21, F22, F23, F24, F25,
    // Numpad keys, these are function keys according to GLFW
    NUMPAD_0('0', true),
    NUMPAD_1('1', true),
    NUMPAD_2('2', true),
    NUMPAD_3('3', true),
    NUMPAD_4('4', true),
    NUMPAD_5('5', true),
    NUMPAD_6('6', true),
    NUMPAD_7('7', true),
    NUMPAD_8('8', true),
    NUMPAD_9('9', true),
    NUMPAD_DECIMAL_POINT('.', true),
    NUMPAD_DIVIDE('/', true),
    NUMPAD_MULTIPLY('*', true),
    NUMPAD_SUBTRACT('-', true),
    NUMPAD_ADD('+', true),
    NUMPAD_ENTER,
    NUMPAD_EQUALS('=', true),

    // modifier keys
    LEFT_SHIFT, RIGHT_SHIFT,
    LEFT_CONTROL, RIGHT_CONTROL,
    // AKA Option key on Mac
    LEFT_ALT, RIGHT_ALT,
    // AKA Windows key on Windows, Super key on Linux, Command key on Mac
    LEFT_META, RIGHT_META,

    /**
     * The menu (AKA Context menu or Application (on Windows)) key. Typically not present on Mac.
     */
    MENU;

    /**
     * Constructor for non-function keys with US mapping.
     * @param character the character
     */
    Key(char character) {
        this(character, false);
    }

    /**
     * Constructor for function keys without US mapping.
     */
    Key() {
        this('\0', true);
    }

    /**
     * The character, is equal to {@code 0} if this key does not have a US mapping
     */
    char character;
    /**
     * {@code true} if this key is a function key, {@code false} if this key is a printable key.
     */
    @Getter
    boolean functionKey;

    /**
     * Returns the US mapping for this key, if any, else throws an exception. Most printable keys
     * have a US mapping, but not all of them; most function keys do not have a US mapping, but not all of them.
     * @return the US mapping for this key, if any
     * @throws IllegalStateException if there is no US mapping for the given key
     */
    public char getUSMapping() {
        if (character == 0) {
            throw new IllegalStateException("Key " + name() + " does not have a US mapping.");
        }
        return character;
    }

    /**
     * Returns whether this key has a US mapping character. In other words, {@code true}
     * if {@link #getUSMapping()} would return a value, or {@code false} if it would throw an
     * exception.
     * @return {@code true} if this key has a US mapping, {@code false} otherwise
     */
    public boolean hasUSMapping() {
        return character != 0;
    }
}
