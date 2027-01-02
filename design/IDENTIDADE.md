# MARKYS Arena — identidade (refino visual)

- Paleta: noite `#05080d`, painel `#101a28`, Electric Blue `#009dff`, gelo `#66d9ff`,
  texto `#f3f8ff`, suave `#acc1d7`, borda `#1e3a5c`/`#2c5178`. Sem dourado.
- Fonte: Oxanium (`arena.ttf`, wght 700) em todo texto de interface, inclusive
  descrições de painel e diálogos; números tabulares no CSS dos clássicos.
- Espaçamento (escala única): 4 / 8 / 12 / 16 / 24 / 32 dp·px.
- Raios: 12 tile, 14 botão, 16 card/banner, 24 painel.
- Alvos de toque: mínimo 44px (CSS) / 48dp (Java); foco visível com borda gelo
  2dp·px; pressionado mais claro; desabilitado dessaturado e legível.
- Consoles: títulos são os nomes reais por decisão do dan (busca de capas
  depende deles — não renomear). `Identity.ink` harmonizado na família
  azul/ciano/violeta/verde-água; nenhum logo/marca de console copiado.
- Abertura: fade-in, "toque para continuar" pulsante, progresso dos 2,1s,
  reserva de marca se o pôster falhar. Splash de lançamento com marca.
- Motores: nome de motor da Arena por console na interface (`Engines.java`),
  nunca nome do projeto de origem; upstream só em Consoles > Créditos e
  licenças, `notices/creditos.txt` e `THIRD-PARTY.md`. Arcade: "direto" vs
  "com salvar e carregar". Perfis de GameCube/Wii: "Perfis de
  compatibilidade". Pausa do arcade no mesmo painel Electric Blue/Oxanium
  dos outros consoles. Diálogos de motor/créditos com fundo noite e borda
  azul (`Main.brandDialog`). PT/EN/ES de todas essas telas via `Lang` +
  `languages.txt`.
