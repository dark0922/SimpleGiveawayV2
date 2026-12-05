/*
 * Simple Giveaway V2
 * Author: dark0922
 * https://github.com/dark0922/SimpleGiveawayV2
 * Copyright (c) 2026 dark0922. All rights reserved.
 */
package dev.simplegiveaway.display;

/** Turns "Steve" into "ꜱᴛᴇᴠᴇ" for the small-caps announcement style. Digits and symbols stay as they are. */
public final class SmallCaps {
    private static final String FROM = "abcdefghijklmnopqrstuvwxyz";
    private static final String TO = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private SmallCaps() {
    }

    public static String of(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toLowerCase().toCharArray()) {
            int i = FROM.indexOf(c);
            out.append(i >= 0 ? TO.charAt(i) : c);
        }
        return out.toString();
    }
}
