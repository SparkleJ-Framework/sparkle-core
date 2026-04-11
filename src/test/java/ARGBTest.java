import lombok.experimental.ExtensionMethod;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import ru.fokinatorr.sparkle.graphics.ARGB;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Slf4j
@ExtensionMethod(ARGB.class)
public class ARGBTest {

    // Ignore the errors; IDEA for some reason can not find the extension methods from ARGB
    // The error calls are actually calls to method in ARGB class with the int value as a parameter; this is done by Lombok
    // Also the calls directly on the int colors just look pretty and OOP-ish, so I made it like that ^u^
    @Test
    void test() {
        int red = ARGB.color((byte) 255, (byte) 255, (byte) 0, (byte) 0);
        int green = ARGB.color((byte) 255, (byte) 0, (byte) 255, (byte) 0);
        int yellow = ARGB.color((byte) 255, (byte) 255, (byte) 255, (byte) 0);
        int black = ARGB.color((byte) 255, (byte) 0, (byte) 0, (byte) 0);
        assertEquals((byte) 255, red.red());
        assertEquals((byte) 255, green.green());
        assertEquals(yellow, red.add(green));
        assertEquals(red, yellow.rgbSubtract(green));
        assertEquals(green, yellow.rgbSubtract(red));
        assertEquals(black, red.rgbSubtract(yellow));
        assertEquals(black, red.rgbMultiply(green));
        assertEquals(green, yellow.rgbMultiply(green));
        assertEquals(red, yellow.rgbMultiply(red));
    }
}
