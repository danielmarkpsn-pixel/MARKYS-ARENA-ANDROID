package com.markys.arena;
// Identidade MARKYS Arena na interface: cada console mostra o nome do motor
// da Arena, nunca o nome do projeto de origem. O crédito ao componente de
// código aberto correspondente fica em Consoles > Créditos e licenças
// (notices/) e em THIRD-PARTY.md — renomear a tela não apaga a autoria.
final class Engines {
 // Um nome nosso por console (mesma ordem de Identity.title). GameCube e Wii
 // dividem o mesmo motor interno, com nome próprio em cada tela.
 static final String[] names={
  "Arena Pixel 16",        // Super Nintendo
  "Arena Pixel 8",         // NES
  "Arena Polígono 64",     // Nintendo 64
  "Arena Cubo 3D",         // GameCube
  "Arena Branco 3D",       // Wii
  "Arena Disco 32",        // PlayStation
  "Arena Portátil 16∶9",   // PSP
  "Arena Disco HLE",       // PlayStation 2 (HLE, sem BIOS)
  "Arena Turbo 16",        // Mega Drive
  "Arena 8-bit Plus",      // Master System
  "Arena Cartucho 2600",   // Atari 2600
  "Arena Neo Geo",         // Neo Geo (MVS/AES/CD)
  "Arena GD-ROM",          // Dreamcast
  "Arena 3D Duplo",        // Nintendo 3DS
  "Arena Dupla Tela",      // Nintendo DS
  "Arena Arcade"};         // Arcade MAME (duas opções abaixo)
 // Arcade tem dois motores internos para o mesmo conjunto 0.139: o direto
 // (padrão, sem salvar/carregar estado) e o com salvar/carregar.
 static final String ARCADE_DIRECT="Arena Arcade direto";
 static final String ARCADE_SAVE="Arena Arcade com salvar e carregar";
 static boolean direct(Main m,int i){return i==15&&m.prefs.getBoolean("mame.direct",true);}
 static String label(Main m,int i){
  if(i==15)return Lang.t(direct(m,i)?ARCADE_DIRECT:ARCADE_SAVE);
  return Lang.t(names[i]);
 }
}
