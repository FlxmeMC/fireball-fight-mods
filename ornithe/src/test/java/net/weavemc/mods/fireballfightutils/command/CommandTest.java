package net.weavemc.mods.fireballfightutils.command;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class CommandTest {
    @Test
    public void splitsCommandsAndIgnoresChat() {
        assertArrayEquals(new String[]{"fbf", "sound", "off"}, ClientCommands.parse("  /fbf  sound off "));
        assertArrayEquals(new String[]{"sound", "off"}, ClientCommands.tail(new String[]{"fbf", "sound", "off"}));
        assertNull(ClientCommands.parse("hello /fbf"));
        assertNull(ClientCommands.parse("/"));
        assertNull(ClientCommands.parse("/ fbf"));
        assertNull(ClientCommands.parse(null));
    }

    @Test
    public void rejectsNumbersOutsideTheRange() {
        assertEquals(Float.valueOf(0.5F), FbfCommand.parseNumber("0.5", 0.0F, 1.0F));
        assertNull(FbfCommand.parseNumber("1.5", 0.0F, 1.0F));
        assertNull(FbfCommand.parseNumber("NaN", 0.0F, 1.0F));
        assertNull(FbfCommand.parseNumber("loud", 0.0F, 1.0F));
    }

    @Test
    public void parsesSwitches() {
        assertEquals(Boolean.TRUE, FbfCommand.parseSwitch("ON"));
        assertEquals(Boolean.FALSE, FbfCommand.parseSwitch("disable"));
        assertNull(FbfCommand.parseSwitch("maybe"));
    }
}
