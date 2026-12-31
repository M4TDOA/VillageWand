package villagewand.mc;

import java.util.HashMap;
import java.util.Map;

/** Small drawn icons for the menu, 16 by 16 pixels. Names start with '@' so they never clash with items. */
final class Icons {
    private Icons() {}
    private static final Map<Character, Integer> INK = new HashMap<>();
    private static final Map<String, String[]> ART = new HashMap<>();
    private static void ink(String chars, int... rgb) { for (int i = 0; i < rgb.length; i++) INK.put(chars.charAt(i), 0xFF000000 | rgb[i]); }
    static {
        ink("krRwWsSgGdDbByYoOtTpP", 0x1B1716, 0xC8442E, 0x932C1E, 0xF2EADA, 0xCFC2A8, 0xA9ADB2, 0x777C83, 0x6FBF4B, 0x43832E, 0x8A5A34, 0x5E3B20, 0x4C9BE8, 0x2C6CB8, 0xF6C945, 0xCB952A, 0xF0893A, 0xBE5F1D, 0xB98A5A, 0x8F6639, 0xE88BB8, 0xB95C8B);
        art("@house",
            "................", ".......RR.......", "......RrrR..ss..", ".....RrrrrR.ss..", "....RrrrrrrRss..", "...RrrrrrrrrRs..", "..RrrrrrrrrrrR..", ".RRRRRRRRRRRRRR.",
            "..WwwwwwwwwwwW..", "..WwbbwwddwwwW..", "..WwbbwwdDwwwW..", "..WwwwwwddwwwW..", "..WwwwwwdDwwwW..", "..WwwwwwddwwwW..", ".GgGgGgGttGgGgG.", "................");
        art("@village",
            "................", "...RR...........", "..RrrR....BB....", ".RrrrrR..BbbB...", "RRRRRRRRBbbbbB..", ".wwwwww.BBBBBBB.", ".wbwdww..wwwww..", ".wwwdww..wbwdw..",
            ".wwwRR...wwwdw..", "ggggRrRgggggggg.", "ggGRrrrRggttggGg", "gggRRRRRRgtgggGg", "gGg.wwww.ttggggg", "ggg.wbdw.tgggGgg", "gGgGwwdwgtgGgggg", "................");
        art("@shop",
            "................", ".kkkkkkkkkkkkkk.", ".rrwwrrwwrrwwrr.", ".rrwwrrwwrrwwrr.", ".rrwwrrwwrrwwrr.", ".RRWWRRWWRRWWRR.", "..R..W..R..W..R.", "..tttttttttttt..",
            "..tbbbbbtddddt..", "..tbbbbbtddddt..", "..tbbbbbtddydt..", "..tbbbbbtddddt..", "..tttttttddddt..", "..TTTTTTTddddT..", "..SSSSSSSSSSSS..", "................");
        art("@landmark",
            ".......oo.......", ".......ooo......", ".......k........", "......RRRR......", ".....RrrrrR.....", "....RRRRRRRR....", "....SssssssS....", ".....skkkks.....",
            ".....skyyks.....", ".....ssssss.....", ".....sSssSs.....", ".....ssssss.....", ".....ssddss.....", "....SssddssS....", "...GgGgttGgGg...", "................");
        art("@path",
            "................", ".gggggggggttTgg.", ".gGgggggggTttgg.", ".ggggggggttTggg.", ".gggggGgtttgggg.", ".ggggggttTggGgg.", ".gGgggttTgggggg.", ".gggggtttggggGg.",
            ".ggggggTttgggggg", ".ggGggggttTgggg.", ".gggggggTtttggg.", ".ggggggtttTgGgg.", ".gGggggttTggggg.", ".gggggtttTggggg.", ".ggggtttTggggGg.", "................");
        art("@river",
            "................", ".gggggggggbbBgg.", ".gGgggggbbbbbgg.", ".ggggggbbwwbbgg.", ".ggggGbbbbbbggg.", ".gggggBbbbbgggg.", ".gGggbbwwbbggGg.", ".ggggbbbbbggggg.",
            ".ggggBbbbbbgggg.", ".ggGggbbbwwbggg.", ".gggggBbbbbbbgg.", ".gggggggbbbbbgg.", ".gGgggggbwwbbGg.", ".gggggGbbbbbggg.", ".gggggbbbbbbggg.", "................");
        art("@terrain",
            "................", "................", ".........w......", "........www.....", "....w..wwwsw....", "...www.sswsss...", "...wsswssssSs...", "..sssssSsssSSs..",
            "..ssSsssssSSss..", ".sssSSsssSSssss.", ".ggssSgsssSSsgg.", "gggggggggggggggg", "GgggGggggGggggGg", "dddddddddddddddd", "dDdddDdddddDdddd", "................");
        art("@trees",
            "................", ".....GGG........", "....GgggG.......", "...GgggggG..GG..", "..GggggGggGGggG.", "..GggGggggGgggg.", "..GggggggGgggggG", "...GgggGgGggGggG",
            "....GggGG.GggggG", ".....dd....GGGG.", ".....dD.....dd..", ".....dd.....dD..", "....ddDd....dd..", "..GgGgGgGgGddGg.", ".GgGgGgGgGgGgGg.", "................");
        art("@dice",
            "................", "..WWWWWWWWWWWW..", ".WwwwwwwwwwwwwW.", ".WwkkwwwwwwkkwW.", ".WwkkwwwwwwkkwW.", ".WwwwwwwwwwwwwW.", ".WwwwwwwwwwwwwW.", ".WwwwwwkkwwwwwW.",
            ".WwwwwwkkwwwwwW.", ".WwwwwwwwwwwwwW.", ".WwwwwwwwwwwwwW.", ".WwkkwwwwwwkkwW.", ".WwkkwwwwwwkkwW.", ".WwwwwwwwwwwwwW.", "..WWWWWWWWWWWW..", "................");
        art("@colors",
            "................", "....ttttttt.....", "..tttttttttttt..", ".tttrrtttbbtttt.", ".tttrrtttbbttttt", "tttttttttttttttt", "tyytttttttttggtt", "tyytttttttttggtt",
            "tttttttttttttttt", "tttooottttttttt.", ".ttoootttttttt..", ".tttttttttTtt...", "..ttttppttTt....", "...tttppttt.....", ".....TTTT.......", "................");
        art("@grid",
            "................", ".ssss.ssss.ssss.", ".sSSs.sSSs.sSSs.", ".sSSs.sSSs.sSSs.", ".ssss.ssss.ssss.", "................", ".ssss.oooo.ssss.", ".sSSs.oOOo.sSSs.",
            ".sSSs.oOOo.sSSs.", ".ssss.oooo.ssss.", "................", ".ssss.ssss.ssss.", ".sSSs.sSSs.sSSs.", ".sSSs.sSSs.sSSs.", ".ssss.ssss.ssss.", "................");
    }
    private static void art(String name, String... rows) { ART.put(name, rows); }
    static void draw(Gfx g, String name, int x, int y) {
        if (name.startsWith("@brush")) { brush(g, Integer.parseInt(name.substring(6)), x, y); return; } String[] a = ART.get(name); if (a == null) return;
        for (int j = 0; j < a.length; j++) { String r = a[j]; for (int i = 0; i < r.length(); ) { char c = r.charAt(i); int e = i; while (e < r.length() && r.charAt(e) == c) e++; Integer col = INK.get(c); if (col != null) g.fill(x + i, y + j, x + e, y + j + 1, col); i = e; } }
    }
    /** Height of the land in each of the 14 columns, one row for each terrain brush. */
    private static final int[][] LAND = {
        {4, 4, 4, 5, 6, 7, 8, 8, 7, 6, 5, 4, 4, 4}, {9, 9, 9, 8, 7, 6, 5, 5, 6, 7, 8, 9, 9, 9}, {5, 5, 6, 6, 7, 7, 7, 7, 7, 7, 6, 6, 5, 5}, {7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7},
        {5, 7, 8, 8, 7, 5, 4, 5, 7, 9, 10, 9, 7, 5}, {3, 4, 5, 7, 9, 11, 13, 14, 12, 10, 8, 6, 4, 3}, {3, 3, 3, 3, 6, 6, 6, 9, 9, 9, 12, 12, 12, 12}, {12, 11, 9, 7, 5, 4, 3, 3, 4, 5, 7, 9, 11, 12},
        {9, 9, 8, 6, 4, 3, 3, 3, 3, 4, 6, 8, 9, 9}, {2, 2, 3, 5, 7, 8, 9, 9, 8, 7, 5, 3, 2, 2}, {7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7}, {6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6}};
    private static void brush(Gfx g, int op, int x, int y) {
        if (op < 0 || op >= LAND.length) return; int bottom = y + 15, sea = op == 8 ? 8 : op == 9 ? 5 : 0;
        for (int i = 0; i < 14; i++) {
            int h = LAND[op][i], a = x + 1 + i; if (sea > h) { g.fill(a, bottom - sea, a + 1, bottom - h, INK.get('b')); g.fill(a, bottom - sea, a + 1, bottom - sea + 1, 0xFFA9D2FA); }
            boolean snow = op == 5 && h > 9; int top = op == 10 ? new int[]{INK.get('y'), INK.get('o'), INK.get('p')}[Math.min(2, i / 5)] : snow ? 0xFFF2EADA : INK.get(op == 9 && h < 6 ? 'y' : 'g');
            g.fill(a, bottom - h, a + 1, bottom, INK.get(op == 5 ? 's' : 'd')); g.fill(a, bottom - h, a + 1, bottom - h + (op == 5 && !snow ? 1 : 2), op == 5 && !snow ? INK.get('S') : top);
        }
        if (op == 0 || op == 1) for (int k = 0; k < 3; k++) { int v = op == 0 ? y + k : y + 5 - k; g.fill(x + 7 - k, v, x + 9 + k, v + 1, 0xFFFFFFFF); if (k == 2) g.fill(x + 7, op == 0 ? y + 3 : y, x + 9, op == 0 ? y + 5 : y + 3, 0xFFFFFFFF); } // arrow
        if (op == 11) for (int k = 0; k < 6; k++) { g.fill(x + 5 + k, y + 1 + k, x + 6 + k, y + 2 + k, 0xFFE04040); g.fill(x + 10 - k, y + 1 + k, x + 11 - k, y + 2 + k, 0xFFE04040); } // cross
    }
}
