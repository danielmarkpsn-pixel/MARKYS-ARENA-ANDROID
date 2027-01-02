(()=>{
const games=[
 ['Snake Attack','Faça curvas largas e deixe uma saída para a cauda. Deslize sobre a mesa ou toque nas setas.'],
 ['Xadrez Real','Toque em uma peça para ver os destinos. Antes de mover, confira se a casa está sob ataque.'],
 ['Damas Arena','Procure capturas em sequência. Avance com apoio de uma peça na diagonal de trás.'],
 ['Dominó','Observe os números das pontas. Quando puder escolher, preserve os valores que você tem em maior quantidade.'],
 ['Sinuca','Ajuste a mira, trave o taco e defina a força. Toque acima do centro da bola branca para dar efeito para frente.']
];
const id=Number(location.hash.slice(1)),[name,tip]=games[id];
const L=locale==='en'?1:locale==='es'?2:0;
const T=(pt,en,es)=>[pt,en,es][L];
document.body.dataset.game=id;
const bar=document.createElement('header');
bar.className='arena-rail';
bar.innerHTML='<img src="stadium.webp" width="38" height="38" alt=""><div><small>MARKYS <b>ARENA</b></small><strong>'+word(name)+'</strong></div><time>00:00</time><button class="sfx" aria-pressed="true">SFX</button><button aria-label="Dica de jogo" aria-expanded="false">?</button>';
const advice=document.createElement('aside');advice.className='arena-tip';advice.textContent=tip;advice.hidden=true;
const mission=document.createElement('section');mission.className='arena-mission';mission.setAttribute('aria-live','polite');
mission.innerHTML='<div class="m-goal"><small>'+T('META DA ARENA','ARENA GOAL','META DE ARENA')+'</small><span></span></div><div class="m-bar"><i></i></div><div class="m-count"></div>';
document.body.prepend(bar,advice,mission);
const button=bar.querySelector('button[aria-label="Dica de jogo"]');
function show(open){advice.hidden=!open;button.setAttribute('aria-expanded',String(open));}
button.onclick=()=>show(advice.hidden);
document.addEventListener('pointerdown',e=>{if(!bar.contains(e.target))show(false)});
let elapsed=0,previous=performance.now();
document.addEventListener('visibilitychange',()=>previous=performance.now());
setInterval(()=>{
 const now=performance.now();if(!document.hidden)elapsed+=now-previous;previous=now;
 const seconds=Math.floor(elapsed/1000);
 bar.querySelector('time').textContent=[Math.floor(seconds/60),seconds%60].map(n=>String(n).padStart(2,'0')).join(':');
},1000);

/* ---------- Conquistas (chave nova; recordes antigos intactos) ---------- */
const store=(()=>{try{return JSON.parse(localStorage.getItem('markys-classics-v2')||'{}')}catch(e){return{}}})();
function saveStore(){try{localStorage.setItem('markys-classics-v2',JSON.stringify(store))}catch(e){}}
store.wins=store.wins||{};store.tier=store.tier||0;

/* ---------- Som sintetizado (WebAudio): madeira, clack, spark, jingle ----------
   Respeita o SFX do app (?sfx= vindo da preferência nativa) e o botão SFX,
   que guarda a escolha do jogador nesta tela. */
let sfxOn=new URLSearchParams(location.search).get('sfx')!=='0';
try{const kept=localStorage.getItem('markys-classics-sfx');if(kept!==null)sfxOn=kept==='1';}catch(e){}
const sfxBtn=bar.querySelector('.sfx');
function paintSfx(){sfxBtn.setAttribute('aria-pressed',String(sfxOn));sfxBtn.textContent=sfxOn?'SFX ON':'SFX OFF';}
paintSfx();
let actx=null,master=null;
function audio(){
 if(!sfxOn)return null;
 if(!actx){
  const AC=window.AudioContext||window.webkitAudioContext;if(!AC)return null;
  actx=new AC();
  const comp=actx.createDynamicsCompressor();
  master=actx.createGain();master.gain.value=.5;
  master.connect(comp);comp.connect(actx.destination);
 }
 if(actx.state==='suspended')actx.resume();
 return actx;
}
function tone(freq,dur,type,vol,slide,delay){
 const ctx=audio();if(!ctx)return;
 const t0=ctx.currentTime+(delay||0),o=ctx.createOscillator(),g=ctx.createGain();
 o.type=type||'sine';o.frequency.setValueAtTime(freq,t0);
 if(slide)o.frequency.exponentialRampToValueAtTime(Math.max(30,slide),t0+dur);
 g.gain.setValueAtTime(0,t0);g.gain.linearRampToValueAtTime(vol||.3,t0+.008);
 g.gain.exponentialRampToValueAtTime(.0001,t0+dur);
 o.connect(g);g.connect(master);o.start(t0);o.stop(t0+dur+.02);
}
function noise(dur,vol,filterFreq,type,delay){
 const ctx=audio();if(!ctx)return;
 const t0=ctx.currentTime+(delay||0),len=Math.max(1,ctx.sampleRate*dur);
 const buf=ctx.createBuffer(1,len,ctx.sampleRate),data=buf.getChannelData(0);
 for(let i=0;i<len;i++)data[i]=(Math.random()*2-1)*(1-i/len);
 const src=ctx.createBufferSource();src.buffer=buf;
 const f=ctx.createBiquadFilter();f.type=type||'bandpass';f.frequency.value=filterFreq||1800;f.Q.value=1.1;
 const g=ctx.createGain();g.gain.setValueAtTime(vol||.3,t0);
 g.gain.exponentialRampToValueAtTime(.0001,t0+dur);
 src.connect(f);f.connect(g);g.connect(master);src.start(t0);
}
const sfx={
 tap(){tone(660,.07,'sine',.16,880)},
 select(){tone(520,.09,'triangle',.2,760)},
 move(){noise(.09,.5,900,'lowpass');tone(190,.12,'sine',.35,120)},
 capture(){noise(.08,.45,2400);tone(880,.16,'triangle',.28,1320);tone(1320,.2,'sine',.2,1760,.05)},
 error(){tone(160,.18,'sawtooth',.14,110)},
 eat(n){tone(520+Math.min(8,n||0)*60,.12,'triangle',.3,900+Math.min(8,n||0)*80)},
 clack(){noise(.05,.6,3400,'highpass');tone(2400,.05,'sine',.12,1800)},
 cue(){noise(.07,.55,1500);tone(320,.09,'sine',.25,210)},
 pocket(){noise(.12,.4,700,'lowpass');tone(740,.22,'triangle',.28,1180,.04)},
 spark(){[880,1174,1568].forEach((f,i)=>tone(f,.18,'sine',.22,null,i*.055))},
 win(){[523,659,784,1046].forEach((f,i)=>tone(f,.34,'triangle',.3,null,i*.11))},
 lose(){[392,330,262].forEach((f,i)=>tone(f,.32,'triangle',.24,null,i*.13))}
};
sfxBtn.onclick=()=>{sfxOn=!sfxOn;paintSfx();
 try{localStorage.setItem('markys-classics-sfx',sfxOn?'1':'0')}catch(e){}
 if(sfxOn)sfx.spark();};

/* ---------- Partículas (canvas único, só anima quando há faísca) ---------- */
const fx=document.createElement('canvas');fx.id='arena-fx';document.body.appendChild(fx);
const fctx=fx.getContext('2d');let parts=[],fxRunning=false;
const reduced=matchMedia('(prefers-reduced-motion: reduce)').matches;
function sizeFx(){fx.width=innerWidth;fx.height=innerHeight;}
sizeFx();addEventListener('resize',sizeFx);
function burst(x,y,color,count){
 if(reduced)return;
 for(let i=0;i<(count||22);i++){
  const a=Math.random()*Math.PI*2,v=1.4+Math.random()*3.6;
  parts.push({x,y,vx:Math.cos(a)*v,vy:Math.sin(a)*v-1.2,life:1,r:1.6+Math.random()*2.6,c:color});
 }
 if(!fxRunning){fxRunning=true;requestAnimationFrame(stepFx);}
}
function stepFx(){
 fctx.clearRect(0,0,fx.width,fx.height);
 parts=parts.filter(p=>p.life>0);
 for(const p of parts){
  p.x+=p.vx;p.y+=p.vy;p.vy+=.09;p.vx*=.985;p.life-=.022;
  fctx.globalAlpha=Math.max(0,p.life);fctx.fillStyle=p.c;
  fctx.beginPath();fctx.arc(p.x,p.y,p.r*p.life,0,Math.PI*2);fctx.fill();
 }
 fctx.globalAlpha=1;
 if(parts.length)requestAnimationFrame(stepFx);
 else{fxRunning=false;fctx.clearRect(0,0,fx.width,fx.height);}
}
function burstAt(el,color,count){
 if(!el)return;const r=el.getBoundingClientRect();
 burst(r.left+r.width/2,r.top+r.height/2,color,count);
}
window.arenaFx={burst,burstAt,sfx};

/* ---------- Missão / metas por jogo ---------- */
const goalEl=mission.querySelector('.m-goal span'),barEl=mission.querySelector('.m-bar i'),
 countEl=mission.querySelector('.m-count');
let lastKey='';
function setMission(goal,ratio,count,done){
 const key=goal+'|'+count+'|'+done;
 barEl.style.width=Math.round(Math.max(0,Math.min(1,ratio))*100)+'%';
 mission.classList.toggle('done',!!done);
 if(key===lastKey)return;lastKey=key;
 goalEl.textContent=goal;countEl.textContent=count;
}
function levelName(){
 const b=document.querySelector('.level-switch button[aria-pressed="true"]');
 return b?b.textContent.trim():'';
}
const tiers=[50,100,200,350,500,750,1000];
function refreshMission(){
 const status=document.querySelector('.hud-status')?.textContent.trim()||'';
 if(id===0){
  const score=parseInt((document.querySelector('.hud-score')?.textContent||'0').match(/\d+/)?.[0]||'0',10);
  const tier=tiers.find(t=>score<t)||tiers[tiers.length-1];
  const fase=1+Math.floor(score/50);
  setMission(T('Coma, cresça e suba de fase a cada 50 pts','Eat, grow and level up every 50 pts','Come, crece y sube de fase cada 50 pts'),
   score/tier,T('Fase ','Level ','Fase ')+fase+' • '+score+'/'+tier,score>=1000);
  const reached=tiers.filter(t=>score>=t).length;
  if(reached>store.tier){store.tier=reached;saveStore();sfx.spark();
   burstAt(document.querySelector('.snake-canvas'),'#66d9ff',30);
   mission.classList.remove('pulse');void mission.offsetWidth;mission.classList.add('pulse');}
  return;
 }
 if(id===1||id===2||id===4){
  const lvl=levelName(),wins=store.wins[id+':'+lvl]||0;
  let ratio=0,count='';
  if(id===1){
   const mine=document.querySelectorAll('.xad-captured.white span').length;
   ratio=mine/15;count=T('Capturas ','Captures ','Capturas ')+mine+'/15';
  }else if(id===2){
   const mine=document.querySelectorAll('.damas-piece.gold').length,
         cpu=document.querySelectorAll('.damas-piece.black').length;
   ratio=cpu?1-cpu/12:1;count=T('Peças ','Pieces ','Piezas ')+mine+'×'+cpu;
  }else{
   const left=document.querySelectorAll('.sin2-remaining i').length;
   const eight=/bola 8|8$/.test(document.querySelector('.sin2-remaining')?.getAttribute('aria-label')||'');
   ratio=eight?.92:Math.max(0,1-left/7);
   count=eight?T('Agora a bola 8','Now the 8 ball','Ahora la bola 8')
              :T('Restam ','Left ','Quedan ')+left;
  }
  setMission(T('Vença a CPU no ','Beat the CPU on ','Vence a la CPU en ')+lvl+
    (wins?' • '+wins+'× '+T('conquista','win','victoria'):''),
   ratio,count,/venceu|won|ganó/i.test(status)&&!/CPU/.test(status));
  return;
 }
 /* Dominó: placar da partida, meta da Arena 100 pts */
 const nums=(document.querySelector('.hud-score')?.textContent||'0×0').match(/\d+/g)||['0','0'];
 const you=+nums[0],cpu=+(nums[1]||0);
 setMission(T('Primeiro a 100 pts no placar','First to 100 pts on the scoreboard','Primero a 100 pts en el marcador'),
  you/100,you+' × '+cpu+' / 100',you>=100);
}

/* ---------- Feedback sonoro/visual ligado ao jogo real ---------- */
let lastStatus='',lastScore='',lastEvent='';
function watch(){
 const status=document.querySelector('.hud-status')?.textContent.trim()||'';
 const score=document.querySelector('.hud-score')?.textContent.trim()||'';
 const event=document.querySelector('.sinuca-event')?.textContent.trim()||'';
 if(score&&score!==lastScore){
  if(lastScore&&id===0){sfx.eat(parseInt(score,10)/10);burstAt(document.querySelector('.snake-canvas'),'#7dffce',14);}
  if(lastScore&&id===3)sfx.spark();
  lastScore=score;
 }
 if(event&&event!==lastEvent){
  lastEvent=event;
  if(/caçapa|encaça|pocket|tronera/i.test(event)){sfx.pocket();burstAt(document.querySelector('.sinuca-canvas'),'#66d9ff',26);}
  else if(/falta|foul|falta/i.test(event))sfx.error();
 }
 if(status&&status!==lastStatus){
  const prev=lastStatus;lastStatus=status;
  if(prev){
   if(/captura obrigatória|must capture/i.test(status))sfx.select();
   else if(/xeque|check|jaque/i.test(status)&&!/mate/i.test(status)){sfx.capture();burstAt(document.querySelector('.xad-board'),'#ff5068',18);}
   else if(/falta|foul/i.test(status))sfx.error();
   else if(/bola na mão|ball in hand/i.test(status))sfx.error();
   else if(/agora a bola 8|aim for 8/i.test(status))sfx.spark();
  }
 }
 refreshMission();
}
new MutationObserver(watch).observe(document.getElementById('root'),
 {subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['class','aria-pressed']});
watch();

document.addEventListener('pointerdown',e=>{
 const t=e.target;
 if(t.closest('.arena-rail,.arena-mission'))return;
 if(t.closest('.xad-cell,.damas-cell')){
  const cell=t.closest('.xad-cell,.damas-cell');
  if(cell.querySelector('.xad-ring,.damas-dot')){sfx.move();burstAt(cell,'#66d9ff',10);}
  else if(cell.querySelector('.xad-piece,.damas-piece'))sfx.select();
  else sfx.tap();
 }else if(t.closest('.dom2-tile.hand')){
  const tile=t.closest('.dom2-tile.hand');
  if(tile.classList.contains('playable'))sfx.clack();else sfx.error();
 }else if(t.closest('.sin2-shoot')){sfx.cue();}
 else if(t.closest('.sinuca-canvas')){sfx.tap();}
 else if(t.closest('.snake-pad button')){sfx.tap();}
 else if(t.closest('.level-switch button')){sfx.select();}
 else if(t.closest('button')){sfx.tap();}
},true);

/* ---------- Fim de partida / voltar (comportamento original) ---------- */
let ended=false;
const pause=()=>document.querySelector('.hud-btn[aria-label="Pausar"]')?.click();
const again=()=>document.querySelector('.dom2-actions .primary')||document.querySelector('.hud-btn[aria-label^="Nova partida"]');
function inspect(){
 const state=document.querySelector('.hud-status'),text=state?.textContent.trim()||'';
 const done=state?.classList.contains('winner')||id===0&&/Fim de jogo|Você venceu/i.test(text);
 if(!done){ended=false;return;}
 if(ended||!/(venceu|empate|fim de jogo)/i.test(text))return;
 ended=true;
 const result=/CPU venceu/i.test(text)?'Derrota':/empate/i.test(text)?'Empate':/venceu/i.test(text)?'Vitória':'Fim de jogo';
 if(result==='Vitória'){
  const key=id+':'+levelName();store.wins[key]=(store.wins[key]||0)+1;saveStore();
  sfx.win();burst(innerWidth/2,innerHeight/3,'#66d9ff',42);burst(innerWidth/2,innerHeight/3,'#7dffce',30);
 }else if(result==='Derrota')sfx.lose();
 refreshMission();
 const extra=document.querySelector('.hud-score')?.innerText||'';
 const detail=[text,extra].filter(Boolean).join('   •   ');
 if(confirm('result|'+result+'|'+detail))again()?.click();
 else document.title='arena-close';
}
new MutationObserver(inspect).observe(document.getElementById('root'),{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['class']});
inspect();
window.arenaBack=()=>{
 pause();
 if(confirm('quit'))document.title='arena-close';
};
document.addEventListener('click',e=>{
 const b=e.target.closest('.hud-btn');if(!b||!e.isTrusted)return;
 if(b.title==='Voltar ao catálogo'){e.stopImmediatePropagation();window.arenaBack();}
 else if(b.title.startsWith('Nova partida')){pause();if(!confirm('reset'))e.stopImmediatePropagation();}
},true);
if(locale!=='pt'){
 const tips=locale==='en'?['Swipe to turn. Leave room for the tail.','Tap a piece to reveal legal moves.','Look for consecutive captures.','Watch both ends and keep several options.','Lock the cue and adjust the power before shooting.']:['Desliza para girar y deja espacio para la cola.','Toca una pieza para ver sus movimientos.','Busca capturas consecutivas.','Observa los extremos y conserva opciones.','Fija el taco y ajusta la fuerza del tiro.'];
 document.querySelector('.arena-tip').textContent=tips[id];
}
})();
