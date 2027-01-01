const locale=new URLSearchParams(location.search).get('lang')||'pt';
document.documentElement.lang=locale;
const lex={
 'Fácil':['Easy','Fácil'],'Médio':['Medium','Medio'],'Difícil':['Hard','Difícil'],
 'Tacar':['Shoot','Tirar'],'Travar taco':['Lock cue','Fijar taco'],'Centro':['Center','Centro'],'mira':['aim','mira'],'Passar':['Pass','Pasar'],'Comprar':['Draw','Robar'],'Próxima rodada':['Next round','Otra ronda'],'Sua vez':['Your turn','Tu turno'],'Escolha a ponta':['Choose end','Elige lado'],'Compre do monte':['Draw a tile','Roba una ficha'],'Captura obrigatória':['Must capture','Captura obligatoria'],'Agora a bola 8':['Aim for 8','Bola 8'],'Taco travado':['Locked','Taco fijo'],'Bola na mão':['Ball in hand','Bola en mano'],'Vez da CPU':['CPU turn','Turno CPU'],'Xeque · sua vez':['Check','Jaque'],'Falta · sua vez':['Foul','Falta'],'Pausado':['Paused','Pausa'],'Pronto':['Ready','Listo'],
 'Damas Arena':['Checkers','Damas'],'Xadrez Real':['Royal Chess','Ajedrez Real'],'Sinuca':['Pool','Billar'],'Dominó':['Dominoes','Dominó']
};
window.word=s=>locale==='pt'?s:lex[s]?.[locale==='es'?1:0]||s;
