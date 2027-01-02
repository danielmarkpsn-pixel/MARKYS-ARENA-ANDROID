package com.markys.arena;
import android.app.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;

final class Performance {
 // PS2: Vulkan é o padrão (como no padrão que o dan enviou); OpenGL ES é a
 // alternativa selecionável e o retorno automático se o Vulkan falhar.
 // GameCube/Wii: OpenGL ES é o padrão — no aparelho do dan o Vulkan do
 // Dolphin fechava o app/voltava ao menu (2027-01-02). Vulkan segue
 // selecionável em Gráficos; PSP/PS2/3DS mantêm Vulkan padrão.
 static boolean vulkan(SharedPreferences p,int i){return (gc(i)||i==6||i==7||i==13)&&p.getBoolean("vk."+i,!gc(i));}
 static int scale(SharedPreferences p,int i){return Math.max(0,Math.min(2,p.getInt("scale."+i,i==6||i==13?1:0)));}
 static int upscale(SharedPreferences p){return Math.max(0,Math.min(3,p.getInt("ps2.upscale",0)));}
 static boolean gc(int id){return id==3||id==4;}
 // Clamp: preferência corrompida não pode virar buffer de áudio gigante/overflow.
 // Reserva de áudio por motor: núcleo leve não precisa da reserva do
 // Dolphin/PS2, e os pesados cortavam com a reserva genérica de 60 ms.
 static final int[] LATENCY={50,50,70,110,110,60,80,90,50,50,50,60,80,80,70,80,50,50,50};
 static int latency(SharedPreferences p,int i){return Math.max(20,Math.min(250,p.getInt("latency."+i,LATENCY[i])));}
 // Opções REAIS de áudio de cada motor (chave do núcleo, valores que ele
 // aceita). Motor sem opção própria não ganha botão fingido: mostra o
 // que ele faz. Guardadas em opt.<chave> e enviadas ao núcleo na abertura.
 static final String[][][] AUDIO={
  {}, // SNES: DSP original, sem opção no núcleo
  {}, // NES: filtro/pop próprios (toggles abaixo)
  {{"parallel-n64-enhanced-hle-audio","Áudio HLE melhorado","disabled","enabled"}},
  {},{}, // GC/Wii: DSP HLE/LLE + método (abaixo)
  {{"pcsx_rearmed_spu_interpolation","Interpolação do SPU","gaussian","cubic","simple"},
   {"pcsx_rearmed_spu_reverb","Reverb do SPU","off","on"}},
  {{"ppsspp_force_lag_sync","Sincronizar áudio e vídeo (lag sync)","disabled","enabled"}},
  {}, // PS2: SPU2 do motor, sem chave libretro de áudio
  {{"clownmdemu_lowpass_filter","Filtro passa-baixa (som da TV)","enabled","disabled"}},
  {{"gearsystem_fm_volume","Volume do FM (YM2413)","100%","75%","50%","125%"},
   {"gearsystem_psg_volume","Volume do PSG","100%","75%","50%","125%"}},
  {{"stella2014_low_pass_filter","2600: filtro passa-baixa","enabled","disabled"},
   {"prosystem_low_pass_filter","7800: filtro passa-baixa","enabled","disabled"},
   {"atari800_pokey_stereo","800/5200: POKEY estéreo","disabled","enabled"}},
  {}, // Neo Geo: YM2610 original
  {{"reicast_enable_dsp","DSP de áudio","enabled","disabled"},
   {"reicast_vmu_sound","Som do VMU","enabled","disabled"}},
  {{"citra_audio_emulation","Emulação de áudio do DSP","hle","lle"}},
  {{"melonds_audio_interpolation","Interpolação de áudio","enabled","disabled"},
   {"melonds_audio_bitdepth","Profundidade de áudio","Auto","16bit"}},
  {}, // Arcade: som da placa, sem chave
  {{"mgba_audio_low_pass_filter","Filtro passa-baixa","disabled","enabled"}},
  {{"mgba_audio_low_pass_filter","Filtro passa-baixa","disabled","enabled"}},
  {{"mgba_audio_low_pass_filter","Filtro passa-baixa","disabled","enabled"}}};
 static final String[] AUDIO_NOTE={
  "Som do DSP original do Super Nintendo, sem filtro por cima.",
  "Som original do NES com filtro e redutor de estalo do canal DMC.",
  "Áudio do RSP; o HLE melhorado troca precisão por desempenho.",
  "DSP do GameCube: HLE rápido ou LLE fiel (mais pesado).",
  "DSP do Wii: HLE rápido ou LLE fiel (mais pesado).",
  "SPU original com interpolação e reverb do próprio motor.",
  "Áudio do PSP sincronizado com o vídeo pelo motor.",
  "SPU2 do PlayStation 2 pelo motor, com a reserva maior dele.",
  "YM2612 + PSG com o filtro passa-baixa da época.",
  "PSG e FM (YM2413) com volumes próprios do motor.",
  "Cada máquina Atari com o som dela: TIA, POKEY, Mikey, Jerry e YM2149.",
  "YM2610 original do Neo Geo, sem filtro por cima.",
  "AICA do Dreamcast com DSP e som do VMU.",
  "DSP do 3DS em HLE (rápido) ou LLE (fiel, mais pesado).",
  "Áudio do DS com interpolação do próprio motor.",
  "Som original de cada placa, como no fliperama.",
  "Áudio do Game Boy Advance; filtro passa-baixa opcional.",
  "Áudio do Game Boy; filtro passa-baixa opcional.",
  "Áudio do Game Boy Color; filtro passa-baixa opcional."};
 static final String[] SYSTEM_NOTE={
  "Motor escolhível em Gráficos: desempenho, equilibrado ou precisão máxima, com chips especiais e Super FX.",
  "Processador e PPU do NES com mapper automático pelo cartucho.",
  "CPU com dynarec e RSP paralelo; gráficos GLideN64.",
  "JIT ARM64 do GameCube; interpretador só pra diagnóstico.",
  "JIT ARM64 do Wii; interpretador só pra diagnóstico.",
  "CPU do PlayStation com GPU por thread e dithering original.",
  "JIT do PSP com memória rápida; software só como último recurso.",
  "EE/VU do PlayStation 2 com ajustes por jogo da base do motor.",
  "68000 + Z80 do Mega Drive; Mega CD com a sua BIOS.",
  "Z80 do Master System/Game Gear/SG-1000 detectado pelo arquivo.",
  "A máquina é detectada pelo arquivo: 2600, 5200, 7800, 800/XL/XE, Lynx, Jaguar/CD ou ST.",
  "68000 + Z80 do Neo Geo em MVS, AES ou CD conforme a BIOS vinculada.",
  "SH4 do Dreamcast com VMU por jogo; BIOS sua desliga o HLE.",
  "CPU do 3DS com JIT, cache de shader em disco e SD virtual.",
  "ARM9/ARM7 do DS com JIT e modo DSi automático.",
  "Placas de fliperama do conjunto atual, com estado do próprio jogo.",
  "ARM do Game Boy Advance no modelo Advance.",
  "CPU do Game Boy no modelo clássico.",
  "CPU do Game Boy Color no modelo Color."};
 static String optionsText(SharedPreferences p,int i){
  StringBuilder out=new StringBuilder();
  for(String[] o:AUDIO[i])out.append(o[0]).append('=')
   .append(p.getString("opt."+o[0],o[2])).append(';');
  return out.toString();
 }
 static int flags(SharedPreferences p,int i){return p.getInt("gpu.flags."+i,21);}
 static boolean direct(SharedPreferences p,int i){return Identity.gpu(i)&&p.getBoolean("direct."+i,true);}
 final Activity a;final int id,ink;final SharedPreferences prefs;LinearLayout rows;
 String only=""; // módulo único: atalho abre só ele, sem repetir o índice geral
 int dp(int px){return Math.round(px*a.getResources().getDisplayMetrics().density);}
 TextView label(String s,int size,int color){
  TextView v=new TextView(a);v.setText(Lang.t(s));v.setTextColor(color);v.setTextSize(size);v.setPadding(0,dp(6),0,dp(6));rows.addView(v);return v;
 }
 void title(String s){TextView v=label(s,13,ink);v.setTypeface(Typeface.DEFAULT_BOLD);v.setLetterSpacing(.09f);}
 Switch toggle(String name,boolean enabled){
  Switch v=new Switch(a);v.setText(Lang.t(name));v.setTextColor(Main.WHITE);v.setChecked(enabled);v.setMinHeight(dp(48));rows.addView(v);return v;
 }
 RadioGroup options(String[] items,int selected){
  RadioGroup group=new RadioGroup(a);group.setOrientation(1);
  for(int i=0;i<items.length;i++){
   RadioButton b=new RadioButton(a);b.setId(View.generateViewId());b.setText(Lang.t(items[i]));b.setTextColor(Main.WHITE);
   b.setMinHeight(dp(45));group.addView(b);if(i==selected)b.setChecked(true);
  }
  rows.addView(group);return group;
 }
 int option(RadioGroup group){
  int checked=group.getCheckedRadioButtonId();
  View view=checked==-1?null:group.findViewById(checked);
  return view==null?0:Math.max(0,group.indexOfChild(view));
 }
 static int clamp(int value,int max){return Math.max(0,Math.min(max,value));}
 final java.util.Map<String,LinearLayout> sheets=new java.util.HashMap<>();
 LinearLayout home,body;
 ScrollView scroll;
 AlertDialog dialog;
 void open(LinearLayout next){
  body=next;scroll.removeAllViews();scroll.addView(next);scroll.scrollTo(0,0);
  next.setAlpha(.6f);next.animate().alpha(1).setDuration(140).start();
 }
 TextView link(String name,String subtitle,Runnable tap){
  TextView v=label("",16,Main.WHITE);
  name=Lang.t(name);subtitle=Lang.t(subtitle);
  android.text.SpannableString line=new android.text.SpannableString(name+"    ›\n"+subtitle);
  int at=name.length()+6;
  line.setSpan(new android.text.style.ForegroundColorSpan(Main.SOFT),at,line.length(),33);
  line.setSpan(new android.text.style.RelativeSizeSpan(.82f),at,line.length(),33);
  v.setText(line);v.setLineSpacing(dp(3),1);v.setPadding(dp(15),dp(12),dp(12),dp(12));
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{Identity.tint(id,22),0xff0b1a30});
  g.setStroke(dp(1),Identity.tint(id,38));g.setCornerRadius(dp(15));v.setBackground(g);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(8);v.setLayoutParams(lp);
  v.setOnClickListener(w->tap.run());return v;
 }
 void module(String name,String detail){
  rows=home;
  LinearLayout sheet=new LinearLayout(a);sheets.put(name,sheet);sheet.setOrientation(1);
  sheet.setPadding(dp(18),dp(12),dp(18),dp(16));sheet.setBackgroundColor(Main.BG);
  if(only.isEmpty())link(name,detail,()->open(sheet));rows=sheet;
  TextView back=label(only.isEmpty()?"‹   Módulos     /     "+Identity.title[id]:"ARENA     /     "+Identity.title[id],14,ink);back.setMinHeight(dp(44));if(only.isEmpty())back.setOnClickListener(v->open(home));
  label(name,24,Main.WHITE).setTypeface(Typeface.DEFAULT_BOLD);
 }
 void tools(Main m,int i){
  module("Pastas e arquivos","Jogos, subpastas e dados da Arena");
  label("Alterações de pastas e buscas são imediatas.",13,Main.SOFT);
  Switch deep=toggle("Pesquisar subpastas",prefs.getBoolean("deep."+i,true));
  deep.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("deep."+i,on).apply();m.refresh(70+i);});
  label("Diretório de jogos, BIOS e Pastas da Arena ficam no menu do console e na Biblioteca — aqui só a busca em subpastas.",13,Main.SOFT);
  module("Capas dos jogos","Busca online e imagens armazenadas");
  label("Catálogo de capas",18,ink);
  label("A Arena busca as imagens por título no catálogo de capas da comunidade e no GitHub. Seus arquivos de jogo ficam no celular. Capas locais têm prioridade. As buscas usam internet e podem consumir dados móveis. Fontes e licenças em Consoles, Créditos e licenças.",14,Main.SOFT);
  if(Covers.metered(m))label("Agora você está em dados móveis: a busca automática fica pausada. A busca manual usa internet.",13,ink);
  {
   label("A Arena lê o código interno ou calcula o CRC32 no aparelho. Só a referência da capa vai ao catálogo de capas.",14,Main.SOFT);
   Switch fallback=toggle("Usar nome se o arquivo não for reconhecido",prefs.getBoolean("nameFallback."+i,true));
   fallback.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("nameFallback."+i,on).apply());
  }
  Switch auto=toggle("Buscar ao atualizar a coleção",prefs.getBoolean("autoArt."+i,true));
  auto.setOnCheckedChangeListener((v,on)->{prefs.edit().putBoolean("autoArt."+i,on).apply();if(on)Covers.fetch(m,i,false);});
  label("Preferência para títulos sem região",15,ink);
  RadioGroup region=options(new String[]{"Estados Unidos","Europa","Japão","Brasil","Mundial"},clamp(prefs.getInt("regionArt."+i,0),4));
  region.setOnCheckedChangeListener((g,key)->prefs.edit().putInt("regionArt."+i,option(g)).apply());
  label("As opções de capas são salvas imediatamente. A preferência vale para novas buscas.",13,Main.SOFT);
  link("Buscar capas ausentes",prefs.getString("lastArt."+i,"Consultar o catálogo agora"),()->{dialog.dismiss();Covers.fetch(m,i,true);});
  link("Limpar imagens baixadas","Preserva capas locais e jogos",()->{
   if(Covers.active.contains(i)){m.msg("Aguarde a busca terminar");return;}
   new AlertDialog.Builder(a).setTitle("Limpar capas deste console?").setMessage("A busca automática também será desligada.").setNegativeButton(Lang.t("Cancelar"),null).setPositiveButton(Lang.t("Limpar"),(d,w)->{
    auto.setChecked(false);dialog.dismiss();prefs.edit().remove("lastArt."+i).apply();
    Covers.queue.execute(()->{
     java.io.File[] items=Covers.folder(m,i).listFiles();if(items!=null)for(java.io.File f:items)f.delete();
     Covers.forget(i);
     m.runOnUiThread(()->{if(!m.isDestroyed()&&m.page==3&&m.selected==i&&m.arcade==null&&m.table==null&&m.board==null)m.show(3);});
    });
   }).show();
  });
 }
 Performance(Activity host,int i){this(host,i,null);}
 Performance(Activity host,int i,Switch sync){this(host,i,sync,"");}
 Performance(Activity host,int i,Switch sync,String start){
  a=host;id=i;ink=Identity.ink[i];only=start==null?"":start;prefs=a.getSharedPreferences("arena",0);
  rows=new LinearLayout(a);rows.setOrientation(1);rows.setPadding(dp(18),dp(16),dp(18),dp(16));
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Identity.tint(i,20),Main.BG});
  rows.setBackground(bg);
  title("ARENA   /   "+Identity.title[i]);
  label("Configurações",23,Main.WHITE).setTypeface(Typeface.DEFAULT_BOLD);
  label("As mudanças entram em vigor ao reabrir o jogo.",14,Main.SOFT);
  home=rows;
  module("Sistema",gc(i)?"Processador e execução em dois núcleos":"Processamento do console");
  module("Interface","Indicadores e aparência da partida");
  Switch meter=toggle("Mostrar velocidade e falhas de áudio",prefs.getBoolean("meter."+i,gc(i)));
  LinearLayout general=sheets.get("Sistema");
  module("Controles","Toque, USB, Bluetooth e tela cheia");
  title("ENTRADA");
  RadioGroup input=options(new String[]{"Toque + controle físico","USB / Bluetooth  •  tela cheia"},prefs.getBoolean("pad."+i,true)?0:1);
  label("Conecte pelo Android. Toque no jogo para abrir o menu em tela cheia.",13,Main.SOFT);
  for(int number:InputDevice.getDeviceIds()){InputDevice dev=InputDevice.getDevice(number);if(dev!=null&&!dev.isVirtual()&&(dev.supportsSource(InputDevice.SOURCE_GAMEPAD)||dev.supportsSource(InputDevice.SOURCE_JOYSTICK)))label("Conectado   •   "+dev.getName(),14,ink);}
  if(i==4)label("Escolha Classic ou Nunchuk ao abrir cada jogo.",14,ink);
  module("Gráficos",gc(i)?"Filtros, renderização e shaders":"Filtros de tela");
  LinearLayout graphics=rows;
  boolean available=(gc(i)||i==6||i==7||i==13)&&a.getPackageManager().hasSystemFeature("android.hardware.vulkan.version");
  if(available)title("MOTOR GRÁFICO");
  RadioGroup renderer=available?options(gc(i)?new String[]{"OpenGL ES  •  padrão","Vulkan  •  alternativo"}:new String[]{"OpenGL ES  •  alternativa","Vulkan  •  padrão"},vulkan(prefs,i)?1:0):null;
  if(available)label("Vulkan usa saída direta na GPU. A alteração vale na próxima partida interna.",13,Main.SOFT);
  title("VÍDEO   /   FILTRO DE TELA");
  RadioGroup fx=i==0?options(new String[]{"Nítido  •  sem suavização","CRT  •  linhas horizontais","LCD  •  grade fina","Suave  •  alta qualidade","HQ  •  suave com linhas leves"},clamp(prefs.getInt("fx."+i,0),4))
   :options(new String[]{"Nítido  •  sem suavização","CRT  •  linhas horizontais","LCD  •  grade fina"},clamp(prefs.getInt("fx."+i,0),2));
  rows=sheets.get("Interface");
  Switch logo=toggle("Mostrar imagem do console na barra",prefs.getBoolean("mark."+i,true));
  rows=general;
  title("CPU   /   EMULAÇÃO");
  RadioGroup cpu=gc(i)?options(new String[]{"JIT ARM64  •  desempenho","Interpretador com cache  •  diagnóstico lento"},(flags(prefs,i)&256)==0?0:1):null;
  if(i==7){title("MOTOR DA ARENA   •   ARENA DISCO 64");label("BIOS do seu PS2 obrigatória em Consoles > PlayStation 2 > Selecionar BIOS. Ajustes por jogo da base de compatibilidade entram automaticamente; memory cards ficam no aparelho.",14,Main.SOFT);}else if(cpu==null){title("MOTOR   /   "+Engines.names[i].toUpperCase(java.util.Locale.ROOT));label(SYSTEM_NOTE[i],14,Main.SOFT);}
  rows=graphics;
  RadioGroup output=null,compilation=null;Switch[] tuning=new Switch[6];
  module("Áudio","Volume, motor de saída e latência");
  LinearLayout audio=rows;rows=graphics;
  if(Identity.gpu(i)){
   int begin=rows.getChildCount();
   title("OPENGL ES   •   RESOLUÇÃO NATIVA");
   output=options(new String[]{"Direto na GPU","Compatibilidade • cópia pela CPU"},direct(prefs,i)?0:1);
   label("Se a imagem ficar preta ou invertida, use Compatibilidade.",13,Main.SOFT);
   if(available){
    int end=graphics.getChildCount();
    Runnable refresh=()->{for(int k=begin;k<end;k++)graphics.getChildAt(k).setVisibility(option(renderer)==1?8:0);};
    renderer.setOnCheckedChangeListener((group,checked)->refresh.run());refresh.run();
   }
  }
  RadioGroup upscale=null,gscale=null,snesMotor=null,snesFx=null,snesRegion=null;Switch snesLle=null,pspSoft=null,snesGamma=null,snesCrop=null,snesMouse=null,snesRewind=null;
  if(gc(i)||i==6||i==13){title("RESOLUÇÃO INTERNA");gscale=options(new String[]{"1×  •  nativa","2×  •  mais nítida"+(i==6||i==13?" (padrão)":""),"3×  •  exige GPU forte"},scale(prefs,i));label("Desempenho primeiro: suba só se o jogo estiver folgado.",13,Main.SOFT);}
  if(i==0){
   // SNES no padrão que o dan enviou (SuperRetro16): motor escolhível,
   // chips, Super FX, região, gama, mouse e voltar no tempo. O que
   // ainda não existe é nomeado, sem fingir.
   title("MOTOR   /   ARENA PIXEL 16");
   snesMotor=options(new String[]{"Desempenho  •  o mais rápido (padrão)","Equilibrado  •  precisão e velocidade","Precisão máxima  •  o mais fiel, mais pesado"},clamp(prefs.getInt("snes.motor",0),2));
   label("Três motores embutidos. Troque se um jogo falhar ou se quiser a imagem mais fiel ao console.",13,Main.SOFT);
   title("CHIPS ESPECIAIS");snesLle=toggle("Chips especiais em LLE (preciso, mais pesado)",prefs.getBoolean("snes.lle",false));label("Desligado usa HLE rápido. Ligue se um jogo com chip especial falhar.",13,Main.SOFT);
   title("SUPER FX   /   VELOCIDADE DO CHIP");
   snesFx=options(new String[]{"100%  •  original (padrão)","150%  •  mais fluido","200%  •  bem mais fluido","300%  •  máximo, pode quebrar o jogo"},clamp(prefs.getInt("snes.superfx",0),3));
   title("REGIÃO");
   snesRegion=options(new String[]{"Automática  •  pelo cartucho (padrão)","NTSC  •  60 Hz","PAL  •  50 Hz"},clamp(prefs.getInt("snes.region",0),2));
   title("IMAGEM E CONTROLE");
   snesGamma=toggle("Gama do console (cores como na TV da época)",prefs.getBoolean("snes.gamma",false));
   snesCrop=toggle("Cortar bordas pretas (overscan)",prefs.getBoolean("snes.crop",false));
   snesMouse=toggle("Mouse do SNES no toque (jogos de mouse)",prefs.getBoolean("snes.mouse",false));
   label("Com o mouse ligado, o toque na tela move o cursor e pressiona o botão. Desligue pros jogos normais.",13,Main.SOFT);
   snesRewind=toggle("Voltar no tempo (segure VOLTAR na barra)",prefs.getBoolean("snes.rewind",true));
   label("Turbo: segure TURBO na barra pra acelerar. Códigos e espaços de save ficam no menu de pausa. Ainda não tem: 2 jogadores, rede, Chromecast e nuvem.",13,Main.SOFT);
  }
  if(i==6){title("RENDERIZAÇÃO");pspSoft=toggle("Software (último recurso, lento)",prefs.getBoolean("psp.software",false));label("Padrão: Vulkan, depois OpenGL ES. Software só se a GPU falhar.",13,Main.SOFT);}
  if(i==7){title("RESOLUÇÃO INTERNA");upscale=options(new String[]{"1×  •  nativa (padrão)","2×  •  mais nítida","3×  •  exige GPU forte","4×  •  exige GPU muito forte"},upscale(prefs));label("Comece em 1×. Suba só se o jogo estiver folgado; resolução maior pode derrubar a velocidade.",13,Main.SOFT);}
  Switch fork=null;
  if(gc(i)){
   // Chave de preferência "mmjr." mantida de propósito: renomear apagaria a escolha já salva do jogador. É nome interno, nunca exibido.
   module("Perfis de compatibilidade","Correções específicas de vídeo e CPU");
   fork=toggle("Aplicar perfis de compatibilidade",prefs.getBoolean("mmjr."+i,false));
   label("Correções por código de jogo, reunidas pela Arena a partir de perfis da comunidade (créditos em Consoles, Créditos e licenças). Inclui ajustes de filtros, cópias de imagem e sincronização. Desative para restaurar os arquivos originais na próxima abertura.",14,Main.SOFT);
   rows=graphics;
   int mask=flags(prefs,i);
   title("SHADERS   /   COMPILAÇÃO");
   compilation=options(new String[]{"Síncrona","Assíncrona  •  pular efeitos em preparo","Completos  •  síncrona","Completos  •  assíncrona (padrão)"},(mask&2097152)!=0?0:(mask&1024)!=0?2:(mask&2)!=0?1:3);
   module("Avançado","Quadros, profundidade e acesso à imagem");
   LinearLayout advanced=rows;
   String[] labels={"CPU em dois núcleos","Shaders assíncronos","Ignorar quadros duplicados","DSP de alta precisão (LLE)","Profundidade rápida","Acesso da CPU à imagem (EFB)"};
   for(int k=0;k<6;k++)if(k!=1){rows=k==0?general:k==3?audio:advanced;tuning[k]=toggle(labels[k],(mask&(1<<k))!=0);}
   label("Ative EFB se o jogo exigir leitura da imagem pela CPU.",13,Main.SOFT);
   rows=audio;label("Desligado usa DSP HLE. LLE exige mais processamento.",13,Main.SOFT);
   rows=graphics;label("A compilação assíncrona pode ocultar efeitos durante o preparo.",13,Main.SOFT);
  }
  rows=audio;
  title("MOTOR   /   "+Engines.names[i].toUpperCase(java.util.Locale.ROOT));
  label(AUDIO_NOTE[i],14,Main.SOFT);
  java.util.List<RadioGroup> audioOpts=new java.util.ArrayList<>();
  for(String[] o:AUDIO[i]){
   title(o[1].toUpperCase(java.util.Locale.ROOT));
   String[] labels=new String[o.length-2];
   int sel=0;String saved=prefs.getString("opt."+o[0],o[2]);
   for(int k=2;k<o.length;k++){labels[k-2]=o[k];if(o[k].equals(saved))sel=k-2;}
   audioOpts.add(options(labels,sel));
  }
  Switch nesFilter=i==1?toggle("Filtro de áudio do NES",prefs.getBoolean("nes.audioFilter",true)):null;
  Switch nesPop=i==1?toggle("Redutor de estalo do DMC",prefs.getBoolean("nes.dmcPop",true)):null;
  SeekBar volume=new SeekBar(a);volume.setMax(100);volume.setProgress(prefs.getInt("volume."+i,100));
  if(sync==null){
   TextView level=label("Volume   "+volume.getProgress()+"%",16,ink);
   volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar b,int n,boolean user){level.setText("Volume   "+n+"%");}
    public void onStartTrackingTouch(SeekBar b){}
    public void onStopTrackingTouch(SeekBar b){}
   });rows.addView(volume,-1,dp(48));
  }else label("Ajuste o volume no menu de pausa.",14,ink);
  title("ÁUDIO   /   MOTOR");
  RadioGroup engine=options(new String[]{"AudioTrack  •  reserva","AAudio  •  nativo com ritmo dinâmico (padrão)"},prefs.getBoolean("aa."+i,true)?1:0);
  Switch push=gc(i)?toggle("Enviar áudio em blocos em vez de por quadro",(flags(prefs,i)&512)!=0):null;
  title("ÁUDIO   /   RESERVA");
  int[] values={40,50,60,70,80,90,110,160};int pos=0;
  for(int k=0;k<values.length;k++)if(values[k]==latency(prefs,i))pos=k;
  String[] bufLabels=new String[values.length];
  for(int k=0;k<values.length;k++)bufLabels[k]=values[k]+" ms"+(values[k]==LATENCY[i]?"  •  recomendado pra este motor":"");
  RadioGroup buffer=options(bufLabels,pos);
  label("Reserva do "+Engines.names[i]+": o recomendado é "+LATENCY[i]+" ms. Maior protege contra cortes e atrasa o som; menor responde mais rápido.",13,Main.SOFT);
  if(host instanceof Main)tools((Main)host,i);
  rows=home;
  Switch useFork=fork;
  RadioGroup mode=output,shaders=compilation,scale=upscale,gScale=gscale,motor=snesMotor,sfx=snesFx,region=snesRegion;Switch lle=snesLle,soft=pspSoft,gamma=snesGamma,crop=snesCrop,mouse=snesMouse,rewind=snesRewind;
  scroll=new ScrollView(a);open(sheets.getOrDefault(start,home));
  dialog=new AlertDialog.Builder(a).setView(scroll).setPositiveButton(Lang.t("Aplicar"),(d,w)->{
   SharedPreferences.Editor edit=prefs.edit().putInt("latency."+i,values[option(buffer)]).putBoolean("meter."+i,meter.isChecked());
   if(useFork!=null)edit.putBoolean("mmjr."+i,useFork.isChecked());
   edit.putBoolean("vk."+i,available&&option(renderer)==1);
   if(scale!=null)edit.putInt("ps2.upscale",option(scale));
   if(gScale!=null)edit.putInt("scale."+i,option(gScale));
   if(lle!=null)edit.putBoolean("snes.lle",lle.isChecked());
   if(motor!=null)edit.putInt("snes.motor",option(motor)).putInt("snes.superfx",option(sfx)).putInt("snes.region",option(region))
    .putBoolean("snes.gamma",gamma.isChecked()).putBoolean("snes.crop",crop.isChecked())
    .putBoolean("snes.mouse",mouse.isChecked()).putBoolean("snes.rewind",rewind.isChecked());
   if(soft!=null)edit.putBoolean("psp.software",soft.isChecked());
   for(int k=0;k<AUDIO[i].length;k++)edit.putString("opt."+AUDIO[i][k][0],AUDIO[i][k][2+option(audioOpts.get(k))]);
   if(nesFilter!=null)edit.putBoolean("nes.audioFilter",nesFilter.isChecked()).putBoolean("nes.dmcPop",nesPop.isChecked());
   edit.putBoolean("mark."+i,logo.isChecked());
   if(sync==null)edit.putInt("volume."+i,volume.getProgress());
   edit.putInt("fx."+i,option(fx)).putBoolean("aa."+i,option(engine)==1).putBoolean("pad."+i,option(input)==0);
   if(mode!=null)edit.putBoolean("direct."+i,option(mode)==0);
   if(gc(i)){
    int bits=option(cpu)*256+(push.isChecked()?512:0);for(int k=0;k<6;k++)if(k!=1&&tuning[k].isChecked())bits|=1<<k;
    bits|=new int[]{2097152,2,1024,2048}[option(shaders)];
    bits|=flags(prefs,i)&~0xF3F; // preserva bits que esta tela não conhece
    edit.putInt("gpu.flags."+i,bits);
   }
   if(sync!=null)sync.setChecked(option(input)==0);edit.apply();
  }).setNeutralButton(Lang.t("Padrão"),(d,w)->{SharedPreferences.Editor edit2=prefs.edit().remove("mmjr."+i).remove("vk."+i).remove("mark."+i).remove("aa."+i).remove("fx."+i).remove("pad."+i).remove("direct."+i).remove("gpu.flags."+i).remove("latency."+i).remove("meter."+i).remove("volume."+i).remove("ps2.upscale").remove("scale."+i).remove("snes.lle").remove("snes.motor").remove("snes.superfx").remove("snes.region").remove("snes.gamma").remove("snes.crop").remove("snes.mouse").remove("snes.rewind").remove("psp.software");for(String[] o:AUDIO[i])edit2.remove("opt."+o[0]);edit2.apply();}).setNegativeButton(Lang.t("Cancelar"),null).create();
  dialog.setOnKeyListener((d,key,event)->{
   if(key!=KeyEvent.KEYCODE_BACK||body==home||!only.isEmpty())return false;
   if(event.getAction()==KeyEvent.ACTION_UP)open(home);
   return true;
  });
  dialog.show();
  // Horizontal: menu em tela cheia, sem faixa cortada.
  android.util.DisplayMetrics dm=a.getResources().getDisplayMetrics();
  if(dm.widthPixels>dm.heightPixels)dialog.getWindow().setLayout(-1,-1);
  else dialog.getWindow().setLayout(Math.min(dp(520),dm.widthPixels),-2);
 }
}
