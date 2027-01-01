package com.markys.arena;
final class Engines {
 static final String[] cores={"bsnes-mercury","Nestopia","ParaLLEl N64","Dolphin","Dolphin","PCSX ReARMed","PPSSPP","Play! · HLE","ClownMDEmu","Gearsystem","Stella 2014","Geolith","Flycast","Citra","melonDS","MAME 2010"};
 static boolean direct(Main m,int i){return i==15&&m.prefs.getBoolean("mame.direct",true);}
 static String label(Main m,int i){return direct(m,i)?"MAME4droid · 0.139u1":cores[i];}
}
