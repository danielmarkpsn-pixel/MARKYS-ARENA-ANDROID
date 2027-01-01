(()=>{
const games=[
 ['Snake Attack','Faça curvas largas e deixe uma saída para a cauda. Deslize sobre a mesa ou toque nas setas.'],
 ['Xadrez Real','Toque em uma peça para ver os destinos. Antes de mover, confira se a casa está sob ataque.'],
 ['Damas Arena','Procure capturas em sequência. Avance com apoio de uma peça na diagonal de trás.'],
 ['Dominó','Observe os números das pontas. Quando puder escolher, preserve os valores que você tem em maior quantidade.'],
 ['Sinuca','Ajuste a mira, trave o taco e defina a força. Toque acima do centro da bola branca para dar efeito para frente.']
];
const id=Number(location.hash.slice(1)),[name,tip]=games[id];
document.body.dataset.game=id;
const bar=document.createElement('header');
bar.className='arena-rail';
bar.innerHTML='<img src="stadium.webp" width="38" height="38" alt=""><div><small>MARKYS <b>ARENA</b></small><strong>'+word(name)+'</strong></div><time>00:00</time><button aria-label="Dica de jogo" aria-expanded="false">?</button>';
const advice=document.createElement('aside');advice.className='arena-tip';advice.textContent=tip;advice.hidden=true;
document.body.prepend(bar,advice);
const button=bar.querySelector('button');
function show(open){advice.hidden=!open;button.setAttribute('aria-expanded',String(open));}
button.onclick=()=>show(advice.hidden);
document.addEventListener('pointerdown',e=>{if(!bar.contains(e.target))show(false)});
let elapsed=0,previous=performance.now();
document.addEventListener('visibilitychange',()=>previous=performance.now());
setInterval(()=>{
 const now=performance.now();if(!document.hidden)elapsed+=now-previous;previous=now;
 const seconds=Math.floor(elapsed/1000);
 bar.querySelector('time').textContent=[Math.floor(seconds/60),seconds%60].map(n=>String(n).padStart(2,'0')).join(':');
},1000)
})();

(()=>{
 const id=Number(location.hash.slice(1));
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
})();
if(locale!=='pt'){
 const tips=locale==='en'?['Swipe to turn. Leave room for the tail.','Tap a piece to reveal legal moves.','Look for consecutive captures.','Watch both ends and keep several options.','Lock the cue and adjust the power before shooting.']:['Desliza para girar y deja espacio para la cola.','Toca una pieza para ver sus movimientos.','Busca capturas consecutivas.','Observa los extremos y conserva opciones.','Fija el taco y ajusta la fuerza del tiro.'];
 document.querySelector('.arena-tip').textContent=tips[Number(location.hash.slice(1))];
}
