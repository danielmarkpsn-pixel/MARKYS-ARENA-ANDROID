# MARKYS Arena Lab 1.0.9

Aplicativo Android ARM64 da MARKYS Arena: 8 clássicos próprios e 19 consoles
com motores **internos** — nenhum emulador externo é aberto ou exigido.
Build experimental labci109, instalação separada. Não há migração automática
de pastas, partidas ou configurações de outra instalação; mantenha a versão
anterior durante os testes. Sem jogos comerciais ou BIOS no pacote: os
arquivos de jogo são sempre do próprio usuário.

## Identidade na tela, crédito na origem

A interface é 100% MARKYS Arena (Electric Blue, fonte Oxanium, fundo escuro)
e cada console mostra um nome de motor da Arena — Arena Pixel 16, Arena
Polígono 64, Arena Cubo 3D, Arena Disco 64, Arena Neo Geo etc.
(`Engines.java`). Os motores são componentes de código aberto de terceiros;
renomear a tela não muda a autoria. O crédito completo, trilíngue, fica em
Consoles > Créditos e licenças e em `src/main/assets/notices/creditos.txt`,
com a licença de cada um dos motores, das dependências MIT/BSD, dos dados
de capas/identificação (CC BY-SA 4.0) e dos perfis/índices. A tabela
motor → arquivo → upstream → licença → fonte/pendente está em
`THIRD-PARTY.md`.

## Neo Geo: Geolith (comercial permitido)

O motor do Neo Geo é o **Geolith** 0.5.1 (libretro), licença BSD-3-Clause
(partes MIT) — uso comercial permitido com os avisos, que estão em
Consoles > Créditos e licenças. Não há FinalBurn Neo nem outro motor
não-comercial no Neo Geo. Modos: cartucho `.neo` em MVS (`neogeo.zip`) ou
AES (`aes.zip` — vale quando só ele está vinculado; com os dois, MVS manda)
e Neo Geo CD em `.cue` (com as trilhas na pasta do jogo) ou `.chd`
(`neocdz.zip`, ou `neocd.zip`). BIOS é sempre do usuário, vinculada em
Consoles > Neo Geo > Selecionar BIOS; nenhuma BIOS ou jogo acompanha o
pacote. ZIP de jogo em conjunto de fliperama atual abre no console Arcade
(Arena Fliperama); no Geolith, converta pra `.neo`. Estados salvos são separados por modo
(MVS/AES/CD) e os estados MVS antigos continuam abrindo.

## Arcade: motor moderno interno (comercial permitido)

Os dois motores de fliperama antigos (licença não comercial) foram removidos
por decisão do dan em 2027-01-01 e substituídos pelo **MAME moderno 0.289**
(libretro, GPL-2.0+, maioria BSD-3-Clause) rodando interno como
**Arena Fliperama** — nenhum código não comercial acompanha o aplicativo.
Fonte correspondente exata: github.com/libretro/mame, commit
`cc989eb6a2682f4f49ed968cfe24176714c933bf` (versão embutida no binário);
binário ARM64 do buildbot libretro de 2027-01-01, sha256 em
`native/prebuilt/internal.sha256`, licença em Consoles > Créditos e licenças.
Conjuntos: ZIP/7Z **atual (0.289)** com o nome curto original; pai/clone,
BIOS de sistema, samples e CHD na mesma pasta do jogo entram juntos no
staging. Conjunto antigo (0.139) não abre — a tela avisa, sem apagar nada.
Salvar/carregar estado, pausa, 6 botões + ficha/start e analógico pelos
controles da Arena. ZIP de Neo Geo em conjunto atual abre aqui pelo Arcade;
no console Neo Geo segue o Geolith com cartucho `.neo`/CD.
Quem receber o APK pode pedir o código-fonte correspondente dos componentes
GPL/AGPL e das adaptações da Arena ligadas a eles, sem custo além do meio de
envio, pelo canal de distribuição da edição.

## Game Boy: família completa interna (comercial permitido)

Game Boy Advance, Game Boy e Game Boy Color entram na prateleira com um
motor só, o **mGBA** 0.11-199 (libretro, MPL-2.0) rodando interno como
**Arena Portátil Advance/Clássico/Cor** — coleção, capas e save separados
por plataforma, save do jogo e relógio (RTC) persistentes no aparelho,
controles da Arena com L/R no Advance. Fonte correspondente exata:
github.com/mgba-emu/mgba, commit `0756cfb071bf1031b60777cfa02efa360a015c32`
(versão embutida no binário); binário ARM64 do buildbot libretro de
2027-01-01, sha256 em `native/prebuilt/internal.sha256`, licença em
Consoles > Créditos e licenças. Cartuchos: `.gba`, `.gb` e `.gbc` do
próprio usuário; nenhuma BIOS é exigida nem acompanha o pacote.

## PlayStation 2: motor aberto completo, BIOS obrigatória

O motor HLE anterior foi removido por decisão do dan (2027-01-01): travava e
não rodava como o padrão que ele enviou. No lugar entra o **ARMSX2**
(libretro, GPL-3.0, fork do PCSX2 com JIT ARM64 nativo) rodando interno como
**Arena Disco 64** — motor completo, sem enxugar por tamanho: a visão é
desempenho e compatibilidade. Fonte: github.com/ARMSX2/ARMSX2
(`pcsx2-libretro`); binário ARM64 do buildbot libretro de 2027-01-01,
sha256 em `native/prebuilt/internal.sha256`, licença em
Consoles > Créditos e licenças.

Do padrão enviado pelo dan (NetherSX2) copiamos o **funcionamento aberto**:
BIOS obrigatória do próprio usuário (Consoles > PlayStation 2 > Selecionar
BIOS, arquivo `SCPH*.BIN` de 4 MiB, guardado em `pcsx2/bios`; sem BIOS a
ficha avisa e o jogo não abre), renderer **Vulkan como padrão** com
OpenGL ES selecionável em Gráficos (falha de Vulkan volta pra OpenGL ES),
resolução interna 1×–4× (padrão 1×), boot rápido, ajustes por jogo da base
de compatibilidade (GameIndex) do próprio motor, memory cards persistentes
no aparelho, controles completos (dois analógicos proporcionais, L3/R3,
L1/L2/R1/R2) e salvar/carregar estado. Discos ISO, CHD e CSO do usuário.

O que **não** entrou: o binário do NetherSX2/AetherSX2. O patch e as
configurações do NetherSX2 são abertos (Unlicense), mas o motor dentro dele
é o binário fechado do AetherSX2 — embutir esse binário não é permitido nem
vendável, então o motor é o ARMSX2 aberto. O EtherealSX2 (GPL-3.0, do mesmo
autor do patch) foi avaliado e descartado: parado desde setembro de 2024,
sem motor utilizável; o ARMSX2 é o motor aberto ativo.

## Consoles e ajustes

GameCube e Wii têm **Perfis de compatibilidade** opcionais (correções por
código de jogo: filtros, cópias de imagem, sincronização e CPU; desligar
restaura os arquivos originais na próxima abertura, sem garantia de ganho de
velocidade). PlayStation 2 exige a BIOS do usuário (ver seção própria). Dreamcast aceita CDI e
CHD; Nintendo 3DS aceita 3DS/3DSX compatíveis e requer OpenGL ES 3.2;
Nintendo DS tem caneta na tela inferior. Em GameCube, Wii ou PSP, Gráficos
oferece OpenGL ES ou Vulkan experimental por console, valendo na próxima
abertura; em caso de falha, reabra com o padrão. No PlayStation 2, Vulkan é
o padrão e OpenGL ES é a alternativa, com resolução interna 1×–4×. O menu
de pausa interno abre à direita, na identidade da Arena.

O seletor PT/EN/ES fica no cabeçalho e cobre navegação, ajustes, mensagens
de coleção/capas, nomes de motor e clássicos nativos; seguem em português
parte das mensagens técnicas internas e parte dos clássicos em WebView.

Em Consoles, escolha a plataforma e use Carregar jogo para alternar entre
grade, lista e carrossel (preferência por plataforma). O catálogo agrupa
nomes de arquivo iguais na mesma plataforma, ignorando capitalização, sem
comparar o conteúdo dos discos. Capas locais da pasta `capas` têm prioridade;
a busca usa identificadores internos, CRC de cartuchos e de integrantes de
ZIP e o catálogo de capas da comunidade, com alternativa por ID para discos
Nintendo. O leitor limita a busca de seriais aos primeiros 4 MiB e a
descompactação de ZIP a 32 MiB; formatos comprimidos sem identificador
visível, traduções, hacks e dumps alterados podem exigir associação manual.

Puzzle Block inclui 50 tabuleiros com cristais e bônus de sequência. Sweet
tem 60 fases com gelo e meta de pontos. Space tem 30 setores e 10 encontros
com guardiões. Na validação em aparelho, confira a leitura dos objetivos, a
dificuldade e o tempo de cada campanha.

## Manutenção dos índices

Após gerar os índices de capas, rode `python3 tools/header_index.py
PASTA_DOS_ZIPS` para acrescentar códigos de cabeçalho e pares CRC; a
correspondência exata do arquivo tem prioridade. Para reconstruir os índices,
execute `tools/index_art.py` com Python e msgpack, passando a pasta `rdb` de
libretro/libretro-database. O teste `native/nds-test.cpp` usa um binário
mínimo gerado em diretório temporário com o núcleo Linux. Testes Vulkan
headless: `bash native/test-vulkan.sh CAMINHO_PPSSPP` e
`bash native/test-dolphin-vulkan.sh CAMINHO_DOLPHIN` (NDK r27c em
`ANDROID_NDK_HOME`, núcleos x86_64); os programas sintéticos testam
inicialização e apresentação, sem medir desempenho de jogos nem validar
drivers Android.

## Compilação

Requer Java 17 ou 21, compilador ECJ, Android SDK 35 com build-tools 35.0.0, zip, gzip e Bash. Configure ANDROID_HOME e ECJ com os caminhos locais. Aponte TEST_KEY para uma chave de teste local compatível ou use a chave de teste criada pelo script. Não use essa chave para produção. Execute bash test.sh e bash build.sh. A assinatura gerada localmente é diferente da assinatura de laboratório original. As bibliotecas ARM64 de PSP e Dolphin estão compactadas sem perdas em native/prebuilt e são restauradas durante a compilação. O script nativo para recompilar a ponte usa ANDROID_NDK_HOME e bash native/multi-build.sh bridge.

Os testes de lógica e de EGL não garantem desempenho nem inicialização em um dispositivo. Som, ícones e comandos de toque requerem testes em Android.

## Integrações da versão 1.0.7 (histórico superado)

> Superado na 1.0.9: as plataformas abaixo hoje usam motores internos, com nomes da Arena na tela e créditos em Consoles > Créditos e licenças. O texto seguinte fica só como registro da época.

O pacote de teste do Actions usa com.markys.arena.labci107 e chave temporária. Instala em paralelo à edição anterior. As quatro plataformas novas usam aplicativos instalados separadamente. Citra, DraStic e MAME4droid recebem uma URI com permissão de leitura. Reicast, GENPlusDroid e N64oid abrem para seleção manual. O encaminhamento depende da versão instalada. Os arquivos de BIOS e as configurações de cada aplicativo permanecem nele.

No GameCube e Wii internos, Perfis MMJR2 permite ativar 123 ajustes de 101 arquivos INI do MMJR2 U24.07.02-2407. A seleção mantém a base do Dolphin e aplica diferenças de filtragem, EFB, XFB, sincronização e CPU. Desligar restaura os INI originais na próxima partida. Testar o mesmo jogo com e sem o perfil. Não há garantia de aumento de velocidade. O menu do jogo oferece ajustes locais de saída e latência. No Play! interno a API continua OpenGL ES.

As referências por serial de PS2 vêm do GameIndex do PCSX2 fornecido no NetherSX2 v2.2n-4248 (SonyIndex, SerialStation, PSX DataCenter, Redump, equipe PCSX2). As de GameCube e Wii vêm dos cabeçalhos GameSettings do Dolphin MMJR2. Incluem apenas código, região e título. O índice de nomes das capas usa Libretro Thumbnails. Nenhum binário dos nove aplicativos enviados foi incorporado.
## Campanhas e coleção

## Histórico das versões anteriores

Tudo daqui para baixo descreve versões antigas, na ordem em que foram escritas. Onde um texto antigo contradiz o topo deste arquivo (1.0.9) — por exemplo "não há Vulkan", "seletor de aplicativos removido", motores apenas externos ou nomes de motor de terceiros na tela — vale o topo: a 1.0.9 tem somente motores internos, com nomes de motor da Arena e créditos completos em Consoles > Créditos e licenças. A seção da versão 1.0.7, que descrevia aplicativos externos instalados separadamente, é histórico superado e não descreve esta edição.

# MARKYS Arena Lab 1.0.3 (histórico)

Na primeira abertura da atividade principal, a ilustração MARKYS Arena fica visível por cerca de dois segundos. Toque para avançar. O ícone adaptativo usa o monograma em forma de controle. O nome de instalação permanece MARKYS Arena Lab.

Os 12 consoles usam seus nomes e imagens nos menus internos. As capas externas foram preservadas. Para vincular uma BIOS, abra Consoles, PlayStation ou Neo Geo, Selecionar BIOS. A escolha por arquivo ou pasta é específica para a plataforma. Os arquivos já instalados ficam preservados. A antiga pasta compartilhada não é reutilizada. As demais plataformas não têm seletor de BIOS manual neste pacote.

Verificações locais em test.sh incluem a separação dos formatos de BIOS e o mapeamento dos recursos dos consoles. O teste em aparelho físico continua pendente.

# MARKYS Arena Lab 1.0.2 (histórico)

Oito clássicos disponíveis. Ludo e Paciência foram removidos. As artes dos demais jogos continuam nos recortes originais dos arquivos de imagem compartilhados. A fonte Oxanium acompanha a licença em src/main/assets/Oxanium-OFL.txt.

ArenaUI centraliza os diálogos nativos. Os cinco clássicos WebView sinalizam resultados e confirmações por WebChromeClient. A próxima rodada de Dominó usa a ação que mantém o placar. Os botões de reinício da barra zeram a partida.

Cada plataforma tem uma página própria com acesso à coleção, diretório, arquivos, atualização, controles, configurações, gráficos, áudio, capas e ferramentas. Último jogado guarda a referência local após o primeiro quadro e abre a ficha do jogo. Não restaura automaticamente um estado salvo. Geral inclui Interface e os módulos de emulação disponíveis. Ao trocar de aparelho ou perder acesso à pasta, vincule o diretório novamente.

Testes locais de regras, entradas e geometria em test.sh. Verificação adicional em Chromium offline de cinco jogos em 320×650, 360×780 e 812×375, com simulações de aviso de derrota e reinício em 360×780. Pendente validação do APK em aparelho Android.

# MARKYS Arena Lab 1.0.1 (histórico)

Em Consoles, abra uma plataforma e toque em Configurações. Navegue entre os módulos usando a seta de retorno. Aplicar grava os ajustes do emulador. Pastas, ferramentas e busca de capas têm efeito imediato. Durante a pausa estão disponíveis os módulos de emulação. Para gerenciar arquivos use o menu da coleção.

A busca automática começa ligada e pode ser desativada por console. Os 12 índices compactados em assets/box contêm nomes do catálogo Named_Boxarts de https://thumbnails.libretro.com/. O aplicativo solicita a imagem por HTTPS ao Libretro e, se necessário, ao repositório libretro-thumbnails no GitHub. Esses serviços recebem plataforma, nome da capa e IP. Jogos permanecem no aparelho. A busca pode usar dados móveis. Imagens locais têm prioridade. Nomes ambíguos ou abreviados podem precisar de uma capa local.

Testes de catálogo opcionais em ArtTest recebem os 12 índices HTML na ordem de ArtIndex.systems. Não há capas externas incluídas na distribuição. Validação de interface e transferência em Android físico pendente.

# MARKYS Arena Lab 1.0.0 (histórico)

Atualização de teste ARM64. O APK usa o mesmo pacote e certificado de laboratório da 0.9.9. A chave privada não acompanha o código.

- Consoles → escolha a plataforma → Configurações. O modo USB / Bluetooth usa os controles reconhecidos pelo Android. Para voltar ao menu em tela cheia, toque na imagem ou use Voltar. Salvar e Carregar estão no Menu.
- Uma pasta própria por console. Escolha a pasta que contém seus jogos, não a pasta pai de várias plataformas. Na abertura, a Arena verifica os diretórios vinculados e suas subpastas em segundo plano. Atualizar pasta repete a busca. Arquivos de uma pasta vinculada voltam na próxima busca caso sejam removidos apenas da lista. Jogos avulsos permanecem na coleção. Nenhum arquivo de jogo é apagado.
- Vídeo nítido por padrão. CRT e LCD são máscaras de tela. GameCube e Wii oferecem OpenGL ES ou Vulkan, processamento JIT ou interpretador com cache e quatro modos de compilação de shaders. Mudar a CPU significa mudar o método de emulação. Os outros núcleos usam seus perfis integrados.
- Áudio via AudioTrack ou AAudio compartilhado, com retorno ao AudioTrack em caso de erro. Para comparar no G54, reproduza o mesmo trecho por um minuto com o medidor ativo, mantendo a reserva de 110 ms. Compare velocidade, cortes e atraso de som. Teste 160 ms se persistirem cortes. Reinicie a partida depois de mudar o motor.
- Wii usa Classic por padrão. Na ficha do jogo, o seletor permite gravar Nunchuk por arquivo. Os comandos de agitar não simulam todos os sensores, o ponteiro e os acessórios do console.
- Novos controles, faixa de sistema independente, eixo esquerdo proporcional e ajustes visuais nos clássicos. As capas foram preservadas.
- Validação local de compilação, assinatura, geometria, gráficos EGL e carregamento web offline. Pendente validação em Android físico de desempenho, dispositivos externos, áudio e permissões de pasta.

## Versão 0.9.9 • Arena Lab (histórico)
Atualização da 0.9.8 Lab com o mesmo identificador e certificado de teste. Para GameCube e Wii, abra Consoles → plataforma → Configurações do console → Vídeo e áudio. O mesmo painel está disponível em Pausar. Reabra a partida depois de aplicar mudanças. Os ajustes são por console.

A saída direta em OpenGL faz a apresentação por OpenGL ES com eglSwapBuffers e usa a leitura de pixels para capturas. A opção Compatibilidade mantém a cópia anterior pela CPU. Vulkan não foi implementado. Perfil inicial em 1×, JIT ARM64, Fastmem, CPU em dois núcleos, DSP HLE, reserva de áudio de 110 ms. Shaders assíncronos são opcionais e podem omitir efeitos enquanto compilam. A velocidade compara ciclos executados à taxa do núcleo. O indicador de áudio é a contagem acumulada de esvaziamentos informada pelo AudioTrack. No modo de cópia o contador de quadros pode incluir imagens repetidas.

Foram adaptados para uso local cinco componentes da página https://arena-games.markysconvites.com/ (index-ahv4uyAf.js e index-BiZKA7Ur.css) em src/main/assets/classics. Snake, Xadrez, Damas contra CPU, Dominó e Sinuca abrem em WebView sem rede. Sem login ou sincronização com a página. Damas local para dois continua nativo. Os demais títulos usam a interface Android. As telas web foram testadas offline em Chromium nos tamanhos 390×780 e 812×375, incluindo a saída de jogo. A apresentação direta foi testada em EGL Mesa com superfícies de teste. Não há validação física do Moto G54 nem garantia de paridade com o Dolphin instalado.

MARKYS Arena Lab • instalação separada com identificador com.markys.arena.lab. Biblioteca → Pastas da Arena permite escolher uma pasta para os dados, uma de BIOS e uma por console. A busca de jogos inclui subpastas. Atualizar adiciona arquivos novos e reindexa capas, sem excluir vínculos anteriores. Use nome-base idêntico em capas, por exemplo Jogo.sfc e Jogo.png. A pasta save contém cópias dos estados internos e Carregar lê o estado local. A captura em Pausar gera PNG do quadro em snaps. Não há migração automática entre instalações.
Em 0.9.7, Pausar → Controles permite inverter os lados, regular o tamanho, posicionar os painéis dentro do espaço livre, ativar resposta tátil e ajustar a zona neutra do manche. Os ajustes valem por console. As duas áreas de toque são independentes da superfície de vídeo. Quando o controle virtual fica oculto, o vídeo usa toda a área útil abaixo da barra, preservando a proporção. A prancha design/Controles.svg é uma ilustração produzida com os cálculos de DeckPlan, sem captura de jogos. Os testes de geometria não medem conforto nem desempenho em aparelho físico.

Em 0.9.6, Sair oferece salvar e sair, retomar ou sair sem salvar. A opção de salvar substitui o estado do jogo. O manche do N64 e o modo analógico de PSP, GameCube, Wii e PS2 usam oito direções de intensidade fixa com zona central neutra. Testes de geometria em cinco tamanhos de área útil. Ainda é preciso testar multitoque e gravação em Android real.
As capas e o tamanho das ilustrações seguem a versão 0.9.3. Durante a partida, toque em Pausar para ajustar volume, suavização e exibição do controle virtual. As preferências são salvas por console ao fechar o painel. Restaurar padrão recupera o volume integral, o filtro daquele console, o controle na tela e o modo analógico quando disponível. Verificação em computador, sem teste em aparelho Android.

## Coleção de consoles (histórico)

Abra Consoles, escolha uma plataforma e toque em Importar jogo. Em Biblioteca, selecione o título e toque em Jogar. Todos os jogos usam a Arena. O seletor de aplicativos foi removido. Use Perfis da Arena para ajustar a imagem de cada console. Os IDs de plataformas, vínculos e arquivos de estado foram mantidos. As notas das versões anteriores descrevem recursos históricos.

Os nomes e símbolos são identidades da interface MARKYS. Créditos e licenças estão na área Consoles e nos arquivos de dependências. Para regenerar os vetores e o catálogo, execute node design/marks.mjs na raiz do projeto. A prancha SVG ilustra as identidades.

## Reprodução interna e limitações (histórico)

O leitor prepara uma cópia temporária do disco, de até 10 GiB nos três novos sistemas. É preciso espaço livre equivalente. GameCube aceita ISO, GCM e RVZ. Wii aceita ISO, WBFS e RVZ. PS2 aceita ISO com descritor ISO 9660 e CHD. Os testes de cabeçalho apenas selecionam candidatos para o motor.

OpenGL ES 3.0 ou superior para Dolphin e 3.2 para Play!. A ponte EGL lê o framebuffer de até 1024 × 768 para a superfície da Arena. Isso pode limitar o desempenho. Controle por toque básico e entrada de controle físico. Sem movimento ou apontador Wii. A disponibilidade dos estados de jogo depende do motor. A BIOS PS2 enviada não é usada por Play!.

Testes de desenvolvimento em Linux
- ECJ=/caminho/ecj.jar bash test.sh
- ANDROID_NDK_HOME=/caminho/ndk bash native/test-gpu.sh (Mesa EGL e GLES)
- ANDROID_NDK_HOME=/caminho/ndk bash native/multi-build.sh bridge
- sha256sum -c native/gpu.sha256

A ponte gráfica foi testada isoladamente com Mesa. Em Android ARM64 ainda é preciso validar abertura de discos, apresentação do primeiro quadro, áudio, pausa, retomada, gravação, saída e nova abertura nos três sistemas. Avaliar o desempenho por aparelho antes de distribuir.

Componentes pré-compilados do Libretro, cujas versões baixadas estão identificadas em native/gpu.sha256
- https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/dolphin_libretro_android.so.zip
- https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/play_libretro_android.so.zip
- https://buildbot.libretro.com/assets/system/Dolphin.zip (inclui dolphin-emu/license.txt)
- https://docs.libretro.com/library/dolphin/
- https://docs.libretro.com/library/play/

Os endereços latest podem mudar. Revisar as licenças, avisos e a disponibilidade dos fontes correspondentes antes de qualquer redistribuição. Esta entrega é para desenvolvimento privado.

## Histórico das versões anteriores (continuação)
Prévia Android local para Android 8 ou superior. Sem rede, anúncios ou compras.
Abra a pasta arena099 no Android Studio com JDK 17, Gradle 8.9 e SDK 35.
Para repetir a compilação independente em Linux, instale Android SDK platform 35, build-tools 35.0.0, Java 21 e Eclipse ECJ 3.39.0. Defina ANDROID_HOME e ECJ (caminho do jar). Execute bash build.sh. A chave gerada serve apenas para teste local e não acompanha o projeto.
Teste da lógica com JDK instalado na pasta arena099:
    javac -d out src/main/java/Snake.java tests/Check.java
    java -ea -cp out com.markys.arena.Check

Toque para jogar ou pausar e deslize para virar. O recorde fica no aparelho.
Consoles vincula documentos pelo seletor Android. A importação verifica a extensão e o player NES verifica também o cabeçalho e o tamanho. Remover um vínculo preserva o documento. Consulte os cinco perfis ARM64 abaixo.
Teste manual pendente em aparelho físico: rotação, retomada, gestos, vínculo persistente após reinício e remoção.

Damas local para duas pessoas ou CPU simples. Captura máxima, damas de longo alcance e empate simplificado após tripla repetição ou 40 meios-lances consecutivos com damas sem captura.
Puzzle Block usa três peças por rodada. Complete linhas ou colunas. O recorde fica no aparelho.
Para testar as regras sem empacotar, execute bash test.sh com JDK 17.

## Clássicos adicionados na versão 0.5 (histórico)
- Xadrez para duas pessoas no mesmo aparelho. Roque, en passant, promoção, mate e afogamento. A terceira repetição e a regra dos 50 lances encerram automaticamente. Material insuficiente tem detecção parcial.
- Dominó de compra contra CPU, uma rodada por partida. Escolha a pedra e a extremidade, ou compre se estiver bloqueado.
- Sinuca livre para dois jogadores locais. Arraste para trás em qualquer ponto e solte. Quem fizer quatro das sete bolas vence. A branca encaçapada passa a vez.
- Ludo compacto para dois jogadores com 40 casas comuns, quatro passos finais e quatro peões por jogador. As estrelas protegem contra captura.
- Sweet Blast tem uma fase com 25 movimentos e meta de 1.500 pontos.
- Paciência Klondike com compra de uma carta e reciclagem livre.
- Space Attack tem um setor de 30 drones. Arraste horizontalmente para mirar. Cada drone que passar pela defesa consome uma carga de escudo.

Sem conexão entre aparelhos. As partidas novas não são restauradas após encerramento do processo. Validação visual e de interação Android pendente.

## NES • integração inicial 0.5 (histórico)
Versão interna ARM64. Em Consoles, escolha Nintendo NES. Vincule um cartucho .nes próprio e autorizado pelo seletor do Android. Em Biblioteca, selecione o nome e toque em Jogar. A busca abre o mesmo painel.
Aceita cartuchos iNES simples de até 8 MiB. Não inclui suporte a arquivos compactados, FDS ou a todos os tamanhos NES 2.0. Alguns jogos exigem acessórios ou dados extras. Sem ROMs ou BIOS na distribuição.
Use o direcional multitoque, A, B, Start e Select ou teclas digitais de um controle. Em segundo plano a execução é suspensa. Salvar substitui um estado local por conteúdo de cartucho. Carregar restaura manualmente. Não há gravação automática de bateria ou sincronização em nuvem. Remover o vínculo não apaga o estado.

### Motor nativo
Nestopia libretro, https://github.com/libretro/nestopia/commit/f7f5868259ded630f4d6a6cb5837d11425b37864
Licença do núcleo em native/COPYING e avisos nos arquivos-fonte. O arquivo native/nestopia-source.zip mantém o código original, excluídas três imagens .nes de diagnóstico de vídeo externas à compilação. A adaptação local está em native/bridge.cpp e native/Makefile. A distribuição de binários com o núcleo depende de revisão das obrigações GPL, código correspondente, avisos e compatibilidade dos componentes. Este pacote não define uma licença para o projeto MARKYS.
Em Linux x86_64 com Android NDK r27c, defina ANDROID_NDK_HOME e execute bash native/rebuild.sh para reconstruir apenas a biblioteca arm64-v8a. Com GNU Make e g++ execute bash native/rebuild.sh test para testar o núcleo no computador com um programa sintético. O diagnóstico não usa o JNI Android. Execute bash test.sh para regras e controles Java.
Validação em aparelho pendente: imagens e áudio, botões simultâneos, pausa e rotação, salvar e retomar, reabrir dois jogos diferentes e arquivo removido. Não use a chave de testes em produção.

## Novidades da versão 0.6 • Electric Blue (histórico)
Em Consoles, toque na plataforma para selecionar o arquivo ou abrir um jogo previamente vinculado. No Android ARM64 o player tem controle de toque, teclas digitais, pausa, retomada e um estado por sistema e conteúdo. Salve manualmente antes de sair. Para os cinco consoles desta seção, arquivos de até 8 MiB, sem compactação. A verificação inicial de tamanho e formato não garante compatibilidade. Use apenas arquivos próprios e autorizados.

| Console | Formatos | Controles |
|---|---|---|
| SNES | .sfc e .smc em blocos de 32 KiB, com remoção opcional do cabeçalho de 512 bytes | A, B, X, Y, L, R, Select e Start |
| NES | .nes | A, B, Select e Start |
| Mega Drive | .md .gen .bin com assinatura SEGA no byte 256 | A, B, C e Start |
| Master System | .sms de 8 KiB a 4 MiB em blocos de 1 KiB | 1, 2 e Pause |
| Atari 2600 | .a26 .bin de 2 a 512 KiB em blocos de 1 KiB | disparo, Select e Reset |

O Mega Drive usa uma cópia temporária no cache privado e reduz a taxa de áudio por média de cinco amostras. Não há suporte a discos, acessórios especiais ou jogos que precisem de firmware externo. Apenas um jogador. Consulte as seções 0.7 e 0.8 para os outros perfis.
O arquivo native/multi.cpp adapta a API libretro. O diretório native/cores reúne os fontes usados para compilação. Rode bash native/multi-build.sh no Linux x86_64 com ANDROID_NDK_HOME apontando para r27c. O comando não gera APK. Para os testes sintéticos no computador use bash native/test-cores.sh com gcc, g++, make, unzip e bibliotecas de desenvolvimento. Para regras, perfis e controles execute bash test.sh. Os testes de computador verificam inicialização, entrega de quadros e amostras, gravação e leitura de estado. Não aferem fidelidade audiovisual nem desempenho em aparelho Android. Ainda é necessário testar no celular, inclusive troca de plataforma, rotação, toque simultâneo e latência.
 
### Origens dos novos motores
- https://github.com/libretro/bsnes-mercury/tree/79d7f9de218b6ffa65a80bbdc5828532bc239232 (perfis performance/balanced/accuracy compilados da mesma fonte, GPLv3, arquivos .rom de perfis excluídos).
- https://github.com/drhelius/Gearsystem/tree/46bb2be331105f0d27bbc854866a672034063a5b (GPLv3).
- https://github.com/libretro/stella2014-libretro/tree/7d1361e407e63f29e52892655069e5fb4096e691 (Stella 2014, GPLv2).
- https://github.com/Clownacy/clownmdemu-libretro/tree/a4e557c73258e890fd94542d88c6249d8d98ed75 (AGPLv3). Snapshot com dependências obtidas separadamente das branches dos projetos referenciados, incluindo cabeçalhos libretro-common da árvore Stella. Sem interface SDL nem exemplos e testes do resampler.
 
Uso interno de desenvolvimento. Mantenha os avisos dos autores em cada arquivo compactado. Revisar a compatibilidade entre licenças, termos de cada componente e divulgação dos fontes antes de qualquer distribuição ou monetização.

## Histórico da versão 0.7 • Laboratório ARM64
A tela Consoles exibe quatro novas artes da Arena. PS1, N64 e Neo Geo usam motores internos experimentais. A abertura faz uma cópia temporária no cache privado, então mantenha espaço livre equivalente ao arquivo. A leitura em blocos evita duplicar o jogo inteiro no heap Java. Ao sair normalmente o cache da sessão é removido. Os estados manuais são separados por plataforma e conteúdo.

- PlayStation • PCSX ReARMed. Até 1,5 GiB. BIN bruto de faixa única, CHD, PBP e PS-X EXE passam por triagem inicial. Não há tratamento de CUE, múltiplas faixas nem instalação de BIOS de PS1. O teste usou PS-X EXE sintético com BIOS emulada. Os formatos de disco ainda precisam de teste real.
- Nintendo 64 • ParaLLEl N64 com renderização Angrylion. Z64, N64 e V64 até 64 MiB. O direcional virtual simula o analógico esquerdo em oito direções. Os quatro botões amarelos acionam C. Os eixos de controle físico são convertidos em direções digitais.
- Neo Geo • Geolith MVS. Vincule seu neogeo.zip no botão BIOS. O aplicativo copia o ZIP para a pasta privada e valida inicialmente a estrutura. Apenas cartuchos .neo até 160 MiB. Os antigos ZIPs de jogos permanecem cadastrados. Nenhuma BIOS ou ROM de jogo é fornecida. Testado somente o fluxo sem BIOS.
- PSP • integração externa. Ao confirmar Abrir PPSSPP, a Arena concede leitura temporária do arquivo escolhido ao PPSSPP ou PPSSPP Gold instalado. ISO, CSO e PBP. Controles e salvamentos ficam no player externo. Esta opção não contém o motor PPSSPP. A abertura no Android ainda precisa de teste.

Dependências em native/cores, com respectivos avisos de licença e fontes nas árvores originais:
- https://github.com/libretro/pcsx_rearmed/tree/e18c57469424764a191275868fa292da5899cb42
- https://github.com/libretro/parallel-n64/tree/00175a1c8787c2d98d18d85088c0c17ae677e0c0
- https://github.com/libretro/geolith-libretro/tree/b165a0dfbfcb3b048f6da3f61cbeab2cc57f9a43

Execute bash native/multi-build.sh com NDK r27c para bibliotecas ARM64. Para diagnósticos de computador em Linux x86_64 use bash native/test-next.sh com GNU make, gcc/g++, NASM e cabeçalhos de desenvolvimento de OpenGL. Os testes sintéticos não medem compatibilidade ou desempenho de jogos reais. O diagnóstico do N64 produz amostras de áudio, sem teste auditivo. A revisão de licenças permanece pendente antes da distribuição. Esta entrega não inclui APK.

## Versão 0.8 • Central Electric Blue (histórico)
Em Consoles, as 12 plataformas têm ilustrações próprias. Nove usam um motor interno, incluindo os quatro perfis experimentais PS1, N64, Neo Geo MVS e PSP. Neo Geo depende de BIOS fornecida pelo usuário. A tela identifica separadamente os três atalhos externos. A versão ainda não foi validada em aparelho físico.

- GameCube (ISO, GCM, RVZ) e Wii (ISO, WBFS, RVZ) exigem Dolphin instalado e configurado.
- PS2 (ISO, CHD) exige ARMSX2 estável instalado e configurado, incluindo os arquivos de sistema necessários do usuário.
- PSP (ISO, CSO, PBP) oferece o núcleo de teste interno ou PPSSPP externo, inclusive Gold. O modo interno copia o arquivo para cache privado, com limite de 2000 MiB. Deixe espaço para a cópia e para os estados temporários e finais. ISO é verificado por tamanho e alinhamento. Isso não garante que seja uma imagem de PSP.
- Nos modos externos, o usuário confirma o acesso de leitura ao arquivo antes da abertura. Os controles, a compatibilidade e os salvamentos dependem do aplicativo escolhido. As permissões temporárias são concedidas apenas ao destino explícito. Não há motores Dolphin ou ARMSX2 embutidos.
- No PSP interno, o botão central alterna entre direcional e simulação do analógico em oito direções. O vídeo usa 16:9 e renderização por software. Estados são mapeados diretamente em arquivo e substituídos após gravação. A resposta de toque, retomada, qualidade de áudio e desempenho ainda exigem teste em Android.

### Proveniência e testes
- Dolphin Android, MainActivity e StartupHandler, https://github.com/dolphin-emu/dolphin/tree/master/Source/Android
- ARMSX2, BootSplashActivity, https://github.com/ARMSX2/ARMSX2/tree/master/platforms/android
- PSP experimental v2.0.2-168-gab9a034. Binário pré-compilado do Libretro em src/main/jniLibs/arm64-v8a/libmarkys_psp.so, obtido em https://buildbot.libretro.com/nightly/android/latest/arm64-v8a/ppsspp_libretro_android.so.zip . O endereço nightly é mutável. SHA-256 da biblioteca ARM64: 5f43638461ba8f4d56c2203d6c5c3b03670a7a191624cbaf6d7f78d789d604d2. O script multi-build.sh compila a ponte, não recompila esse núcleo. Projeto https://github.com/hrydgard/ppsspp . Recursos ppge_atlas.meta e ppge_atlas.zim da pasta assets upstream, avisos em native/PPSSPP-LICENSE.txt. Antes de distribuir, obter e verificar o código-fonte correspondente completo e revisar licenças. Pacote privado de desenvolvimento.
- bash test.sh verifica os dez clássicos, perfis e roteamento. Para diagnóstico de PSP no computador use bash native/test-psp.sh /caminho/ppsspp_libretro.so com a variante Linux x86_64 do Libretro. SHA-256 utilizada: 7a75f3a2656ae43018605a36ce3378d4dd6a5dc597acbad8b1ce8cdc98332057. O executável sintético avalia retorno de vídeo e amostras e restauração de estado. Não testa jogos, conexão com aplicativos do telefone ou APK.

## 0.9 • Perfis de emulação (histórico)

Abra Consoles → Perfis de emulação. Cada motor interno recebe opções na abertura. A suavização é independente por console e vale a partir da próxima partida. O padrão favorece pixels definidos em 2D e suavização em N64, PS1 e PSP. A saída estéreo usa o maior valor entre o mínimo do Android e 60 ms de buffer. Esse valor não é uma medição de latência.

| Sistema | Ponto de partida e referência |
|---|---|
| SNES | [bsnes Mercury Performance](https://docs.libretro.com/library/bsnes_mercury_performance/) com região automática e Super FX em 100%. |
| NES | [Nestopia](https://docs.libretro.com/library/nestopia/) com frequência em centésimos de Hz, filtro de áudio e imagem sem simulação NTSC. |
| N64 | ParaLLEl com Angrylion e cxd4. Duas threads de vídeo com quatro ou mais CPUs disponíveis, processamento síncrono abaixo disso. Configuração conservadora de compatibilidade por software. |
| PS1 | [PCSX ReARMed](https://docs.libretro.com/library/pcsx_rearmed/) com GPU em modo automático para threads, resolução original, som gaussiano e sem salto de quadros. |
| PSP | [PPSSPP](https://www.ppsspp.org/docs/settings/graphics/) interno por software ou Vulkan em escala original. No externo, experimentar Vulkan em 1×. |
| Mega Drive | ClownMDEmu com leitura do campo de região em 0x1F0. Prioridade EUA, Europa e Japão. Cabeçalho desconhecido usa NTSC internacional. Filtro passa-baixas ligado. |
| Master System | [Gearsystem](https://docs.libretro.com/library/gearsystem/) com detecção de região, mapper, frequência e FM. |
| Atari (2600/5200/7800/800/Lynx/Jaguar/ST) | Um Atari só na prateleira: a máquina é detectada pelo arquivo e abre no motor certo (Stella 2014, Atari800 com AltirraOS livre, ProSystem, Handy, Virtual Jaguar em HLE/budboot, hatariB com EmuTOS). Lynx pede `lynxboot.img` do usuário; as outras BIOS são opcionais. Teclado touch nos computadores e no keypad do 5200, keypad do Jaguar, rotação automática no Lynx. |
| Neo Geo | [Geolith](https://docs.libretro.com/library/geolith/) MVS americano, 4∶3. Forneça a BIOS compatível. |
| GameCube | [Dolphin](https://dolphin-emu.org/docs/guides/performance-guide/) externo em 1×, 100%, sem AA. Comparar Vulkan e OpenGL por aparelho. |
| Wii | Dolphin externo em 1× e 100%. Escolher controles de movimento e acessórios por jogo. |
| PS2 | [ARMSX2](https://armsx2.net/updates/2.6.5) externo em Auto, 1× e sincronização padrão. |

Os valores são escolhas iniciais da Arena. As opções específicas das versões embarcadas foram conferidas nas fontes de native/cores e native/nestopia-source.zip. Consulte native/presets.h e native/bridge.cpp. Aplicativos externos recebem acesso ao arquivo selecionado e mantêm suas próprias configurações.

Validação em Linux com programas sintéticos. O teste de Mega Drive alterna NTSC e PAL e verifica o volume de amostras PAL. Neo Geo validado apenas na ausência da BIOS. Sem medição de desempenho em Android, jogos comerciais ou execução dos aplicativos externos.
Versão 0.9.1 • A importação MVS verifica quatro entradas de 128 KiB na raiz antes de gravar. Testes com dados sintéticos verificam a estrutura e a preservação do arquivo anterior. A validação estrutural não confirma autenticidade ou inicialização.

## 0.9.2 • BIOS locais opcionais (histórico)
Em Consoles, PlayStation aceita SCPH1001.BIN de 512 KiB com CRC32 37157331 ou ZIP com essa única entrada. O motor pode usar HLE na ausência da BIOS. A inicialização foi testada com um executável de diagnóstico no computador.

Neo Geo usa o ZIP interno neogeo.zip, extraído previamente do RAR pelo usuário. O perfil MVS usa sp-u2.sp1 dos EUA, também reconhecido como usa_2slt.bin com CRC32 e72943de. Sem essas entradas, usa sp-s2.sp1 da Europa. Ambos exigem 000-lo.lo, sfix.sfix e sm1.sm1 na raiz, com 128 KiB cada. A Arena adapta o nome antigo apenas na cópia local. Os estados da Europa são separados dos EUA. Os dois perfis produziram vídeo, áudio e restauração de estado em diagnóstico sintético no Linux. O teste sem BIOS da versão anterior continua disponível.

Nenhuma BIOS ou aplicativo enviado integra o projeto. GameCube, Wii e PS2 dependem de aplicativos externos. O teste de integridade dos arquivos não verifica a procedência dos aplicativos. Desempenho em Android e compatibilidade com jogos reais ainda não foram aferidos.


## Melhor plataforma pra emular: os dez padrões (2027-01-02, local)

Ordem do dan: desempenho primeiro, tamanho não é critério — motor completo,
assets completos, melhor renderer, nada enxugado que custe desempenho.

- **PSP**: PPSSPP atualizado (buildbot 2027-01-02), Vulkan padrão → OpenGL ES →
  software só como último recurso, resolução interna 2× (960×544, opção 1×/3×),
  JIT, assets completos oficiais (170 arquivos, empacotados em
  `native/prebuilt/ppsspp-assets.zip` e extraídos pelo `build.sh` pra
  `assets/PPSSPP/` do APK).
- **DS**: melonDS legado 0.9.3 substituído pelo **melonDS DS** atual (GPLv3):
  JIT, renderer threaded, OpenGL 2× com retorno pra software, DSi automático,
  microfone (botão segura = sopro), BIOS/firmware opcionais do usuário.
  Savestate antigo preservado com tag velha (formato mudou).
- **3DS**: Citra congelado substituído pelo **Azahar 2126.1** (GPLv2): Vulkan
  padrão, 2×, cache de shader em disco, SD virtual, 3ds/cci/cxi/3dsx/zcci/zcxi/app.
  CIA não abre direto no núcleo libretro — a tela avisa e pede CCI.
  Sysdata opcional (aes_keys.txt/seeddb.bin/shared_font.bin).
- **GameCube/Wii**: Dolphin atualizado e pinado, Vulkan padrão com retorno
  OpenGL ES, ubershader assíncrono padrão, resolução 1×–3×, perfis por jogo
  opcionais; Wii com mira IR no toque (Remote) e agitar no botão.
- **Mega Drive**: Mega CD ligado (cue/chd/iso, trilhas irmãs, BIOS do usuário
  bios_CD_U/E/J.bin, BRAM no save). **32X**: sem motor aberto vendável —
  a falta é nomeada na tela, sem fingir suporte.
- **Neo Geo**: ZIP de romset reconhecido e a ficha manda pro Arcade (conjunto
  atual); .neo/CD seguem com BIOS do usuário, UniBIOS dentro do neogeo.zip.
- **SNES**: no padrão SuperRetro16 que o dan enviou, com motor aberto
  vendável — três perfis do bsnes-mercury (GPLv3) embutidos e escolhíveis
  (desempenho padrão, equilibrado, precisão máxima); Snes9x é não comercial
  e o SuperRetro16 é fechado, nenhum dos dois entra. Chips especiais HLE
  padrão com opção LLE (corrigido: sem `bsnes_violate_accuracy` o núcleo
  ignorava a escolha), Super FX 100–300%, região NTSC/PAL, gama do console,
  cortar overscan, filtros Nítido/CRT/LCD/Suave/HQ, TURBO segurando na barra
  (3×), voltar no tempo segurando VOLTAR (~16 s), códigos por jogo no menu
  de pausa (Game Genie/Pro Action Replay/endereço:valor), 4 espaços de save,
  mouse do SNES no toque, formatos sfc/smc/fig/swc/bs e ZIP. Ainda não tem:
  2 jogadores, rede, Chromecast, nuvem e guia — nomeado na tela.
- **Master System**: Game Gear (.gg) e SG-1000 (.sg) expostos, sistema pela
  extensão, bootrom opcional do usuário (bios.sms/bios.gg).
- **N64**: GLideN64 + RSP paralelo + OpenGL ES (antes angrylion+cxd4, o caminho
  lento). O preset de CPU com espaço cai no dynarec rápido — mantido de propósito.
- **PS1**: BIOS de qualquer região (SCPH*.BIN 512 KiB) e .cue com trilhas.
- **Dreamcast**: seletor de BIOS real opcional (dc_boot.bin desliga o HLE),
  resolução 1280×960.

Nenhum padrão fechado/não comercial foi copiado (NetherSX2/AetherSX2, DraStic,
Genesis Plus GX, PicoDrive, Snes9x): copia-se o funcionamento com motor aberto.
