# Componentes de terceiros — MARKYS Arena Android

Os 19 consoles usam motores internos de código aberto. A interface mostra só
nomes de motor da Arena (ver `Engines.java`); este arquivo e
Consoles > Créditos e licenças (`src/main/assets/notices/`) creditam cada
componente de origem. Renomear a tela não muda autoria nem licença.

**Sem código não comercial:** os dois motores de fliperama de licença antiga
não comercial foram removidos em 2027-01-01 por decisão do dan e substituídos
pelo MAME moderno 0.289 (GPL-2.0+), com fonte correspondente exata amarrada
na tabela. Todos os
componentes restantes permitem uso comercial cumpridas as obrigações de cada
licença (fonte correspondente e avisos nas GPL/AGPL; avisos nas BSD/MIT;
atribuição e compartilhamento igual nos dados CC BY-SA). A fonte
correspondente exata de alguns pré-compilados segue pendente na tabela —
obrigação GPL a amarrar antes de distribuição pública, não proibição
comercial.

| Console | Motor na tela | Arquivo no APK / repo | Upstream | Licença | Comercial? | Fonte / pendente |
|---|---|---|---|---|---|---|
| Super Nintendo | Arena Pixel 16 | `libmarkys_sfc.so` | bsnes-mercury (libretro) | GPLv3 | Sim, com fonte GPL | Fonte em `native/cores/bsnes-mercury.zip`; commit registrado no histórico do README |
| NES | Arena Pixel 8 | `libarena_nes.so` | Nestopia (libretro) | GPLv2 | Sim, com fonte GPL | Fonte em `native/nestopia-source.zip`; commit registrado no histórico do README |
| Nintendo 64 | Arena Polígono 64 | `libmarkys_n64.so` | ParaLLEl N64 (libretro) | GPLv2; ParaLLEl-RDP/RSP e libretro-common MIT | Sim, com fonte GPL e avisos MIT | Fonte em `native/cores/parallel-n64.zip`; commit registrado no histórico do README |
| GameCube | Arena Cubo 3D | `libmarkys_dolphin.so` (`native/prebuilt/*.gz`) | Dolphin (libretro) | GPLv2 | Sim, com fonte GPL | **Pendente:** registrar commit/data exatos do binário pré-compilado (buildbot libretro) e guardar a fonte correspondente; dados `dolphin-sys.zip` idem |
| Wii | Arena Branco 3D | `libmarkys_dolphin.so` (mesmo arquivo) | Dolphin (libretro) | GPLv2 | Sim, com fonte GPL | Idem GameCube |
| PlayStation | Arena Disco 32 | `libmarkys_psx.so` | PCSX ReARMed (libretro) | GPLv2 | Sim, com fonte GPL | Fonte em `native/cores/pcsx_rearmed.zip`; commit registrado no histórico do README |
| PSP | Arena Portátil 16∶9 | `libmarkys_psp.so` (`native/prebuilt/*.gz`) | PPSSPP (libretro) | GPLv2; aviso BSD do PSPSDK | Sim, com fonte GPL | Versão registrada no histórico do README; **pendente** confirmar fonte correspondente exata do binário atual |
| PlayStation 2 | Arena Disco HLE | `libmarkys_play.so` | Play! (libretro) | BSD-2-Clause | Sim, com aviso BSD | **Pendente:** registrar commit/fonte exatos do binário embarcado |
| Mega Drive | Arena Turbo 16 | `libmarkys_md.so` | ClownMDEmu (libretro) | AGPLv3 | Sim, com fonte AGPL (inclusive uso em rede) | Fonte em `native/cores/clownmdemu.zip`; commit registrado no histórico do README |
| Master System | Arena 8-bit Plus | `libmarkys_sms.so` | Gearsystem | GPLv3 | Sim, com fonte GPL | Fonte em `native/cores/Gearsystem.zip`; commit registrado no histórico do README |
| Atari 2600 | Arena Cartucho 2600 | `libmarkys_a26.so` | Stella 2014 (libretro) | GPLv2 | Sim, com fonte GPL | Fonte em `native/cores/stella-libretro.zip`; commit registrado no histórico do README |
| Atari 5200 / 800/XL/XE | Arena Super System 5200 / Arena Computador 8-bit | `libmarkys_a800.so` | Atari800 7.3.0 (libretro) | GPL-2.0-or-later | Sim, com fonte GPL | **Fonte exata amarrada:** github.com/libretro/libretro-atari800 commit `976efff` (versão embutida); binário ARM64 do buildbot libretro 2027-01-01, sha256 `146135313fcef5a3152102460fb4a8753d8fa98a71ac6d8300b1326c7e4a6681`; sistema livre AltirraOS/BASIC embutido, BIOS do usuário opcional; licença em `notices/20.txt` |
| Atari 7800 | Arena Pro System 7800 | `libmarkys_a7800.so` | ProSystem 1.3e (libretro) | GPL-2.0-or-later | Sim, com fonte GPL | **Fonte exata amarrada:** github.com/libretro/prosystem-libretro commit `8a88014`; sha256 `87335c02fdfb0c45d2a386b5f8d2ee6c220115f69ba9a0b7a9949aa7fb85bf55`; BIOS opcional; licença em `notices/21.txt` |
| Atari Lynx | Arena Portátil Lynx | `libmarkys_lynx.so` | Handy 0.97 (libretro) | zlib | Sim, com aviso | **Fonte exata amarrada:** github.com/libretro/libretro-handy commit `bc55d46`; sha256 `7b61e69b97499b04f0c8a06dff4352282e2cd2075050897f21044e00ce863af3`; `lynxboot.img` do usuário, fora do repo; licença em `notices/22.txt` |
| Atari Jaguar / Jaguar CD | Arena 64-bit Jaguar | `libmarkys_jaguar.so` (`native/prebuilt/*.gz`) | Virtual Jaguar v3.17.0 (libretro) | GPL-3.0 (código) | Sim, com fonte GPL — **ressalva** | **Fonte exata amarrada:** github.com/libretro/virtualjaguar-libretro commit `96f7edc`; sha256 `87032bdad88d328debb40ffec0aecca59aa0e472486f5d6b1e42fe330ef2d58a`; padrão HLE + boot aberto budboot (MIT), mas o binário traz imagens de boot embutidas cuja procedência não é coberta pela GPL — antes de vender, build próprio sem as imagens ou revisão jurídica; licença em `notices/23.txt` |
| Atari ST/STE/TT/Falcon | Arena Computador ST | `libmarkys_ast.so` (`native/prebuilt/*.gz`) | hatariB (libretro, Hatari 2.6.1 + EmuTOS) | GPL-2.0-or-later | Sim, com fonte GPL | github.com/bbbradsmith/hatariB; binário ARM64 do buildbot libretro 2027-01-01, sha256 `e795e497139a2ad30d75ae17b61dab32a54440b062ce36854dd952ebc5470515`; EmuTOS livre embutido, `tos.img` do usuário opcional; licença em `notices/24.txt` |
| Neo Geo | Arena Neo Geo | `libmarkys_neo.so` | Geolith (libretro) | BSD-3-Clause; partes MIT (Z80, miniz, libretro-common) | Sim, com avisos BSD/MIT | Fonte em `native/cores/geo.zip`; commit registrado no histórico do README |
| Dreamcast | Arena GD-ROM | `libmarkys_flycast.so` (`native/prebuilt/*.gz`) | Flycast (libretro) | GPLv2 | Sim, com fonte GPL | **Pendente:** registrar commit/data exatos do binário pré-compilado e guardar a fonte correspondente |
| Nintendo 3DS | Arena 3D Duplo | `libmarkys_citra.so` (`native/prebuilt/*.gz`) | Citra (libretro) | GPLv2 | Sim, com fonte GPL | **Pendente:** idem Dreamcast |
| Arcade | Arena Fliperama | `libmarkys_arcade.so` (`native/prebuilt/libmarkys_arcade.so.gz.part*`) | MAME 0.289 (libretro) | GPL-2.0+; maioria dos arquivos BSD-3-Clause | Sim, com fonte GPL e avisos | **Fonte exata amarrada:** github.com/libretro/mame commit `cc989eb6a2682f4f49ed968cfe24176714c933bf` (versão embutida no binário: `0.289 (cc989eb6)`); binário ARM64 do buildbot libretro (nightly/android/latest/arm64-v8a/mame_libretro_android.so.zip, 2027-01-01), sha256 do `.so` `0c9b53b622618bf6acb934a62098fe5c8e0bb2e476e179f31ef63a4aced429bc`, registrado em `native/prebuilt/internal.sha256`; licença em `notices/14.txt`. Nome/marca do projeto de origem não são usados na interface (marca registrada do titular) |
| Game Boy Advance / Game Boy / Game Boy Color | Arena Portátil Advance/Clássico/Cor | `libmarkys_gba.so` | mGBA 0.11-199 (libretro) | MPL-2.0 | Sim, com fonte MPL e aviso | **Fonte exata amarrada:** github.com/mgba-emu/mgba commit `0756cfb071bf1031b60777cfa02efa360a015c32` (versão embutida no binário: `0.11-199-0756cfb`); binário ARM64 do buildbot libretro (nightly/android/latest/arm64-v8a/mgba_libretro_android.so.zip, 2027-01-01), sha256 do `.so` `a1ff030b245016dea59a8cb56d56d7810491af07bc11a1b20ac4dce2908194be`, registrado em `native/prebuilt/internal.sha256`; licença em `notices/19.txt` |
| Nintendo DS | Arena Dupla Tela | `libmarkys_melonds.so` (`native/prebuilt/*.gz`) | melonDS (libretro) | GPLv3; partes BSD/MIT | Sim, com fonte GPL e avisos | **Pendente:** idem Dreamcast; conferir titulares BSD/MIT arquivo a arquivo na fonte correspondente |

## Dados, fonte e perfis (sem binário de terceiro)

| Item | Arquivo | Origem | Licença | Comercial? | Pendente |
|---|---|---|---|---|---|
| Índices de identificação e nomes de capas | `assets/box/*.gz`, `assets/identify/*.gz` | libretro-database | CC BY-SA 4.0 | Sim, com atribuição e mesma licença nos derivados | Manter atribuição em `notices/17.txt` |
| Capas buscadas online | cache no aparelho | libretro-thumbnails (Named_Boxarts), GameTDB | Dos respectivos titulares | Não redistribuir como próprias | Nenhuma capa comercial no APK |
| Perfis de compatibilidade GC/Wii | `assets/mmjr.profile`, GameSettings em `dolphin-sys.zip` | Dolphin MMJR2 U24.07.02-2407 (123 ajustes de 101 INI) | GPLv2 (dados) | Sim, com fonte/aviso GPL | Registrar versão exata dos dados |
| Índice de seriais PS2 | `assets/box/serials.gz` | GameIndex do PCSX2 (cópia via NetherSX2 v2.2n-4248; SonyIndex, SerialStation, PSX DataCenter, Redump, equipe PCSX2) | GPLv3 (dados) | Sim, com fonte/aviso GPL | Registrar versão exata dos dados |
| Fonte da interface | `assets/arena.ttf` (Oxanium) | Oxanium | SIL OFL 1.1 | Sim, com a licença | Texto em `assets/Oxanium-OFL.txt` |
| Ponte e interface da Arena | `libarena_multi.so`, código Java/C++ próprio | MARKYS Arena | A definir pelo dan | — | Decisão de licença do código próprio pendente; nada neste arquivo a define |
