package com.markys.arena;
import android.app.*;
import android.os.*;
import android.content.*;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.net.Uri;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
 static final int BG=0xff05080d, PANEL=0xff101a28, WHITE=0xfff3f8ff, BLUE=0xff009dff, SOFT=0xffacc1d7;
 String[] games={"Snake Attack","Xadrez","Damas","Dominó","Sinuca","Puzzle Block","Sweet Blast","Space Attack"};
 String[] consoles=Identity.title;
 String[] formats={"sfc smc fig swc bs zip","nes","z64 n64 v64","iso gcm rvz","iso wbfs rvz","chd bin cue pbp exe","iso cso pbp","iso chd cso","md gen bin cue chd iso","sms gg sg",Atari.formats,"neo cue chd zip","cdi chd gdi cue","3ds cci cxi 3dsx zcci zcxi app","nds dsi ids","zip 7z","gba","gb","gbc gb"};
 String[] tabs={"Início","Clássicos","Consoles","Biblioteca"};
 SharedPreferences prefs;
 LinearLayout root,list;
 int page,pick;
 Board board;
 int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
 GradientDrawable fill(int a,int b){
  GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});
  g.setCornerRadius(dp(18));return g;
 }
 LinearLayout box(boolean horizontal){
  LinearLayout b=new LinearLayout(this);b.setOrientation(horizontal?0:1);return b;
 }
 TextView label(String s,int size,int color){
  TextView t=new TextView(this);t.setText(Lang.t(s));t.setTextSize(size);t.setTextColor(color);
  t.setTypeface(ArenaUI.font(this));t.setGravity(Gravity.CENTER_VERTICAL);t.setLineSpacing(0,1.12f);
  t.setPadding(dp(8),dp(4),dp(8),dp(4));return t;
 }
 void add(View v){list.addView(v,new LinearLayout.LayoutParams(-1,-2));}
 void card(String title,String hint,View.OnClickListener click){
  LinearLayout c=box(false);GradientDrawable shell=fill(PANEL,0xff101e30);shell.setStroke(dp(1),0xff1e3a5c);
  c.setBackground(shell);c.setPadding(dp(12),dp(8),dp(12),dp(8));c.setMinimumHeight(dp(56));
  c.addView(label(title,18,WHITE));c.addView(label(hint,13,SOFT));c.setOnClickListener(click);
  ArenaUI.pressable(c);c.setContentDescription(title);
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);list.addView(c,p);
 }
 Bitmap brand,art,extra,systems,next,finalpads;
 Bitmap atlas(String name){
  return BitmapFactory.decodeResource(getResources(),getResources().getIdentifier(name,"drawable",getPackageName()));
 }
 class Picture extends View {
  Bitmap img; Rect region; float ratio;
  Paint brush=new Paint(3);
  Picture(Bitmap img,Rect region,String description){
   super(Main.this);this.img=img;this.region=region;
   ratio=(float)region.height()/region.width();setContentDescription(description);
  }
  protected void onMeasure(int w,int h){
   int width=MeasureSpec.getSize(w);int height=Math.round(width*ratio);
   setMeasuredDimension(width,resolveSize(height,h));
  }
  protected void onDraw(Canvas c){
   float width=Math.min(getWidth(),getHeight()/ratio),height=width*ratio;
   float l=(getWidth()-width)/2f,t=(getHeight()-height)/2f;
   RectF dest=new RectF(l,t,l+width,t+height);
   Path mask=new Path();mask.addRoundRect(dest,dp(12),dp(12),Path.Direction.CW);c.clipPath(mask);
   c.drawBitmap(img,region,dest,brush);
  }
 }
 class Symbol extends View {
  Paint pen=new Paint(1);int id;
  Symbol(int id,int color){
   super(Main.this);this.id=id;pen.setColor(color);pen.setStrokeWidth(1.8f);
   pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);
  }
  protected void onDraw(Canvas c){
   float scale=Math.min(getHeight(),getWidth())/25f;c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);c.translate(-12,-12);
   if(id==0){
    Path h=new Path();h.moveTo(2,11);h.lineTo(12,2);h.lineTo(22,11);h.moveTo(5,9);h.lineTo(5,21);h.lineTo(10,21);h.lineTo(10,14);h.lineTo(14,14);h.lineTo(14,21);h.lineTo(19,21);h.lineTo(19,9);c.drawPath(h,pen);
   }else if(id==1){
    c.drawCircle(12,6,4,pen);c.drawLine(7,11,17,11,pen);c.drawLine(10,11,7,18,pen);c.drawLine(14,11,17,18,pen);c.drawRoundRect(5,18,19,21,1,1,pen);
   }else if(id==2){
    Path g=new Path();g.moveTo(7,6);g.lineTo(17,6);g.cubicTo(22,6,24,23,19,19);g.lineTo(15,15);g.lineTo(9,15);g.lineTo(5,19);g.cubicTo(0,23,2,6,7,6);c.drawPath(g,pen);
    c.drawLine(6,11,10,11,pen);c.drawLine(8,9,8,13,pen);c.drawPoint(15,12,pen);c.drawPoint(18,10,pen);
   }else if(id==3){
    for(int i=0;i<3;i++){if(i==2)c.rotate(-14,15,4);c.drawRoundRect(3+i*6,4,7+i*6,20,1,1,pen);}
   }else{c.drawCircle(10,10,7,pen);c.drawLine(15,15,21,21,pen);}
  }
 }
 void header(){
  LinearLayout row=box(true);row.setGravity(Gravity.CENTER_VERTICAL);
  row.addView(new Picture(brand,new Rect(1041,66,1325,136),"Markys Arena Games"),dp(158),dp(50));
  row.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));
  TextView language=label(Lang.code().toUpperCase(Locale.ROOT),15,BLUE);language.setMinWidth(dp(48));language.setMinHeight(dp(48));language.setGravity(17);
  language.setOnClickListener(v->Lang.choose(this));ArenaUI.pressable(language);language.setContentDescription("Idioma");row.addView(language);
  Symbol search=new Symbol(4,WHITE);search.setContentDescription("Buscar");
  FrameLayout hit=new FrameLayout(this);hit.addView(search,new FrameLayout.LayoutParams(dp(24),dp(24),17));hit.setOnClickListener(v->search());
  ArenaUI.pressable(hit);hit.setContentDescription("Buscar");row.addView(hit,dp(48),dp(48));add(row);
 }
 void search(){
  EditText query=new EditText(this);query.setHint(Lang.t("Jogo, console ou arquivo"));query.setSingleLine();
  query.setTextColor(WHITE);query.setHintTextColor(SOFT);query.setTypeface(ArenaUI.font(this));query.setMinHeight(dp(48));
  ListView results=new ListView(this);ArrayList<String> names=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
  ArrayAdapter<String> items=new ArrayAdapter<>(this,android.R.layout.simple_list_item_1,names);results.setAdapter(items);
  results.setDivider(new android.graphics.drawable.ColorDrawable(0xff1e3a5c));results.setDividerHeight(dp(1));
  LinearLayout panel=box(false);panel.setBackgroundColor(0xff0a1626);panel.setPadding(dp(16),dp(16),dp(16),dp(16));
  panel.addView(query);panel.addView(results,-1,dp(265));
  AlertDialog dialog=new AlertDialog.Builder(this).setView(panel).setNegativeButton(Lang.t("Voltar"),null).create();
  Runnable filter=()->{
   String q=query.getText().toString().toLowerCase(Locale.ROOT).trim();names.clear();actions.clear();
   for(String game:games)if(Lang.t(game).toLowerCase(Locale.ROOT).contains(q)){
    names.add(Lang.t(game)+"  •  "+Lang.t("Jogar"));actions.add(()->launch(game));}
   for(int i=0;i<consoles.length;i++){final int j=i;if((consoles[i]+" "+aliases[i]).toLowerCase(Locale.ROOT).contains(q)){names.add(consoles[i]+"  •  Abrir console");actions.add(()->systemMenu(j));}}
   for(String key:files()){String file=prefs.getString(key,"").split(":",2)[1];if(file.toLowerCase(Locale.ROOT).contains(q)){names.add(file);actions.add(()->entry(key));}}
   if(names.isEmpty())names.add("Nenhum resultado");items.notifyDataSetChanged();
  };
  query.addTextChangedListener(new android.text.TextWatcher(){
   public void afterTextChanged(android.text.Editable e){filter.run();}
   public void beforeTextChanged(CharSequence s,int a,int b,int c){}
   public void onTextChanged(CharSequence s,int a,int b,int c){}
  });
  results.setOnItemClickListener((p,v,i,l)->{if(i<actions.size()){dialog.dismiss();actions.get(i).run();}});
  filter.run();dialog.show();
 }
 String[] aliases={"SNES","NES","N64","GC","Wii","PS1","PSP","PS2","Genesis","SMS","Atari 2600 5200 7800 800 Lynx Jaguar ST","NeoGeo","DC","3DS","NDS","Arcade","GBA","GB","GBC"};
 String formatLabel(int id){return id==10?"2600 · 5200 · 7800 · 800 · LYNX · JAGUAR · ST":formats[id].toUpperCase(Locale.ROOT).replace(" ","  ·  ");}
 LinearLayout signature(int id){
  LinearLayout line=box(true);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(dp(12),dp(12),dp(12),dp(12));
  ImageView symbol=new ImageView(this);
  symbol.setImageResource(getResources().getIdentifier("console_"+id,"drawable",getPackageName()));
  symbol.setContentDescription(consoles[id]);line.addView(symbol,dp(90),dp(90));
  LinearLayout lines=box(false);
  TextView name=label(consoles[id],24,WHITE);name.setLetterSpacing(.09f);name.setSingleLine();name.setAutoSizeTextTypeUniformWithConfiguration(14,24,1,android.util.TypedValue.COMPLEX_UNIT_SP);name.setTypeface(ArenaUI.font(this));name.setPadding(dp(12),0,0,0);
  TextView platform=label(formatLabel(id),12,Identity.ink[id]);platform.setPadding(dp(12),dp(4),0,0);platform.setLetterSpacing(.08f);
  lines.addView(name);lines.addView(platform);line.addView(lines,new LinearLayout.LayoutParams(0,-2,1));
  return line;
 }
 void systemRow(int id,int artIndex){
  int count=0;
  for(String key:files())if(prefs.getString(key,"").startsWith(id+":"))count++;
  LinearLayout line=box(true);line.setGravity(Gravity.CENTER_VERTICAL);
  GradientDrawable shell=fill(0xff102d4a,0xff081324);shell.setStroke(dp(1),0xff164369);
  line.setBackground(shell);line.setPadding(dp(8),dp(8),dp(8),dp(8));
  Bitmap sheet=artIndex>=8?finalpads:artIndex>=4?next:systems;
  artIndex%=4;
  int size=sheet.getWidth()/2,x=artIndex%2*size,y=artIndex/2*size;
  line.addView(new Picture(sheet,new Rect(x+4,y+4,x+size-4,y+size-4),consoles[id]),dp(92),dp(92));
  LinearLayout info=box(false);
  info.addView(label(consoles[id],18,WHITE));
  info.addView(label(formatLabel(id),12,0xff54dfff));
  if(Identity.gpu(id))info.addView(label("Experimental",12,SOFT));
  info.addView(label(count==0?"Importar jogo":count==1?"1 jogo vinculado":count+" jogos vinculados",13,SOFT));
  line.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  line.addView(label("›",26,BLUE));
  line.setOnClickListener(v->systemMenu(id));ArenaUI.pressable(line);line.setContentDescription(consoles[id]);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);list.addView(line,lp);
 }
 void directory(int kind){
  Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(1|64|128|(kind==60?2:0));
  startActivityForResult(intent,kind);
 }
 String folderName(String key){
  String s=prefs.getString(key,null);if(s==null)return "Escolher pasta";
  String path=android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(s));
  return path.substring(Math.max(path.lastIndexOf('/'),path.lastIndexOf(':'))+1);
 }
 void manage(){
  String[] options={"Pasta da Arena   •   "+folderName(Folders.ROOT),"Pasta de jogos por console","Atualizar pastas vinculadas"};
  new AlertDialog.Builder(this).setTitle("Pastas da Arena").setItems(options,(d,i)->{
   if(i==0)directory(60);
   else if(i==1){
    String[] labels=consoles.clone();for(int n=0;n<consoles.length;n++)labels[n]+="   /   "+folderName(Folders.game(n));
    new AlertDialog.Builder(this).setTitle("Selecione o console").setItems(labels,(a,n)->directory(70+n)).show();
   }else{
    for(int n=0;n<consoles.length;n++){String path=prefs.getString(Folders.game(n),null);if(path!=null)index(70+n,Uri.parse(path),true);}
    if(prefs.contains(Folders.ROOT))refresh(60);else msg("Atualizando coleções…");
   }
  }).show();
 }
 static int biosIdFor(int code){return new int[]{5,11,10,7,8,9,12,13,14}[code-61];}
 static int biosCodeFor(int id){return id==5?61:id==11?62:id==10?63:id==7?64:id==8?65:id==9?66:id==12?67:id==13?68:69;}
 void refresh(int code){
  String key=code==60?Folders.ROOT:code>=61&&code<=69?Identity.biosKey(biosIdFor(code)):Folders.game(code-70);
  if(code>=70&&prefs.contains(Folders.ROOT))index(60,Uri.parse(prefs.getString(Folders.ROOT,"")),true);
  String stored=prefs.getString(key,null);if(stored!=null)index(code,Uri.parse(stored));
 }
 void index(int code,Uri uri){index(code,uri,false);}
 void index(int code,Uri uri,boolean silent){
  if(code>=70)for(int j=0;j<consoles.length;j++)if(j!=code-70&&uri.toString().equals(prefs.getString(Folders.game(j),""))){
   if(!silent)msg("Esta pasta já pertence a "+consoles[j]+". Selecione uma pasta exclusiva.");return;
  }
  int console=code-70;int biosId=code>=61&&code<=69?biosIdFor(code):-1;
  String key=code==60?Folders.ROOT:biosId>=0?Identity.biosKey(biosId):Folders.game(console);
  io.execute(()->{
   try{
    ContentResolver cr=getContentResolver();
    Map<String,String> found=new LinkedHashMap<>();
    if(code==60){
     Uri root=Folders.root(uri);
     Folders.sub(cr,root,"save");Folders.sub(cr,root,"snaps");
     Uri covers=Folders.sub(cr,root,"capas");
     Folders.list(cr,covers,(file,name,dir)->{
      if(!dir&&name.toLowerCase(Locale.ROOT).matches(".+\\.(png|jpg|jpeg|webp)"))
       found.put("art."+Folders.stem(name).toLowerCase(Locale.ROOT),file.toString());
     });
    }else Folders.scan(cr,uri,biosId>=0||prefs.getBoolean("deep."+console,true),(file,name,dir)->{
     String lower=name.toLowerCase(Locale.ROOT);
     if(biosId>=0){
      if(Identity.accepts(biosId,lower))found.put(name,file.toString());
     }else if(lower.contains(".")&&Arrays.asList(formats[console].split(" ")).contains(lower.substring(lower.lastIndexOf('.')+1))){
      found.put(file.toString(),console+":"+name);
     }
    });
    runOnUiThread(()->{
     if(isDestroyed())return;
     SharedPreferences.Editor edit=prefs.edit().putString(key,uri.toString());
     if(code>=70){
      String old=prefs.getString(key,"")+"/document/";
      for(String k:files())if(k.startsWith(old)&&prefs.getString(k,"").startsWith(console+":")&&!found.containsKey(k))edit.remove(k);
     }
     if(code==60)for(String k:prefs.getAll().keySet())if(k.startsWith("art."))edit.remove(k);
     if(biosId<0)for(Map.Entry<String,String> e:found.entrySet())
      if(code==60||!prefs.contains(e.getKey())||prefs.getString(e.getKey(),"").startsWith(console+":"))edit.putString(e.getKey(),e.getValue());
     edit.apply();
     if(code>=70)Covers.fetch(this,console,false);
     if(silent){if(page==3&&(selected==console||code==60)&&board==null&&arcade==null&&table==null)show(3);return;}
     if(code>=70){selected=console;browsing=true;}
     if(biosId>=0){
      if(found.isEmpty())msg(biosId==5?"Selecione uma pasta com a BIOS do PS1 (SCPH*.BIN de qualquer região).":biosId==7?"Selecione uma pasta com a BIOS do PS2 (arquivo SCPH*.BIN ou *BIOS*.BIN de 4 MiB, do seu console).":biosId==10?"Selecione uma pasta com a BIOS Atari (lynxboot.img, 5200.rom, ATARIXL.ROM, tos.img…).":"Selecione uma pasta com neogeo.zip, aes.zip, neocd.zip ou neocdz.zip.");
      else{
       String[] names=found.keySet().toArray(new String[0]);
       new AlertDialog.Builder(this).setTitle(consoles[biosId]+"   /   BIOS").setItems(names,(d,i)->installBios(Uri.parse(found.get(names[i])),biosId)).show();
      }
     }else{
      msg(code==60?"Pastas prontas • save, snaps e capas. Capas encontradas: "+found.size():consoles[console]+" • Jogos encontrados: "+found.size());show(3);
     }
    });
   }catch(Exception e){if(!silent)runOnUiThread(()->msg("Não foi possível acessar a pasta. Confira as permissões e selecione outra pasta."));}
  });
 }
 static final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
 boolean isFav(String key){return prefs.getBoolean("fav."+key,false);}
 void toggleFav(String key){
  boolean on=!isFav(key);prefs.edit().putBoolean("fav."+key,on).apply();
  msg(on?"★  Favoritado":"Removido dos favoritos");show(page);
 }
 TextView star(String key){
  boolean on=isFav(key);
  TextView star=label(on?"★":"☆",24,on?0xffffc94d:SOFT);star.setGravity(17);
  star.setMinWidth(dp(48));star.setMinHeight(dp(48));
  star.setContentDescription(Lang.t(on?"Desfavoritar":"Favoritar"));
  star.setOnClickListener(v->toggleFav(key));ArenaUI.pressable(star);return star;
 }
 java.util.List<String> favorites(){
  java.util.List<String> out=new ArrayList<>();
  for(String key:files())if(isFav(key))out.add(key);
  out.sort((a,b)->prefs.getString(a,"").split(":",2)[1].compareToIgnoreCase(prefs.getString(b,"").split(":",2)[1]));
  return out;
 }
 void favoritesSection(int limit){
  java.util.List<String> favs=favorites();if(favs.isEmpty())return;
  add(label("★  FAVORITOS    /    "+favs.size(),13,0xffffc94d));
  for(String key:favs.subList(0,Math.min(limit,favs.size()))){String[] d=prefs.getString(key,"").split(":",2);libraryItem(key,d[1],Integer.parseInt(d[0]),canPlay(Integer.parseInt(d[0]),d[1]));}
 }
 void libraryItem(String key,String name,int id,boolean playable){
  String art=Covers.local(this,id,name);
  String hint=consoles[id]+(playable?"  •  ▶  Jogar":"  •  Ver requisitos");
  LinearLayout row=box(true);row.setGravity(Gravity.CENTER_VERTICAL);
  GradientDrawable shell=fill(PANEL,0xff101e30);shell.setStroke(dp(1),0xff1e3a5c);row.setBackground(shell);
  row.setPadding(dp(6),dp(6),dp(4),dp(6));
  FrameLayout box=new FrameLayout(this);
  GradientDrawable inset=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff0a1a30,0xff050d1a});
  inset.setCornerRadius(dp(10));inset.setStroke(dp(1),0xff1e3a5c);box.setBackground(inset);box.setClipToOutline(true);
  box.setOutlineProvider(new ViewOutlineProvider(){public void getOutline(View v,Outline o){o.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(10));}});
  ImageView cover=new ImageView(this);cover.setScaleType(ImageView.ScaleType.FIT_CENTER);cover.setPadding(dp(4),dp(4),dp(4),dp(4));
  box.addView(cover,new FrameLayout.LayoutParams(-1,-1));row.addView(box,dp(54),dp(68));
  LinearLayout info=box(false);info.setPadding(dp(4),0,0,0);TextView title=label(name,15,WHITE);title.setMaxLines(2);
  title.setEllipsize(android.text.TextUtils.TruncateAt.END);info.addView(title);info.addView(label(hint,12,SOFT));
  row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  TextView fav=star(key);fav.setMinWidth(dp(44));fav.setMinHeight(dp(44));row.addView(fav);
  row.setOnClickListener(v->entry(key));ArenaUI.pressable(row);row.setContentDescription(name);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(6);list.addView(row,lp);
  if(art==null)cover.setImageResource(getResources().getIdentifier("console_"+id,"drawable",getPackageName()));else loadCover(cover,art);
 }
 void loadCover(ImageView cover,String art){Covers.load(cover,art);}
 int selected=-1;
 void consolePair(int i,String a,String b,Runnable x,String c,String d,Runnable y){
  LinearLayout line=box(true);line.setBaselineAligned(false);
  for(int k=0;k<2;k++){
   LinearLayout item=box(false);item.setGravity(Gravity.CENTER_VERTICAL);
   item.setPadding(dp(8),dp(8),dp(8),dp(8));item.setMinimumHeight(dp(72));
   GradientDrawable shell=fill(Identity.tint(i,18),0xff081728);shell.setStroke(dp(1),Identity.tint(i,32));item.setBackground(shell);
   TextView head=label(k==0?a:c,16,WHITE);head.setTypeface(ArenaUI.font(this));item.addView(head);
   TextView sub=label(k==0?b:d,13,Identity.ink[i]);sub.setMaxLines(2);sub.setEllipsize(android.text.TextUtils.TruncateAt.END);item.addView(sub);
   Runnable action=k==0?x:y;item.setOnClickListener(v->action.run());ArenaUI.pressable(item);
   item.setContentDescription(k==0?a:c);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(k==0?0:dp(4),0,k==0?dp(4):0,dp(8));line.addView(item,lp);
  }
  add(line);
 }
 boolean browsing;
 void browse(int i){Covers.fetch(this,i,false);selected=i;browsing=true;show(3);}
 void openModule(int id,String name){new Performance(this,id,null,name);}
 protected void onResume(){
  super.onResume();
  if(page==3&&selected>=0&&!browsing&&board==null&&table==null&&arcade==null)show(3);
 }
 void systemMenu(int id){browsing=false;selected=id;show(3);}
 void recents(){
  java.util.List<String> seen=new ArrayList<>();
  for(int j=0;j<consoles.length;j++){String r=prefs.getString("recent."+j,"");if(!r.isEmpty()&&files().contains(r)&&!seen.contains(r))seen.add(r);}
  if(seen.isEmpty())return;
  add(label("CONTINUAR JOGANDO",13,BLUE));
  for(String key:seen.subList(0,Math.min(3,seen.size()))){String[] d=prefs.getString(key,"").split(":",2);libraryItem(key,d[1],Integer.parseInt(d[0]),canPlay(Integer.parseInt(d[0]),d[1]));}
 }
 void collection(int i){
  if(i<0){
   add(label("Biblioteca",28,WHITE));
   favoritesSection(Integer.MAX_VALUE);
   if(favorites().isEmpty())card("★  Favoritos","Toque na estrela de um jogo pra ele ficar aqui",v->{});
   recents();
   card("Pastas da Arena","Jogos, saves, capturas e capas",v->manage());
   java.util.List<String> all=new ArrayList<>(files());
   all.sort((a,b)->prefs.getString(a,"").split(":",2)[1].compareToIgnoreCase(prefs.getString(b,"").split(":",2)[1]));
   add(label("TODOS OS JOGOS    /    "+all.size(),13,BLUE));
   if(all.isEmpty())card("Nenhum jogo ainda","Vincule uma pasta em Pastas da Arena ou abra um console",v->show(2));
   for(String key:all){String[] d=prefs.getString(key,"").split(":",2);libraryItem(key,d[1],Integer.parseInt(d[0]),canPlay(Integer.parseInt(d[0]),d[1]));}
   return;
  }
  add(signature(i));
  String folder=prefs.getString(Folders.game(i),null);
  ArrayList<String> games=new ArrayList<>();
  for(String key:files())if(prefs.getString(key,"").startsWith(i+":"))games.add(key);
  games.sort((a,b)->prefs.getString(a,"").compareToIgnoreCase(prefs.getString(b,"")));
  if(!browsing){
   String recent=prefs.getString("recent."+i,"");
   boolean known=games.contains(recent);
   TextView last=label("ÚLTIMO JOGADO",12,Identity.ink[i]);last.setLetterSpacing(.14f);add(last);
   if(known)libraryItem(recent,prefs.getString(recent,"").split(":",2)[1],i,true);
   else card("Escolher jogo",games.isEmpty()?"Vincule uma pasta ou abra um arquivo":"Abrir coleção   ›",v->browse(i));
   TextView lib=label("BIBLIOTECA",12,Identity.ink[i]);lib.setLetterSpacing(.14f);add(lib);
   consolePair(i,"Carregar jogo",games.size()+" na coleção",()->browse(i),"Abrir arquivo",formats[i],()->choose(i));
   if(folder==null)card("Vincular pasta de jogos","A coleção entra sozinha e atualiza",v->directory(70+i));
   else consolePair(i,"Diretório de jogos",folderName(Folders.game(i)),()->directory(70+i),"Atualizar pasta","Procurar novos jogos",()->{msg("Lendo pasta…");refresh(70+i);});
   TextView adj=label("AJUSTES",12,Identity.ink[i]);adj.setLetterSpacing(.14f);add(adj);
   add(label(Lang.t("Motor da Arena")+"   /   "+Engines.label(this,i),14,SOFT));
   if(i==10)add(label(Lang.t("Um Atari só: 2600, 5200, 7800, 800/XL/XE, Lynx, Jaguar e ST. O app reconhece a máquina pelo arquivo. Lynx pede lynxboot.img; as outras rodam com sistema livre embutido."),13,SOFT));
   if(i==7)add(label(Lang.t("BIOS do seu PS2 obrigatória (SCPH*.BIN de 4 MiB) em Selecionar BIOS. Vulkan é o padrão; OpenGL ES é a alternativa em Gráficos. Memory cards ficam guardados no aparelho."),13,SOFT));
   if(i==8)add(label(Lang.t("Mega CD: cue/chd/iso com BIOS do seu Sega CD (bios_CD_U/E/J.bin) em Selecionar BIOS. 32X ainda não tem motor aberto vendável — não fingimos suporte."),13,SOFT));
   if(i==12)add(label(Lang.t("BIOS real opcional (dc_boot.bin) em Selecionar BIOS desliga o HLE. Sem ela, o motor usa HLE."),13,SOFT));
   if(i==13)add(label(Lang.t("Vulkan padrão, resolução 2× e cache de shader guardado. Jogo descriptografado (3ds/cci/cxi); CIA não abre direto — converta pra CCI. Sysdata opcional em Selecionar BIOS."),13,SOFT));
   if(i==14)add(label(Lang.t("Motor atual com JIT e DSi automático. BIOS/firmware do seu DS/DSi são opcionais em Selecionar BIOS (DSi exige os dumps)."),13,SOFT));
   if(i==15)add(label(Lang.t("Conjunto atual 0.289 em ZIP/7Z com o nome curto original. Pai, BIOS, samples e CHD na mesma pasta entram juntos. Conjunto antigo (0.139) não abre."),13,SOFT));
   if(Identity.hasBios(i))card("Selecionar BIOS",biosDetail(i),v->biosMenu(i));
   {
   if(Performance.gc(i))card("Perfis de compatibilidade",prefs.getBoolean("mmjr."+i,false)?"Ativos   •   Correções por jogo":"Desativados   •   Vídeo e CPU por jogo",v->openModule(i,"Perfis de compatibilidade"));
   consolePair(i,"Controles","Toque e gamepad",()->openModule(i,"Controles"),"Gráficos",Performance.gc(i)?"Filtros e shaders":"Filtros de tela",()->openModule(i,"Gráficos"));
   consolePair(i,"Áudio","Motor e latência",()->openModule(i,"Áudio"),"Sistema","Processamento do console",()->openModule(i,"Sistema"));
   consolePair(i,"Interface","Indicadores da partida",()->openModule(i,"Interface"),"Capas","Buscar e gerenciar",()->openModule(i,"Capas dos jogos"));
   }
   if(Performance.gc(i))consolePair(i,"Pastas e arquivos","Busca em subpastas",()->openModule(i,"Pastas e arquivos"),"Avançado","Quadros e profundidade",()->openModule(i,"Avançado"));
   else card("Pastas e arquivos","Busca em subpastas",v->openModule(i,"Pastas e arquivos"));
   return;
  }
  card("‹  Menu do console",consoles[i],v->systemMenu(i));
  if(games.isEmpty()){card("Escolher diretório de jogos",formats[i],v->directory(70+i));card("Abrir arquivo",formats[i],v->choose(i));}
  add(label( "JOGOS    /    "+games.size(),14,Identity.ink[i]));
  if(!games.isEmpty())card("Buscar capas ausentes",Covers.active.contains(i)?"Buscando…":prefs.getString("lastArt."+i,"Consultar o catálogo agora"),v->Covers.fetch(this,i,true));
  Shelf.render(this,i,games);
 }
 void section(String name,int target){
  LinearLayout row=box(true);row.setGravity(Gravity.CENTER_VERTICAL);TextView title=label(name,21,WHITE);
  row.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  TextView more=label("Ver todos",14,BLUE);more.setMinHeight(dp(48));more.setMinWidth(dp(48));more.setGravity(17);
  more.setOnClickListener(v->show(target));ArenaUI.pressable(more);row.addView(more);add(row);
 }
 void tiles(int first){
  LinearLayout row=box(true);
  String[] titles={"Xadrez","Dominó","Sinuca","SNES","Mega Drive","Master System","Damas","Puzzle Block","Sweet Blast","Space Attack","Snake Attack"};
  for(int i=first;i<first+(first==6?2:3);i++){
   final int index=first==9?i-1:i;LinearLayout tile=box(false);
   if(first==3&&systems==null)systems=atlas("systems");
   Bitmap sheet=first==3?systems:art;
   int w=sheet.getWidth()/3,h=sheet.getHeight()/(first==9?1:3),x=(first==9&&i==10?2:i%3)*w,y=first==9?0:i/3*h;
   int cell=new int[]{0,2,3,0,0,0,1,4,5,6,7}[index];
   h=sheet.getHeight()/3;x=cell%3*w;y=cell/3*h;
   if(first==3){w=sheet.getWidth()/2;h=sheet.getHeight()/2;x=(i-3)%2*w;y=(i-3)/2*h;}
   tile.addView(new Picture(sheet,new Rect(x+6,y+6,x+w-6,y+h-6),titles[index]),-1,-2);
   TextView title=label(titles[index],first==3?12:14,WHITE);title.setTypeface(ArenaUI.font(this));title.setGravity(17);title.setPadding(0,dp(8),0,dp(8));tile.addView(title);
   tile.setOnClickListener(v->{
    if(first==3)systemMenu(new int[]{0,8,9}[index-3]);
    else launch(titles[index]);
   });
   ArenaUI.pressable(tile);tile.setContentDescription(titles[index]);
   LinearLayout.LayoutParams spec=new LinearLayout.LayoutParams(0,-2,1);spec.setMargins(dp(4),0,dp(4),dp(8));row.addView(tile,spec);
  }add(row);
 }
 public void onCreate(Bundle b){
  super.onCreate(b);Lang.init(this);brand=atlas("brand");art=atlas("arena_series");prefs=getSharedPreferences("arena",0);
  root=box(false);root.setBackgroundColor(BG);setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
  if(Build.VERSION.SDK_INT<35)getWindow().getDecorView().setSystemUiVisibility(1792);
  if(b!=null)pick=b.getInt("pick");
  if(b!=null){selected=b.getInt("selected",-1);browsing=b.getBoolean("browsing");}
  show(b==null?0:b.getInt("page"));
  if(b==null)addContentView(new Opening(this),new ViewGroup.LayoutParams(-1,-1));
  if(b==null&&prefs.contains(Folders.ROOT))index(60,Uri.parse(prefs.getString(Folders.ROOT,"")),true);
  if(b==null)for(int j=0;j<consoles.length;j++){String path=prefs.getString(Folders.game(j),null);if(path!=null)index(70+j,Uri.parse(path),true);}
 }
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putBoolean("browsing",browsing);b.putInt("selected",selected);b.putInt("pick",pick);b.putInt("page",page);}
 void show(int n){
  arcade=null;table=null;if(board!=null)board.pause();board=null;page=n;root.removeAllViews();
  ScrollView sc=new ScrollView(this);list=box(false);list.setPadding(dp(16),dp(8),dp(16),dp(24));sc.addView(list);sc.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{int pad=Math.max(dp(16),(r-l-dp(540))/2);if(list.getPaddingLeft()!=pad)list.setPadding(pad,dp(8),pad,dp(24));});
  root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
  header();
  if(n==0||n==1){
   int unit=art.getWidth()/3;
   Picture banner=new Picture(art,new Rect(unit+6,unit+6,unit*2-6,unit*2-6),"Jogar Puzzle Block"){
    {ratio=.45f;}
    protected void onDraw(Canvas c){
     float w=getWidth(),h=getHeight();
     Path clip=new Path();clip.addRoundRect(new RectF(0,0,w,h),dp(16),dp(16),Path.Direction.CW);c.clipPath(clip);
     c.drawColor(0xff071b3b);
     c.drawBitmap(img,region,new RectF(w-h*1.35f,-.18f*h,w,1.17f*h),brush);
     brush.setShader(new LinearGradient(w*.37f,0,w*.72f,0,0xff071b3b,0x00071b3b,Shader.TileMode.CLAMP));
     c.drawRect(0,0,w,h,brush);brush.setShader(null);
     brush.setTypeface(ArenaUI.font(Main.this));brush.setTextSize(w*.031f);brush.setColor(0xff66d9ff);
     c.drawText("MARKYS   /   ARENA",w*.055f,h*.21f,brush);
     brush.setTextSize(w*.086f);brush.setColor(WHITE);
     c.drawText("Puzzle",w*.05f,h*.46f,brush);c.drawText("Block",w*.05f,h*.66f,brush);
     brush.setColor(BLUE);c.drawRoundRect(w*.05f,h*.74f,w*.37f,h*.93f,h*.07f,h*.07f,brush);
     brush.setTextSize(w*.038f);brush.setColor(WHITE);
     String play=Lang.t("Jogar");c.drawText(play,w*.05f+(w*.32f-brush.measureText(play))/2f,h*.865f,brush);
    }
   };
   banner.setOnClickListener(v->launch(games[5]));ArenaUI.pressable(banner);add(banner);
   TextView score=label("OFFLINE     /     Recorde   "+getSharedPreferences("records",0).getInt("blocks",0),12,SOFT);score.setGravity(17);add(score);
   if(n==0){
    favoritesSection(3);
    recents();
    section("Clássicos",1);tiles(0);
    section("Consoles",2);tiles(3);
    add(label("8 clássicos   •   19 plataformas",13,SOFT));
   }else{
    add(label("Jogar offline",21,WHITE));tiles(0);tiles(6);tiles(9);
   }
  }else if(n==2){
   if(systems==null)systems=atlas("systems");
   if(finalpads==null)finalpads=atlas("finalpads");
   add(label("Consoles",30,WHITE));
   add(label("Cartuchos",13,BLUE));
   systemRow(0,0);systemRow(8,1);systemRow(9,2);systemRow(10,3);systemRow(1,8);
   if(next==null)next=atlas("next");
   add(label("Arcade, portátil e 3D",19,WHITE));
   systemRow(5,4);systemRow(2,5);systemRow(11,7);systemRow(6,6);
   add(label("Arena 3D",19,WHITE));
   add(label("Experimental   •   OpenGL ES  /  Vulkan",13,SOFT));
   systemRow(3,9);systemRow(4,10);systemRow(7,11);
   add(label("Mais plataformas",19,WHITE));
   for(int j=12;j<consoles.length;j++){
    final int platform=j;
    LinearLayout row=signature(j);row.setBackground(fill(Identity.tint(j,22),PANEL));
    row.setOnClickListener(v->systemMenu(platform));add(row);
   }
   card("Créditos e licenças","Componentes de código aberto",v->credits());
  }else{
   collection(selected);
  }
  LinearLayout nav=box(true);nav.setBackgroundColor(PANEL);nav.setPadding(dp(8),dp(4),dp(8),dp(4));root.addView(nav,-1,-2);
  for(int i=0;i<4;i++){
   final int id=i;int color=n==i?BLUE:SOFT;
   LinearLayout item=box(false);item.setGravity(17);
   if(n==i){GradientDrawable pill=fill(0xff0d2c52,0xff0a2142);pill.setCornerRadius(dp(12));item.setBackground(pill);}
   item.addView(new Symbol(i,color),dp(26),dp(26));
   TextView t=label(tabs[i],12,color);t.setPadding(0,dp(4),0,0);t.setGravity(17);item.addView(t);
   item.setOnClickListener(v->{selected=-1;show(id);});item.setSelected(i==n);
   ArenaUI.pressable(item);item.setContentDescription(tabs[i]+(n==i?", selecionado":""));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(64),1);lp.setMargins(dp(4),0,dp(4),0);nav.addView(item,lp);
  }
 }
 Set<String> files(){return GameFiles.select(prefs.getAll());}
 java.io.File bios(){return new java.io.File(getFilesDir(),"platform-11/neogeo.zip");}
 java.io.File biosNamed(String name){return new java.io.File(getFilesDir(),"platform-11/"+name);}
 boolean neoBios(String name){
  String ext=Disc.ext(name);
  if(ext.equals("cue")||ext.equals("chd"))return biosNamed("neocdz.zip").exists()||biosNamed("neocd.zip").exists();
  return bios().exists()||biosNamed("aes.zip").exists();
 }
 java.io.File psBios(){return new java.io.File(getFilesDir(),"platform-5/SCPH1001.BIN");}
 java.io.File ps2BiosDir(){return new java.io.File(getFilesDir(),"platform-7/pcsx2/bios");}
 java.util.List<String> ps2BiosFiles(){java.util.List<String> out=new ArrayList<>();java.io.File[] f=ps2BiosDir().listFiles();if(f!=null)for(java.io.File x:f)if(x.isFile()&&x.length()==4194304)out.add(x.getName());java.util.Collections.sort(out);return out;}
 boolean ps2Ready(){return !ps2BiosFiles().isEmpty();}
 java.io.File atariBios(String name){return new java.io.File(getFilesDir(),"platform-10/"+name);}
 String biosDetail(int id){
  if(id==10){
   java.util.List<String> linked=new ArrayList<>();
   for(String n:Atari.biosFiles)if(atariBios(n).exists())linked.add(n);
   return linked.isEmpty()?"lynxboot.img (Lynx) · outras opcionais   •   Necessária só no Lynx":String.join(", ",linked)+"   •   Vinculada";
  }
  if(id==11){
   java.util.List<String> linked=new ArrayList<>();
   for(String n:new String[]{"neogeo.zip","aes.zip","neocd.zip","neocdz.zip"})if(biosNamed(n).exists())linked.add(n);
   return linked.isEmpty()?"neogeo.zip / aes.zip / neocd.zip / neocdz.zip   •   Necessária":String.join(", ",linked)+"   •   Vinculada";
  }
  if(id==7){java.util.List<String> linked=ps2BiosFiles();return linked.isEmpty()?"SCPH*.BIN de 4 MiB   •   Necessária":String.join(", ",linked)+"   •   Vinculada";}
  if(id==5){java.util.List<String> linked=new ArrayList<>();java.io.File[] f=new java.io.File(getFilesDir(),"platform-5").listFiles();if(f!=null)for(java.io.File x:f)if(x.getName().toLowerCase(Locale.ROOT).matches("scph[0-9]{4}\\.bin"))linked.add(x.getName());return linked.isEmpty()?"SCPH*.BIN de qualquer região   •   Opcional (HLE sem ela)":String.join(", ",linked)+"   •   Vinculada";}
  String[] names=id==8?new String[]{"bios_CD_U.bin","bios_CD_E.bin","bios_CD_J.bin"}:id==9?new String[]{"bios.sms","bios.gg"}:id==12?new String[]{"dc_boot.bin","dc_flash.bin"}:id==13?new String[]{"aes_keys.txt","seeddb.bin","shared_font.bin"}:new String[]{"bios7.bin","bios9.bin","firmware.bin","dsi_bios7.bin","dsi_bios9.bin","dsi_firmware.bin","dsi_nand.bin"};
  java.util.List<String> linked=new ArrayList<>();for(String n:names)if(new java.io.File(getFilesDir(),"platform-"+id+"/"+n).exists())linked.add(n);
  String want=id==8?"bios_CD_U/E/J.bin   •   Necessária no Mega CD":id==9?"bios.sms / bios.gg   •   Opcional":id==12?"dc_boot.bin   •   Opcional (desliga o HLE)":id==13?"aes_keys.txt / seeddb.bin / shared_font.bin   •   Opcional":"bios7/bios9/firmware (DSi: dsi_*)   •   Opcional";
  return linked.isEmpty()?want:String.join(", ",linked)+"   •   Vinculada";
 }
 void biosMenu(int id){
  if(!Identity.hasBios(id))return;
  int request=biosCodeFor(id);
  String key=Identity.biosKey(id);
  ArrayList<String> actions=new ArrayList<>();
  actions.add("Escolher arquivo");actions.add("Escolher pasta de BIOS");
  if(prefs.contains(key))actions.add("Pesquisar em "+folderName(key));
  new AlertDialog.Builder(this).setTitle(consoles[id]+"   /   BIOS")
   .setItems(actions.toArray(new String[0]),(d,choice)->{
    if(choice==0)startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),id==5?12:id==10?13:id==7?14:id==11?11:20+id);
    else if(choice==1)directory(request);else refresh(request);
   }).setNegativeButton(Lang.t("Voltar"),null).show();
 }
 void installBios(Uri uri,int biosId){boolean ps=biosId==5;
  Nes.worker.execute(()->{
   String picked=null;
   if(!ps)try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
    if(c!=null&&c.moveToFirst())picked=c.getString(0);
   }catch(RuntimeException ignored){}
   String biosName=picked!=null&&Identity.accepts(biosId,picked)?(biosId==10?Atari.canonicalBios(picked):biosId==7?picked.replaceAll("[^A-Za-z0-9._-]","_"):picked.toLowerCase(Locale.ROOT)):"neogeo.zip";
   if(ps&&picked!=null&&Identity.accepts(5,picked))biosName=picked.toUpperCase(Locale.ROOT).replace(".ZIP",".BIN");
   if(biosId==7)ps2BiosDir().mkdirs();
   new java.io.File(getFilesDir(),"platform-"+biosId).mkdirs();
   android.util.AtomicFile dest=new android.util.AtomicFile(biosId==7?new java.io.File(ps2BiosDir(),biosName):new java.io.File(getFilesDir(),"platform-"+biosId+"/"+biosName));

   try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
    if(biosId==10&&!Atari.biosName(biosName))throw new java.io.IOException("BIOS Atari não reconhecida");
    if(in==null)throw new java.io.IOException();
    java.io.ByteArrayOutputStream raw=new java.io.ByteArrayOutputStream();byte[] block=new byte[16384];int count,total=0;
    while((count=in.read(block))!=-1){
     total+=count;if(total>16*Disc.MB)throw new java.io.IOException();
     raw.write(block,0,count);
    }
    Bios.Writer save=data->{
     java.io.FileOutputStream out=dest.startWrite();
     try{out.write(data);dest.finishWrite(out);}
     catch(java.io.IOException|RuntimeException err){dest.failWrite(out);throw err;}
    };
    if(ps)save.save(Bios.ps1(raw.toByteArray()));else if(biosId==11)Bios.installNamed(biosName,raw.toByteArray(),save);else if(biosId==7){if(!Identity.accepts(7,biosName))throw new java.io.IOException("nome");save.save(Bios.ps2(raw.toByteArray()));}else save.save(raw.toByteArray());
    runOnUiThread(()->{if(isDestroyed())return;int id=biosId;msg("BIOS vinculada ao "+consoles[id]);if(selected==id&&page==3&&arcade==null&&table==null&&board==null)systemMenu(id);});
   }catch(Exception ex){

    runOnUiThread(()->msg(ps?"Verifique a BIOS do PS1: SCPH*.BIN de 512 KiB, qualquer região.":biosId==7?"Verifique a BIOS do PS2: arquivo SCPH*.BIN ou *BIOS*.BIN de 4 MiB, dump do seu console.":biosId==10?"Verifique a BIOS Atari: lynxboot.img, 5200.rom, ATARIXL.ROM, 7800 BIOS (U).rom, jagboot.rom ou tos.img.":"Verifique a BIOS do Neo Geo (até 16 MB): neogeo.zip (MVS), aes.zip (AES), neocd.zip/neocdz.zip (CD), com as ROMs na raiz do ZIP."));
   }
  });
 }
 final String[] tuning={
  "Região automática · Super FX a 100% · Sem corte de bordas.",
  "Região automática · Limite original de sprites · Redução de estalos DMC.",
  "GLideN64 + RSP paralelo · Dynarec · OpenGL ES.",
  "OpenGL ES padrão (Vulkan alternativo) · Ubershader assíncrono · Resolução 1×–3×.",
  "OpenGL ES padrão (Vulkan alternativo) · Mira IR no toque (Remote) · Agitar no botão · Resolução 1×–3×.",
  "Região e BIOS automáticas · Dithering ativo · Áudio gaussiano · Sem pular quadros.",
  "Vulkan padrão → OpenGL ES → software · Resolução 2× · JIT · Sem pular quadros.",
  "BIOS obrigatória · Vulkan padrão (OpenGL ES alternativo) · Resolução interna 1×–4× · Memory cards no aparelho.",
  "Cartucho e Mega CD (cue/chd/iso, BIOS do seu Sega CD) · 32X sem motor aberto vendável.",
  "Master System, Game Gear e SG-1000 pela extensão · FM automático · Bootrom opcional.",
  "2600/5200/7800/800/Lynx/Jaguar/ST num Atari só · máquina detectada pelo arquivo · Lynx pede lynxboot.img.",
  "MVS, AES e CD · Região automática · Imagem 4∶3 · Requer BIOS própria (neogeo/aes/neocd/neocdz.zip).",
  "BIOS real opcional desliga o HLE · Resolução 1280×960 · VMU por jogo.",
  "Azahar · Vulkan padrão · Resolução 2× · Cache de shader · SD virtual.",
  "melonDS DS · JIT · DSi automático · OpenGL 2× · Microfone no botão."
 };
 // Créditos alcançáveis pela interface: os motores internos (Dolphin cobre
 // GameCube e Wii), os avisos de dependências e de dados. Arquivos em
 // assets/notices.
 void credits(){
  String[] titles={Lang.t("Créditos gerais"),"bsnes-mercury","Nestopia","ParaLLEl N64","Dolphin","PCSX ReARMed","PPSSPP","ARMSX2 (GPL-3.0)","ClownMDEmu","Gearsystem","Stella 2014","Geolith","Flycast","Azahar (GPLv2)","melonDS DS (GPLv3)","MAME 0.289 (GPL)","mGBA (MPL)","Atari800 (GPLv2)","ProSystem (GPLv2)","Handy (zlib)","Virtual Jaguar (GPLv3)","hatariB (GPLv2)",Lang.t("Dependências MIT e BSD"),Lang.t("melonDS   •   avisos BSD e MIT"),Lang.t("Dados de capas e identificação"),Lang.t("Perfis e índices de jogos")};
  String[] files={"creditos.txt","0.txt","1.txt","2.txt","3.txt","4.txt","5.txt","6.txt","7.txt","8.txt","9.txt","10.txt","11.txt","12.txt","13.txt","14.txt","15.txt","16.txt","17.txt","18.txt","19.txt","20.txt","21.txt","22.txt","23.txt","24.txt"};
  AlertDialog list=new AlertDialog.Builder(this).setTitle(Lang.t("Créditos e licenças")).setItems(titles,(d,i)->{
   try(java.io.InputStream in=getAssets().open("notices/"+files[i]);java.util.Scanner scan=new java.util.Scanner(in,"UTF-8")){
    String text=scan.useDelimiter("\\A").next();
    AlertDialog page=new AlertDialog.Builder(this).setTitle(titles[i]).setMessage(text).setPositiveButton(Lang.t("Fechar"),null).create();
    page.show();brandDialog(page);
   }catch(Exception e){msg("Aviso indisponível.");}
  }).setNegativeButton(Lang.t("Voltar"),null).create();
  list.show();brandDialog(list);
 }
 // Diálogo na identidade da Arena: fundo noite Electric Blue, borda azul.
 void brandDialog(AlertDialog d){
  if(d.getWindow()!=null)d.getWindow().setBackgroundDrawable(ArenaUI.skin(this,0xff0d2138,0xff05080d,0xff2c5178,24));
 }
 void internal(int system,String key,String name){
  startActivity(new Intent(this,Nes.class).putExtra("name",name).putExtra("system",system).setData(Uri.parse(key)));
 }
 boolean canPlay(int id,String name){
  if(id==10){
   int machine=Atari.byName(name);
   if(machine==Atari.LYNX&&!atariBios("lynxboot.img").exists())return false;
   return Disc.supported(id,name);
  }
  if(id==8){String e=Disc.ext(name);if(e.equals("cue")||e.equals("chd")||e.equals("iso"))return Disc.supported(id,name)&&(new java.io.File(getFilesDir(),"platform-8/bios_CD_U.bin").exists()||new java.io.File(getFilesDir(),"platform-8/bios_CD_E.bin").exists()||new java.io.File(getFilesDir(),"platform-8/bios_CD_J.bin").exists());return Disc.supported(id,name);}
  if(id==11&&Disc.ext(name).equals("zip"))return false;
  if(id>=12)return Disc.supported(id,name);
  if(id==7)return Disc.supported(id,name)&&ps2Ready();
  if(id==6||Identity.gpu(id))return Disc.supported(id,name);
  if(id==11)return Disc.supported(id,name)&&neoBios(name);
  if(id==5||id==2)return Disc.supported(id,name);
  return id>=0&&id<consoles.length;
 }
 void entry(String key){
  String[] data=prefs.getString(key,"").split(":",2);
  int system=Integer.parseInt(data[0]);boolean playable=canPlay(system,data[1]);
  String detail=playable?(Identity.gpu(system)?tuning[system]+" Reserve espaço para a cópia temporária do disco.":"Use Salvar durante a partida e Carregar para retomar."):system==7?"Vincule a BIOS do seu PS2 (SCPH*.BIN de 4 MiB) em Consoles > PlayStation 2 > Selecionar BIOS. Sem BIOS o jogo não abre.":system==11&&Disc.ext(data[1]).equals("zip")?"ZIP de romset abre pelo Arcade (conjunto atual). No Neo Geo, use cartucho .neo ou CD cue/chd com a BIOS vinculada.":system==11?"Vincule a BIOS do modo certo: neogeo.zip/aes.zip pro cartucho .neo, neocdz.zip pro CD (.cue/.chd). UniBIOS vai dentro do neogeo.zip como sp-s2.sp1.":system==8?"Mega CD pede a BIOS do seu Sega CD (bios_CD_U/E/J.bin) em Consoles > Mega Drive > Selecionar BIOS.":"Confira os formatos aceitos  •  "+formats[system];
  if(system>=12&&system<=15)detail=Engines.label(this,system)+"   •   "+Lang.t(new String[]{"Use CHD, CDI, GDI ou CUE.","Use 3DS/CCI/CXI/3DSX descriptografado. CIA não abre direto.","Toque na tela inferior para usar a caneta. DSi automático.","Use ZIP/7Z do conjunto atual (0.289) com o nome curto original. Pai, BIOS, samples e CHD na mesma pasta."}[system-12]);
  if(system==10){
   int machine=Atari.byName(data[1]);
   detail=machine>=0?Atari.machine[machine]+"   •   "+Atari.engine[machine]:"Atari   •   máquina detectada pelo arquivo";
   if(machine==Atari.LYNX&&!atariBios("lynxboot.img").exists())detail+="\n\nVincule a lynxboot.img em Consoles > Atari > Selecionar BIOS.";
  }
  if(system>=16)detail=Engines.label(this,system)+"   •   "+Lang.t(new String[]{"Use cartucho GBA. Save do jogo e relógio guardados no aparelho.","Use cartucho GB. Save do jogo guardado no aparelho.","Use cartucho GBC ou GB compatível com cor. Save do jogo e relógio guardados no aparelho."}[system-16]);
  AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(consoles[system])
   .setMessage(data[1]+"\n\n"+detail)
   .setNegativeButton(Lang.t("Voltar"),null)
   .setNeutralButton(Lang.t("Remover"),(d,w)->new AlertDialog.Builder(this).setTitle("Remover vínculo?")
    .setMessage("O arquivo original e o estado salvo serão preservados.")
    .setNegativeButton(Lang.t("Cancelar"),null).setPositiveButton(Lang.t("Remover"),(dd,ww)->{
      try{getContentResolver().releasePersistableUriPermission(Uri.parse(key),1);}catch(SecurityException ignored){}
      prefs.edit().remove(key).remove("fav."+key).apply();show(3);
    }).show());
  LinearLayout settings=box(false);
  TextView fav=label(isFav(key)?"★  Favorito — toque pra desfavoritar":"☆  Favoritar este jogo",16,isFav(key)?0xffffc94d:BLUE);
  fav.setGravity(17);fav.setMinHeight(dp(52));ArenaUI.pressable(fav);
  fav.setOnClickListener(v->{boolean on=!isFav(key);prefs.edit().putBoolean("fav."+key,on).apply();
   fav.setText(Lang.t(on?"★  Favorito — toque pra desfavoritar":"☆  Favoritar este jogo"));fav.setTextColor(on?0xffffc94d:BLUE);});
  settings.addView(fav);dialog.setView(settings);
  if(Identity.gpu(system)){
   String pref="per."+system+"."+key;
   String[] modes=getPackageManager().hasSystemFeature("android.hardware.vulkan.version")?
     new String[]{"Padrão do console","GPU direta · 60 ms","OpenGL compatível · 160 ms","Vulkan experimental"}:
     new String[]{"Padrão do console","GPU direta · 60 ms","OpenGL compatível · 160 ms"};
   TextView choice=label("",15,BLUE);choice.setGravity(17);choice.setMinHeight(dp(58));
   Runnable sync=()->choice.setText("Perfil deste jogo    /    "+modes[Math.min(prefs.getInt(pref,0),modes.length-1)]);
   sync.run();choice.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Perfil deste jogo").setSingleChoiceItems(modes,prefs.getInt(pref,0),(d,n)->{
    prefs.edit().putInt(pref,n).apply();sync.run();d.dismiss();
   }).show());settings.addView(choice);
  }
  if(system==4){
   Switch nc=new Switch(this);nc.setPadding(dp(20),dp(12),dp(20),dp(12));
   nc.setChecked(prefs.getBoolean("wii."+key,false));
   nc.setText(nc.isChecked()?"Wii Remote + Nunchuk":"Wii Classic");
   nc.setOnCheckedChangeListener((v,on)->{nc.setText(on?"Wii Remote + Nunchuk":"Wii Classic");prefs.edit().putBoolean("wii."+key,on).apply();});
   settings.addView(nc);
  }
  if(playable)dialog.setPositiveButton(Lang.t("Jogar"),(d,w)->internal(system,key,data[1]));
  dialog.show();
 }
 void choose(int i){
  pick=i;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).addFlags(65),10);
 }
 void msg(String s){Toast.makeText(this,Lang.t(s),Toast.LENGTH_LONG).show();}
 protected void onActivityResult(int r,int code,Intent data){
  super.onActivityResult(r,code,data);
  if(r>=300&&r<305){
   if(code==RESULT_FIRST_USER){msg("Modo de compatibilidade");nativeLaunch(games[r-300]);}
   return;
  }
  if(r==60||(r>=61&&r<=69)||(r>=70&&r<70+consoles.length)){
   if(code==RESULT_OK&&data!=null&&data.getData()!=null){
    Uri uri=data.getData();
    try{getContentResolver().takePersistableUriPermission(uri,r==60?3:1);msg("Preparando pasta…");index(r,uri);}
    catch(SecurityException e){msg("Escolha uma pasta com acesso permitido.");}
   }
   return;
  }
  if(((r>=11&&r<=14)||(r>=28&&r<=34))&&code==RESULT_OK&&data!=null&&data.getData()!=null){installBios(data.getData(),r==12?5:r==13?10:r==14?7:r==11?11:r-20);return;}if(r!=10||code!=RESULT_OK||data==null||data.getData()==null)return;
  Uri u=data.getData();String key=u.toString();
  if(prefs.contains(key)){msg("Já está na biblioteca.");return;}
  try(Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
   if(c==null||!c.moveToFirst()){msg("Arquivo indisponível.");return;}
   String name=c.getString(0);int dot=name.lastIndexOf('.');
   if(dot<0||!Arrays.asList(formats[pick].split(" ")).contains(name.substring(dot+1).toLowerCase(Locale.ROOT))){msg("Extensão esperada: "+formats[pick]);return;}
   for(String exists:files())if(GameFiles.identity(prefs.getString(exists,"")).equals(GameFiles.identity(pick+":"+name))){msg(Lang.t("Já está na biblioteca."));return;}
   getContentResolver().takePersistableUriPermission(u,1);
   selected=pick;browsing=true;prefs.edit().putString(key,pick+":"+name).apply();Covers.fetch(this,pick,false);show(3);
  }catch(RuntimeException e){msg("Não foi possível vincular o arquivo.");}
 }
 Table table;
 void web(int index){startActivityForResult(new Intent(this,WebClassic.class).putExtra("game",index),300+index);}
 void launch(String name){
  int index=Arrays.asList(games).indexOf(name);
  if(index==2)ArenaUI.panel(this,"Damas","Escolha a mesa","Jogue contra a Arena ou divida o aparelho com outra pessoa.","Contra a CPU",()->web(2),"Dois jogadores",()->openTable(2));
  else if(index>=0&&index<=4)web(index);
  else nativeLaunch(name);
 }
 void nativeLaunch(String name){
  if(name.equals(games[0]))start();
  else if(name.equals(games[2]))openTable(1);
  else if(name.equals(games[5]))openTable(0);
  else openClassic(Arrays.asList(games).indexOf(name));
 }
 Arcade arcade;
 void matchBar(String title){
  LinearLayout strip=box(true);strip.setGravity(Gravity.CENTER_VERTICAL);strip.setBackground(fill(0xff071223,0xff103660));
  TextView back=label("‹",30,BLUE);back.setGravity(17);back.setOnClickListener(v->onBackPressed());
  ArenaUI.pressable(back);back.setContentDescription("Voltar");strip.addView(back,dp(48),-1);
  TextView name=label(title,17,WHITE);name.setTypeface(ArenaUI.font(this));name.setMaxLines(1);name.setAutoSizeTextTypeUniformWithConfiguration(14,24,1,android.util.TypedValue.COMPLEX_UNIT_SP);
  strip.addView(name,new LinearLayout.LayoutParams(0,-2,1));
  TextView badge=label("MARKYS   /   ARENA",10,0xff66d9ff);badge.setLetterSpacing(.12f);badge.setPadding(dp(8),0,dp(12),0);strip.addView(badge);
  root.addView(strip,-1,dp(54));
 }
 void openClassic(int id){
  root.removeAllViews();
  matchBar(games[id]);
  if(id==6||id==7){LinearLayout bar=(LinearLayout)root.getChildAt(0);bar.removeViewAt(2);TextView sound=label(prefs.getBoolean("sfx",true)?"SFX ON":"SFX OFF",13,BLUE);sound.setGravity(17);sound.setOnClickListener(v->{boolean on=!prefs.getBoolean("sfx",true);prefs.edit().putBoolean("sfx",on).apply();sound.setText(on?"SFX ON":"SFX OFF");});bar.addView(sound,dp(88),dp(48));}
  arcade=new Arcade(this,id);root.addView(arcade,new LinearLayout.LayoutParams(-1,0,1));
  TextView guide=label(arcade.game.help,13,SOFT);guide.setGravity(17);root.addView(guide,-1,-2);
  TextView restart=label("Nova partida",15,WHITE);restart.setGravity(17);ArenaUI.style(restart,true);
  restart.setOnClickListener(v->{arcade.pause();if(arcade.game.end.isEmpty())confirm(()->openClassic(id));else openClassic(id);});
  footer(restart);
 }
 void openTable(int mode){
  root.removeAllViews();
  matchBar(mode==0?"Puzzle Block":"Damas");
  TextView status=label("",16,WHITE);status.setGravity(17);root.addView(status,-1,-2);
  table=new Table(this,status,mode);root.addView(table,new LinearLayout.LayoutParams(-1,0,1));
  TextView help=label(mode==0?"Complete linhas ou colunas com cristais. Limpezas seguidas dão bônus.":"Toque na peça e depois no destino azul.",13,SOFT);
  help.setGravity(17);root.addView(help,-1,-2);
  TextView reset=label("Nova partida",15,WHITE);reset.setGravity(17);ArenaUI.style(reset,true);
  reset.setOnClickListener(v->{if(table.finished)openTable(mode);else confirm(()->openTable(mode));});
  footer(reset);
 }
 void footer(TextView v){
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.setMargins(dp(16),dp(8),dp(16),dp(16));root.addView(v,lp);
 }
 void confirm(Runnable action){
  ArenaUI.panel(this,"Partida em andamento","Encerrar partida?","O progresso desta rodada será perdido.","Continuar jogando",this::unpause,"Encerrar",action);
 }
 void unpause(){if(arcade!=null){arcade.paused=false;arcade.last=0;arcade.invalidate();}}
 void finished(String name,String outcome,String detail,Runnable replay){
  ArenaUI.result(this,name,outcome,detail,"Jogar novamente",replay,()->show(1));
 }
 void start(){
  root.removeAllViews();board=new Board();
  TextView top=label("‹   Voltar       /       Snake Attack",18,BLUE);top.setOnClickListener(v->show(page));root.addView(top,-1,dp(48));
  root.addView(board,new LinearLayout.LayoutParams(-1,0,1));
  TextView action=label("Toque para iniciar ou pausar  •  Deslize para virar",13,WHITE);action.setGravity(17);action.setOnClickListener(v->board.toggle());root.addView(action,-1,dp(54));
 }
 public void onBackPressed(){if(arcade!=null){arcade.pause();if(arcade.game.end.isEmpty())confirm(()->show(page));else show(page);return;}if(table!=null&&!table.finished){confirm(()->show(page));return;}if(table!=null||board!=null)show(page);else if(page==3&&selected>=0&&browsing)systemMenu(selected);else if(page==3&&selected>=0){selected=-1;show(3);}else if(page!=0)show(0);else super.onBackPressed();}
 protected void onPause(){if(arcade!=null)arcade.pause();if(board!=null)board.pause();super.onPause();}
 class Board extends View implements Runnable{
  Snake s=new Snake();boolean running;float x,y;
  Paint p=new Paint(1);
  Board(){super(Main.this);setBackgroundColor(BG);}
  void pause(){running=false;removeCallbacks(this);invalidate();}
  void toggle(){
   if(running){pause();return;}
   if(s.dead)s=new Snake();
   running=true;postDelayed(this,220);invalidate();
  }
  public void run(){
   if(!running)return;
   s.step();if(s.score()>prefs.getInt("best",0))prefs.edit().putInt("best",s.score()).apply();
   if(s.dead){pause();finished("Snake Attack","Fim de jogo",s.score()+" pontos",()->{s=new Snake();toggle();});}else postDelayed(this,Math.max(78,215-s.score()/2));invalidate();
  }
  boolean swiped;
  public boolean onTouchEvent(MotionEvent e){
   if(e.getAction()==0){x=e.getX();y=e.getY();swiped=false;}
   if(e.getAction()==2){
    float a=e.getX()-x,b=e.getY()-y;
    // Registra a curva no movimento (antes só no soltar o dedo) e re-arma
    // a origem, pra dupla curva rápida entrar na fila de 2 do Snake.
    if(Math.max(Math.abs(a),Math.abs(b))>=dp(12)){
     swiped=true;
     if(!s.dead){s.turn(Math.abs(a)>Math.abs(b)?(a>0?1:-1):(b>0?16:-16));if(!running)toggle();}
     x=e.getX();y=e.getY();
    }
   }
   if(e.getAction()==1&&!swiped)toggle();
   return true;
  }
  protected void onDraw(Canvas c){
   float w=getWidth()/2f,h=getHeight()/2f,u=Math.max(1,Math.min(w*2-dp(24),h*2-dp(52))/16);
   p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(16));p.setColor(WHITE);p.setTypeface(ArenaUI.font(Main.this));
   c.drawText("Pontos  "+s.score()+"     /     Recorde  "+prefs.getInt("best",0),w,h-8*u-dp(10),p);
   c.translate(w-8*u,h-8*u);
   for(int i=0;i<256;i++){
    float a=i%16*u,b=i/16*u;
    int segment=s.body.indexOf(i);p.setColor(segment==0?WHITE:segment>0?Color.rgb(0,Math.max(90,215-segment*8),255):PANEL);
    c.drawRoundRect(a+1,b+1,a+u-1,b+u-1,u*.2f,u*.2f,p);
    if(i==s.food&&!s.body.contains(i)){p.setColor(0xffff6a92);c.drawCircle(a+u/2,b+u/2,u*.35f,p);}
   }
   if(!running){
    p.setColor(0xed0a1626);c.drawRoundRect(u,6*u,15*u,10*u,dp(16),dp(16),p);
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(0xff2c5178);
    c.drawRoundRect(u,6*u,15*u,10*u,dp(16),dp(16),p);p.setStyle(Paint.Style.FILL);
    p.setColor(WHITE);p.setTextSize(Math.min(dp(19),u));
    c.drawText(s.dead?(s.body.size()==256?"Vitória!":"Fim de jogo")+" • Reiniciar":"Toque para jogar",8*u,8.3f*u,p);
   }
  }
 }
}
