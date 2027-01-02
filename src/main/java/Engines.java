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
  "Arena Disco 64",        // PlayStation 2 (BIOS do usuário obrigatória)
  "Arena Turbo 16",        // Mega Drive
  "Arena 8-bit Plus",      // Master System
  "Arena Atari Completo",  // Atari (2600/5200/7800/800/Lynx/Jaguar/ST)
  "Arena Neo Geo",         // Neo Geo (MVS/AES/CD)
  "Arena GD-ROM",          // Dreamcast
  "Arena 3D Duplo",        // Nintendo 3DS
  "Arena Dupla Tela",      // Nintendo DS
  "Arena Fliperama",       // Arcade (conjunto atual, salvar/carregar)
  "Arena Portátil Advance",// Game Boy Advance
  "Arena Portátil Clássico",// Game Boy
  "Arena Portátil Cor"};   // Game Boy Color
 static String label(Main m,int i){return Lang.t(names[i]);}
}
