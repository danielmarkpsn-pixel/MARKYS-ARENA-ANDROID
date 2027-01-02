# Componentes de terceiros — MARKYS Arena Android

Os 16 consoles usam motores internos de código aberto. A interface mostra só
nomes de motor da Arena (ver `Engines.java`); este arquivo e
Consoles > Créditos e licenças (`src/main/assets/notices/`) creditam cada
componente de origem. Renomear a tela não muda autoria nem licença.

**Não comercial enquanto houver MAME antigo:** os dois motores de arcade usam
código MAME do conjunto 0.139, cuja licença (anterior a 2016) proíbe vender
redistribuições e usar o código em produto ou atividade comercial. Com
qualquer um deles no APK, a distribuição é gratuita e não comercial. Os
demais componentes permitiriam uso comercial cumpridas as obrigações de cada
licença (fonte correspondente e avisos nas GPL/AGPL; avisos nas BSD/MIT;
atribuição e compartilhamento igual nos dados CC BY-SA).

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
| Neo Geo | Arena Neo Geo | `libmarkys_neo.so` | Geolith (libretro) | BSD-3-Clause; partes MIT (Z80, miniz, libretro-common) | Sim, com avisos BSD/MIT | Fonte em `native/cores/geo.zip`; commit registrado no histórico do README |
| Dreamcast | Arena GD-ROM | `libmarkys_flycast.so` (`native/prebuilt/*.gz`) | Flycast (libretro) | GPLv2 | Sim, com fonte GPL | **Pendente:** registrar commit/data exatos do binário pré-compilado e guardar a fonte correspondente |
| Nintendo 3DS | Arena 3D Duplo | `libmarkys_citra.so` (`native/prebuilt/*.gz`) | Citra (libretro) | GPLv2 | Sim, com fonte GPL | **Pendente:** idem Dreamcast |
| Nintendo DS | Arena Dupla Tela | `libmarkys_melonds.so` (`native/prebuilt/*.gz`) | melonDS (libretro) | GPLv3; partes BSD/MIT | Sim, com fonte GPL e avisos | **Pendente:** idem Dreamcast; conferir titulares BSD/MIT arquivo a arquivo na fonte correspondente |
| Arcade MAME (salvar/carregar) | Arena Arcade com salvar e carregar | `libmarkys_mame2010.so` (`native/prebuilt/*.gz.part*`) | MAME 2010 (libretro), conjunto 0.139 | Licença MAME antiga | **Não** — proibido vender/uso comercial | **Pendente:** registrar fonte correspondente exata; redistribuição modificada exige fonte completa pela própria licença |
| Arcade MAME (direto) | Arena Arcade direto | `libMAME4droid.so` (`native/prebuilt/*.gz.part*`) + `libmame4droid-jni.so` | MAME4droid — David Valdeita (Seleuco), equipe MAME, 0.139u1 | Dupla GPL / licença MAME antiga | **Não** na parte MAME — proibido vender/uso comercial | **Pendente:** fonte correspondente exata do binário; ver nota JNI abaixo |

## Dados, fonte e perfis (sem binário de terceiro)

| Item | Arquivo | Origem | Licença | Comercial? | Pendente |
|---|---|---|---|---|---|
| Índices de identificação e nomes de capas | `assets/box/*.gz`, `assets/identify/*.gz` | libretro-database | CC BY-SA 4.0 | Sim, com atribuição e mesma licença nos derivados | Manter atribuição em `notices/17.txt` |
| Capas buscadas online | cache no aparelho | libretro-thumbnails (Named_Boxarts), GameTDB | Dos respectivos titulares | Não redistribuir como próprias | Nenhuma capa comercial no APK |
| Perfis de compatibilidade GC/Wii | `assets/mmjr.profile`, GameSettings em `dolphin-sys.zip` | Dolphin MMJR2 U24.07.02-2407 (123 ajustes de 101 INI) | GPLv2 (dados) | Sim, com fonte/aviso GPL | Registrar versão exata dos dados |
| Índice de seriais PS2 | `assets/box/serials.gz` | GameIndex do PCSX2 (cópia via NetherSX2 v2.2n-4248; SonyIndex, SerialStation, PSX DataCenter, Redump, equipe PCSX2) | GPLv3 (dados) | Sim, com fonte/aviso GPL | Registrar versão exata dos dados |
| Fonte da interface | `assets/arena.ttf` (Oxanium) | Oxanium | SIL OFL 1.1 | Sim, com a licença | Texto em `assets/Oxanium-OFL.txt` |
| Ponte e interface da Arena | `libarena_multi.so`, código Java/C++ próprio | MARKYS Arena | A definir pelo dan | — | Decisão de licença do código próprio pendente; nada neste arquivo a define |

## Nota JNI — pacote `com.seleuco.mame4droid`

O motor arcade direto é uma biblioteca nativa pré-compilada cujos símbolos
JNI foram compilados para o pacote Java `com.seleuco.mame4droid` e para os
nomes `libMAME4droid.so`/`libmame4droid-jni.so`. Renomear pacote ou
biblioteca sem recompilar o motor quebra a ligação JNI; por isso esses nomes
internos de código permanecem, documentados aqui e em `ArenaMame.java`, e
nunca aparecem na interface. O crédito visível ao usuário fica em
Consoles > Créditos e licenças > MAME4droid.

## Oferta de fonte

Quem receber o APK pode pedir o código-fonte correspondente dos componentes
GPL/AGPL e das adaptações da Arena ligadas a eles, sem custo além do meio de
envio, pelo canal de distribuição da edição. Antes de qualquer distribuição
pública, fechar os itens "Pendente" da tabela (fonte correspondente exata de
cada binário pré-compilado) — sem inventar commit ou procedência.
