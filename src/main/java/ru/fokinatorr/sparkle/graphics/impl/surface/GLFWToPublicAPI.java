package ru.fokinatorr.sparkle.graphics.impl.surface;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import lombok.experimental.UtilityClass;
import ru.fokinatorr.sparkle.event.input.Key;
import ru.fokinatorr.sparkle.event.input.MouseButton;

import static org.lwjgl.glfw.GLFW.*;

/**
 * Maps GLFW key & mouse button codes to public API enums.
 *
 * @see Key
 * @see MouseButton
 */
@UtilityClass
public class GLFWToPublicAPI {

    /**
     * GLFW key code -> {@link Key} instance
     */
    public static final Int2ObjectMap<Key> KEYS_MAP;
    /**
     * GLFW mouse button code -> {@link MouseButton} instance
     */
    public static final Int2ObjectMap<MouseButton> MOUSE_BUTTONS_MAP;

    static {
        Int2ObjectMap<Key> k = new Int2ObjectOpenHashMap<>(Key.values().length);
        // Here goes hell. Wish there was a faster way of doing that...
        k.put(GLFW_KEY_SPACE, Key.SPACE);           // %20 in URL
        k.put(GLFW_KEY_APOSTROPHE, Key.APOSTROPHE); // ' (" when shift down)
        k.put(GLFW_KEY_COMMA, Key.COMMA);           // , (< with shift)
        k.put(GLFW_KEY_MINUS, Key.MINUS);           // - (_ with shift)
        k.put(GLFW_KEY_PERIOD, Key.PERIOD);         // . (>)
        k.put(GLFW_KEY_SLASH, Key.SLASH);           // / (?)
        // digits
        k.put(GLFW_KEY_0, Key.KEY_0);               // 0 or )
        k.put(GLFW_KEY_1, Key.KEY_1);               // 1 or !
        k.put(GLFW_KEY_2, Key.KEY_2);               // 2 or @
        k.put(GLFW_KEY_3, Key.KEY_3);               // 3 or #
        k.put(GLFW_KEY_4, Key.KEY_4);               // 4 or $
        k.put(GLFW_KEY_5, Key.KEY_5);               // 5 or %
        k.put(GLFW_KEY_6, Key.KEY_6);               // 6 or ^
        k.put(GLFW_KEY_7, Key.KEY_7);               // 7 or &
        k.put(GLFW_KEY_8, Key.KEY_8);               // 8 or *
        k.put(GLFW_KEY_9, Key.KEY_9);               // 9 or (

        k.put(GLFW_KEY_SEMICOLON, Key.SEMICOLON);   // ; or :
        k.put(GLFW_KEY_EQUAL, Key.EQUALS);          // = or +
        // alphabet lore
        k.put(GLFW_KEY_A, Key.A);
        k.put(GLFW_KEY_B, Key.B);
        k.put(GLFW_KEY_C, Key.C);
        k.put(GLFW_KEY_D, Key.D);
        k.put(GLFW_KEY_F, Key.F); // F, the villain, comes and kidnaps D
        k.put(GLFW_KEY_E, Key.E); // and also F kidnaps E
        k.put(GLFW_KEY_G, Key.G); // G is frustrated! He calls A, B and C to form a CAB and follow F
        k.put(GLFW_KEY_H, Key.H); // F hides behind H, G doesn't notice. F escapes
        k.put(GLFW_KEY_I, Key.I); // F stomps on I and uses it as a gun
        k.put(GLFW_KEY_J, Key.J); // "J" famous last words
        // G is looking for F... hears a sudden blast
        k.put(GLFW_KEY_K, Key.K); // K appears and laughs at J's sudden death. F uses K as wings
        // G arrives with his CAB. F points his gun at them. Who's going to save them?..
        // ...
        k.put(GLFW_KEY_L, Key.L); // L <transforms into a superhero character> He saved G and CAB from getting obliterated by F!
        k.put(GLFW_KEY_M, Key.M); // M also transforms and detaches K from F
        k.put(GLFW_KEY_N, Key.N); // N also transforms, tries to save I from F. F blows onto N's hair and N awkwardly runs away
        k.put(GLFW_KEY_O, Key.O); // Wheel! Oh no wait, it's O. He says "OOOOOOOOOOO" and transforms :P
        // F seems tired from these transformations
        k.put(GLFW_KEY_P, Key.P); // P transforms! L M N O P are all here! but wait F escaped :\
        k.put(GLFW_KEY_Q, Key.Q); // KYOOOOOOOOOOO
        // Hold up! Someone stole N's gem! He transforms back into his normal form. L and O look angrily at him
        // Meanwhile F, in his cave, where D, E, and I are chained to the walls, evilly smiles, looking at N's gem...
        k.put(GLFW_KEY_R, Key.R); // "A-a-ar?!" - says R before immediately getting kidnapped by F
        // L and O kick N because he lost his gem, then fly away. N lies on the ground, depressed. P cheers him up.
        // the CAB deforms back to letters; then M, A and P form a MAP. G takes it and sees F running towards S. They all
        // sit into the CAB and start chasing F. Meanwhile Q, being a slow snail, tries his best to catch-up...
        k.put(GLFW_KEY_S, Key.S); // "Essss-" says S before getting sucked by F like spaghetti ._.
        // L and O approach F faster than others, freeze F into place. But F uses N's gem to neutralize L and O by gluing them together >:)
        // For good measure F also steals L and O's gems...
        k.put(GLFW_KEY_T, Key.T); // <hammer shark noises> T appears and says "Tea!". F smashes T into the ground like a nail
        // G, P, N and M arrive on a CAB. M, A and P create a MAP again. G takes it, sees that F conjoined B and C with O's gem.
        // G was too late to realize F is right in front of him... then F froze G with L's gem...

        // N, scared of F, hides behind G
        // M tried to defeat F using his powers... He transforms, jumps and... gets his gem unfairly stolen! F uses it to conjoin T, M and A.
        // P joins! She transforms and starts quickly knocking F onto the ground! But F uses M's gem to freeze her!
        // F starts looking for N. N is horrified. C notices that, starts crawling towards F. When he finally reaches him, he bites him.
        // F screams in pain, turns around and... literally rips C into pieces with his teeth. Everybody watches that in terror, unable to move,
        // everyone except N... who didn't move just because he was a coward...
        // ...
        // F finally flies away, leaving the letters with pain of C getting brutally murdered... G and N decided to take revenge.
        k.put(GLFW_KEY_U, Key.U); // They started looking for U to form a GUN and hunt F down.
        k.put(GLFW_KEY_V, Key.V); // V-v-v-vee! - says V. Suddenly, F appears; V starts shaking in fear...
        // G with a GUN notices F approaching V. He charges up the GUN and says "GG", then shoots F...
        // G, U and N come closer, then they notice that it wasn't F... it was P, bitten by F so that she looked like F...
        // G screams... "P, P, NO!!! DON'T LEAVE US! F, YOU WILL REGRET THIS!!" while F is watching them from above, evilly smiling,
        // then runs towards his cave...
        k.put(GLFW_KEY_W, Key.W); // N thinks how much of a coward he was... because of him, C and P were murdered by F, and he...
        // he was just hiding behind G the whole time, not even helping... coward... coward...
        // Suddenly, G wakes N up from his thoughts, pointing to F's cave. N decided to take revenge for P and C and drives towards the cave.
        k.put(GLFW_KEY_X, Key.X); // Meanwhile, F, running towards his cave, is stopped by X. X, with his power gem, starts replicating
        // and surrounded F with his clones. F, noticing that, drops all his stolen gems, knowing that X prefers fair fights. X also dropped
        // his gem, and the clones disappeared. X thought they're going to fight fairly, but F cheated... he bit X and stole his gem too...
        k.put(GLFW_KEY_Y, Key.Y); // Y sees X deceased, falls on her knees are screams "WHYYYYYYYYYY!!??"
        // Meanwhile, V, A, G, N, U and M entered F's cave, where his clones were everywhere, waiting for them to enter.
        // While everybody was walking, F's clones absorbed everyone except N. F only needed him now...
        // N noticed F dropped the gems and started picking them up. Then, he notices sawblades running towards him... he picks up
        // P's gem and started running away. Suddenly, the sawblades stopped. N couldn't go back anymore.
        // F used X's gem to point to some place. But N, blinded by a thirst for revenge, didn't understand F's sign... N used
        // all of his gems to create a powerful beam and shoot F with it. F, clearly shocked, was smashed against the wall, and died in agony...
        // N thought the villain is defeated, came to pick up X's gem, but then he noticed... Him, F and all the kidnapped letters formed
        // the word... FRIENDS. Something was clearly off, nobody understood what that meant... until Q finally came into the cave, very slowly.

        // -- FLASHBACK... --
        // n, e, d, i, s, r and f, when they were children, were friends. once upon a time they peacefully played around. then o and l came,
        // clearly wanting to bully them. l used o to shoot into one of the letters... Everyone ran away except f and n, so l shoot o into n...
        // n fell onto the ground, while l and o were laughing. then f came to cheer n up. They used to be best friends...
        // f, wanting to avenge n, took a, r, and t to form a fart and make it look like l is farting. Everyone saw that and started laughing...
        // f and n were lying on the ground and laughing harder than anyone else. l and o became furious, they kicked f so hard he cried...
        // then l pushed f to other letters to form the word "frick"... o came and said "Look everybody, f is slurring!" Everybody's rage
        // turned against f. c bit him; j shot at his teeth and broke them; i, m, x, t, e and d also punched f, then f tripped against n
        // and fell over... n tried to help, but the letters stood behind him. n, seeing this, stood back and hid behind the letters...
        // f, seeing that even his best friend betrayed him, started intensely crying: "I hate every one of you!!!", running towards a cave,
        // planning to live there alone, isolated...
        // g and p weren't there. they never bullied f...
        // That's how F became a villain and L M N O P got superpowers. Villains are not born, they're made by people, by bullies...
        k.put(GLFW_KEY_Z, Key.Z); // And what about Z? Z always was with us. He is the planet. Watching everybody fight, unable to stop them...
        // end of alphabet lore...?
        // credits to Mike Salcedo (https://www.youtube.com/channel/UCZESvFbPmlmF9rnT4Ke1uKQ) for such an amazing and enlightening story.

        k.put(GLFW_KEY_LEFT_BRACKET, Key.LEFT_SQUARE_BRACKET);   // [ ({)
        k.put(GLFW_KEY_BACKSLASH, Key.BACKSLASH);                // \ (|)
        k.put(GLFW_KEY_RIGHT_BRACKET, Key.RIGHT_SQUARE_BRACKET); // ] (})
        k.put(GLFW_KEY_GRAVE_ACCENT, Key.GRAVE_ACCENT);          // ` (~)
        k.put(GLFW_KEY_ESCAPE, Key.ESCAPE);

        // These two keys don't have a US keyboard mapping, and are rarely used
        k.put(GLFW_KEY_WORLD_1, Key.WORLD_1);
        k.put(GLFW_KEY_WORLD_2, Key.WORLD_2);

        // purely functionality keys, no character representation
        k.put(GLFW_KEY_ENTER, Key.ENTER);         // CR+LF on Windows/macOS, LF on Linux, CR on old macOS
        k.put(GLFW_KEY_TAB, Key.TAB);             // exception: often inserts a tabulation character
        k.put(GLFW_KEY_BACKSPACE, Key.BACKSPACE); // erase left
        k.put(GLFW_KEY_INSERT, Key.INSERT);       // switch between insert/overwrite character mode
        k.put(GLFW_KEY_DELETE, Key.DELETE);       // erase right

        // arrow keys
        k.put(GLFW_KEY_RIGHT, Key.RIGHT);
        k.put(GLFW_KEY_LEFT, Key.LEFT);
        k.put(GLFW_KEY_DOWN, Key.DOWN);
        k.put(GLFW_KEY_UP, Key.UP);

        // navigation keys (similar to arrow keys, but go farther)
        k.put(GLFW_KEY_PAGE_UP, Key.PAGE_UP);           // one segment up
        k.put(GLFW_KEY_PAGE_DOWN, Key.PAGE_DOWN);       // one segment down
        k.put(GLFW_KEY_HOME, Key.HOME);                 // all the way left
        k.put(GLFW_KEY_END, Key.END);                   // all the way right

        // lock keys
        k.put(GLFW_KEY_CAPS_LOCK, Key.CAPS_LOCK);       // If enabled, capitalization of letters is reversed
        k.put(GLFW_KEY_SCROLL_LOCK, Key.SCROLL_LOCK);   // Used to make arrow keys scroll the page instead of moving cursor; mostly not used nowadays
        k.put(GLFW_KEY_NUM_LOCK, Key.NUM_LOCK);         // See numpad keys below

        // miscellaneous
        k.put(GLFW_KEY_PRINT_SCREEN, Key.PRINT_SCREEN); // AKA SysRq when you hold Shift
        k.put(GLFW_KEY_PAUSE, Key.PAUSE);               // AKA Break

        // function keys ^u^
        k.put(GLFW_KEY_F1, Key.F1);   // help
        k.put(GLFW_KEY_F2, Key.F2);   // rename file
        k.put(GLFW_KEY_F3, Key.F3);   // Opens up Minecraft cheat menu
        k.put(GLFW_KEY_F4, Key.F4);   // This key is very important because Alt+F4
        k.put(GLFW_KEY_F5, Key.F5);   // reload
        k.put(GLFW_KEY_F6, Key.F6);
        k.put(GLFW_KEY_F7, Key.F7);
        k.put(GLFW_KEY_F8, Key.F8);
        k.put(GLFW_KEY_F9, Key.F9);
        k.put(GLFW_KEY_F10, Key.F10);
        k.put(GLFW_KEY_F11, Key.F11); // fullscreen mode
        k.put(GLFW_KEY_F12, Key.F12); // the last one?...
        k.put(GLFW_KEY_F13, Key.F13); // ABSOLUTELY NOT!
        k.put(GLFW_KEY_F14, Key.F14); // nobody EVER uses this
        k.put(GLFW_KEY_F15, Key.F15); // because these keys
        k.put(GLFW_KEY_F16, Key.F16); // do not exist
        k.put(GLFW_KEY_F17, Key.F17); // on most modern keyboards
        k.put(GLFW_KEY_F18, Key.F18); // But GLFW is kind enough
        k.put(GLFW_KEY_F19, Key.F19); // to provide bindings
        k.put(GLFW_KEY_F20, Key.F20); // for every single
        k.put(GLFW_KEY_F21, Key.F21); // historically existed function key
        k.put(GLFW_KEY_F22, Key.F22);
        k.put(GLFW_KEY_F23, Key.F23);
        k.put(GLFW_KEY_F24, Key.F24);
        k.put(GLFW_KEY_F25, Key.F25); // the ACTUAL last function key

        // Numpad keys! Without Num Lock, they're function keys; with Num Lock, they're printable keys :D
        k.put(GLFW_KEY_KP_0, Key.NUMPAD_0);                   // AKA Insert without Num Lock
        k.put(GLFW_KEY_KP_1, Key.NUMPAD_1);                   // AKA End without Num Lock
        k.put(GLFW_KEY_KP_2, Key.NUMPAD_2);                   // AKA Down arrow without Num Lock
        k.put(GLFW_KEY_KP_3, Key.NUMPAD_3);                   // Page down
        k.put(GLFW_KEY_KP_4, Key.NUMPAD_4);                   // Left arrow
        k.put(GLFW_KEY_KP_5, Key.NUMPAD_5);                   // Doesn't do anything without Num Lock... or, Does It?? <vsauce music starts playing>
        k.put(GLFW_KEY_KP_6, Key.NUMPAD_6);                   // Right Arrow
        k.put(GLFW_KEY_KP_7, Key.NUMPAD_7);                   // Home
        k.put(GLFW_KEY_KP_8, Key.NUMPAD_8);                   // Up Arrow
        k.put(GLFW_KEY_KP_9, Key.NUMPAD_9);                   // Page up
        k.put(GLFW_KEY_KP_DECIMAL, Key.NUMPAD_DECIMAL_POINT); // Delete key

        // these are technically function keys, but they usually insert characters
        k.put(GLFW_KEY_KP_DIVIDE, Key.NUMPAD_DIVIDE);
        k.put(GLFW_KEY_KP_MULTIPLY, Key.NUMPAD_MULTIPLY);
        k.put(GLFW_KEY_KP_SUBTRACT, Key.NUMPAD_SUBTRACT);
        k.put(GLFW_KEY_KP_ADD, Key.NUMPAD_ADD);

        k.put(GLFW_KEY_KP_ENTER, Key.NUMPAD_ENTER);  // the tall guy
        k.put(GLFW_KEY_KP_EQUAL, Key.NUMPAD_EQUALS); // he is tall bc he ate this key
        // Modifier keys. The most controversial keys that have absolutely different meaning on different OSes.
        // the key's meaning becomes more and more blurry as we dive deeper...

        // these guys are normal. they have the same name and overall do more or less the same in all OSes
        k.put(GLFW_KEY_LEFT_SHIFT, Key.LEFT_SHIFT);
        k.put(GLFW_KEY_RIGHT_SHIFT, Key.RIGHT_SHIFT);

        // normal guys again. Apple just decided to stand out and named it "Option"...
        k.put(GLFW_KEY_LEFT_ALT, Key.LEFT_ALT);
        k.put(GLFW_KEY_RIGHT_ALT, Key.RIGHT_ALT);

        // These would be NORMAL until Apple decided to stand out AGAIN and say "We're swapping the meaning of Control and Command" >:(
        k.put(GLFW_KEY_LEFT_CONTROL, Key.LEFT_CONTROL);
        k.put(GLFW_KEY_RIGHT_CONTROL, Key.RIGHT_CONTROL);

        // This key has so many names we could barely decide on which one to use... anyway, we chose "Meta" cos it's the first ever name for this key.
        // Every single OS has its own interpretation of Meta.
        // macOS uses it for shortcuts and calls it "Command"
        // Microsoft was lazy and literally called it "Windows" key; there it's used for OS-level functions
        // Most Linux distros call it "Super"; some call it "Meta"
        // In conclusion... only ever use this key if the current platform is macOS. Otherwise, avoid using it altogether
        k.put(GLFW_KEY_LEFT_SUPER, Key.LEFT_META);
        k.put(GLFW_KEY_RIGHT_SUPER, Key.RIGHT_META);

        // This key doesn't even exist on Macs! It exists only on Windows and Linux. There, it brings up the context menu
        // So it's basically an alternative to the right mouse button
        k.put(GLFW_KEY_MENU, Key.MENU);


        KEYS_MAP = Int2ObjectMaps.unmodifiable(k);


        Int2ObjectMap<MouseButton> mb = new Int2ObjectOpenHashMap<>(MouseButton.values().length);
        // standard buttons
        mb.put(GLFW_MOUSE_BUTTON_LEFT, MouseButton.LEFT);
        mb.put(GLFW_MOUSE_BUTTON_MIDDLE, MouseButton.MIDDLE); // usually the wheel
        mb.put(GLFW_MOUSE_BUTTON_RIGHT, MouseButton.RIGHT);
        // extra buttons; their name and purpose varies, and they don't appear on older mice
        mb.put(GLFW_MOUSE_BUTTON_4, MouseButton.BUTTON_4);
        mb.put(GLFW_MOUSE_BUTTON_5, MouseButton.BUTTON_5);
        mb.put(GLFW_MOUSE_BUTTON_6, MouseButton.BUTTON_6);
        mb.put(GLFW_MOUSE_BUTTON_7, MouseButton.BUTTON_7);
        mb.put(GLFW_MOUSE_BUTTON_8, MouseButton.BUTTON_8);
        MOUSE_BUTTONS_MAP = Int2ObjectMaps.unmodifiable(mb);
    }
}
