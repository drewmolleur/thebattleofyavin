package View;

import java.awt.Font;
import java.io.File;

/**
 * Loads the game's fonts straight from macOS font files.
 *
 * Asking Java for a font by name, or drawing any text in the default font,
 * makes it load every font installed on the Mac first. With thousands of
 * fonts that takes 5 to 9 seconds, during which the window is frozen and
 * black. A font opened from its file skips that.
 */
public final class GameFonts {

    private static final String DIRECTORY = "/System/Library/Fonts/";

    private GameFonts() {
    }

    /** The typewriter font on the title screen. */
    public static Font title(float size) {
        return load("Supplemental/Courier New.ttf", "Courier New", size);
    }

    /** The font on the buttons. */
    public static Font button(float size) {
        return load("SFNS.ttf", Font.SANS_SERIF, size);
    }

    private static Font load(String file, String fallbackName, float size) {
        File path = new File(DIRECTORY + file);
        if (path.exists()) {
            try {
                return Font.createFont(Font.TRUETYPE_FONT, path).deriveFont(size);
            } catch (Exception e) {
                System.err.println("GameFonts: cannot load " + path + ": " + e.getMessage());
            }
        }
        return new Font(fallbackName, Font.PLAIN, Math.round(size));
    }
}
