// AI 移植：页面交互、独立棋局、Web Worker 生命周期及本地存储。
import {Board,NAMES,row,col} from './engine.mjs';
const $=id=>document.getElementById(id),svg=$('board');let board=new Board(),selected=-1,flipped=false,busy=false,paused=false,worker=null,requestId=0,timer=null;let mode='ai',level='hard';const KEY='carl-xiangqi-native-v1';
function notice(text){$('notice').textContent=text;}
function save(){try{localStorage.setItem(KEY,JSON.stringify({version:1,moves:board.records.map(r=>r.move),mode,level,flipped,ended:board.over?board.result:''}));}catch{/* Private browsing and storage limits must not prevent play. */}}
function restore(){try{const s=JSON.parse(localStorage.getItem(KEY)||'null');if(!s||s.version!==1||!Array.isArray(s.moves)||s.moves.length>500)return;const candidate=new Board();for(const m of s.moves){if(!Array.isArray(m)||m.length!==2||!m.every(Number.isInteger)||!candidate.play(m))return;}if(s.ended&&!candidate.over){if(s.ended==='双方同意和棋')candidate.end(true);else if(s.ended===((s.mode==='ai'||candidate.turn===1)?'黑方':'红方')+'获胜，对方认输')candidate.end(false,s.mode==='ai'?1:candidate.turn);else return;}board=candidate;mode=['ai','local'].includes(s.mode)?s.mode:'ai';level=['easy','hard','hell'].includes(s.level)?s.level:'hard';flipped=!!s.flipped;}catch{/* Ignore invalid or old saved games. */}}
function stopAI(){requestId++;if(timer)clearTimeout(timer);timer=null;if(worker)worker.terminate();worker=null;busy=false;paused=false;}
function requestAI(){if(mode!=='ai'||board.turn!==-1||board.over||busy||paused)return;if(!window.Worker){paused=true;notice('浏览器不支持后台 AI，请切换「双人同屏」继续。');render();return;}
 busy=true;selected=-1;render();const id=++requestId;
 if(!worker){worker=new Worker(new URL('./ai-worker.mjs',import.meta.url),{type:'module'});const activeWorker=worker;worker.onmessage=({data})=>{
  if(data.id!==requestId)return;if(timer)clearTimeout(timer);timer=null;busy=false;
  if(data.error){paused=true;notice(data.error+'。可更换难度或点击重新计算。');render();return;}
  if(!data.move||!board.play(data.move)){paused=true;notice('AI 没有返回可用走法，请重新计算。');render();return;}
  $('ai-info').textContent=level==='easy'?'本地随机走法':`本地搜索 ${data.depth} 层 · ${data.ms||0} ms · ${data.nodes.toLocaleString()} 个节点`;
  notice(board.over?board.result:(board.inCheck()?'将军！请先保护将帅。':''));save();render(true);
 };worker.onerror=()=>{if(worker!==activeWorker)return;stopAI();paused=true;notice('后台 AI 启动失败，请重试或切换双人同屏。');render();};}
 timer=setTimeout(()=>{if(id!==requestId)return;stopAI();paused=true;notice('AI 计算或模型加载超时，可更换难度后重试。');render();},8000);
 worker.postMessage({id,position:board.snapshot(),level,modelUrl:new URL('./model-v2.f32',import.meta.url).href});
}
function point(i){const r=flipped?9-row(i):row(i),c=flipped?8-col(i):col(i);return [54+c*54,54+r*54];}
function drawBoard(){let s='<defs><radialGradient id="piece-fill" cx="38%" cy="28%" r="80%"><stop offset="0" stop-color="#fff4d8"/><stop offset="1" stop-color="#ebd0a1"/></radialGradient></defs><rect x="22" y="22" width="496" height="550" rx="3" fill="none" stroke="#937148" stroke-width="1.2"/>';
 for(let r=0;r<10;r++)s+=`<path d="M54 ${54+r*54}H486" stroke="#896640" stroke-width="1.3"/>`;
 for(let c=0;c<9;c++){const x=54+c*54;s+=`<path d="M${x} 54V${c===0||c===8?540:270}${c===0||c===8?'':`M${x} 324V540`}" stroke="#896640" stroke-width="1.3"/>`;}
 s+='<path d="M216 54L324 162M324 54L216 162M216 432L324 540M324 432L216 540" stroke="#896640" stroke-width="1.3"/><g fill="#8b6844" font-family="serif" font-size="23" text-anchor="middle"><text x="162" y="305">楚 河</text><text x="378" y="305">汉 界</text></g>';
 if(board.last){for(const i of board.last){const[x,y]=point(i);s+=`<rect x="${x-25}" y="${y-25}" width="50" height="50" rx="8" fill="#89714413" stroke="#7c9275" stroke-width="1.5"/>`;}}
 const destinations=selected>=0?new Set(board.legalMoves().filter(m=>m[0]===selected).map(m=>m[1])):new Set();
 for(let i=0;i<90;i++){const p=board.cells[i],[x,y]=point(i),side=p>0?'红方':'黑方',label=p?side+NAMES[p]:'空位';s+=`<g class="square" role="button" tabindex="0" data-square="${i}" aria-label="${label}，第${row(i)+1}行第${col(i)+1}列${destinations.has(i)?'，可移动到此':''}" transform="translate(${x} ${y})"><circle class="hit" r="26" fill="transparent"/>`;
 if(p)s+=`<circle class="piece-body" r="23" fill="url(#piece-fill)" stroke="#805b37" stroke-width="1.5"/><circle r="19.2" fill="none" stroke="${p>0?'#a54135':'#5c5347'}" stroke-opacity=".38" stroke-width=".65"/><text text-anchor="middle" dy="9.5" fill="${p>0?'#a52d28':'#302c27'}" font-family="KaiTi,STKaiti,Kaiti SC,Noto Serif CJK SC,serif" font-size="29" pointer-events="none">${NAMES[p]}</text>`;
 if(i===selected)s+='<circle class="selected-ring" r="26"/>';
 if(destinations.has(i))s+=p?'<circle r="25.5" fill="none" stroke="#337666" stroke-width="3"/>':'<circle class="move-dot" r="6"/>';
 s+='</g>';}
 svg.innerHTML=s;svg.setAttribute('aria-label','中国象棋棋盘，'+(flipped?'黑方':'红方')+'在下');}
let lastRecords='';
function render(scroll=false){drawBoard();const checked=!board.over&&board.inCheck();$('turn').textContent=board.over?board.result:busy?'黑方 · AI 思考中':(board.turn===1?'红方行棋':'黑方行棋')+(checked?' · 将军':'');$('turn').style.color=board.over?'#533b27':board.turn===1?'#a52d28':'#302c27';$('thinking').hidden=!busy;$('thinking-label').textContent=level==='hell'?'神经网络在本地思考…':'AI 在本地思考…';$('retry').hidden=!paused;$('mode').value=mode;$('level').value=level;$('level').disabled=mode==='local';$('undo').disabled=!board.history.length;$('resign').disabled=board.over;$('draw').disabled=board.over;$('move-count').textContent=board.records.length+' 步';
 $('level-note').textContent={easy:'从合法走法中随机选择，轻松练习。',hard:'手工评分搭配两层搜索，在本机计算。',hell:'自己的神经网络评分，最多三层搜索。'}[level];
 const last=board.records.at(-1);$('last-move').textContent=last?(last.piece>0?'红方 ':'黑方 ')+last.text+(last.captured?' · 吃掉'+(last.captured>0?'红方':'黑方')+NAMES[last.captured]:''):'点击棋子查看可走位置';
 const signature=JSON.stringify(board.records);if(signature!==lastRecords){lastRecords=signature;const list=$('records');list.replaceChildren();if(!board.records.length){const li=document.createElement('li');li.className='empty-record';li.textContent='等待第一步棋…';list.append(li);}else board.records.forEach((r,index)=>{const li=document.createElement('li'),step=document.createElement('span'),side=document.createElement('span'),text=document.createElement('span');step.className='step';step.textContent=String(index+1).padStart(2,'0');side.className='side '+(r.piece>0?'red':'black');side.textContent=r.piece>0?'红':'黑';text.textContent=r.text;li.append(step,side,text);if(r.captured){const small=document.createElement('small');small.textContent='吃'+NAMES[r.captured];li.append(small);}list.append(li);});if(scroll)list.scrollTop=list.scrollHeight;}}
function clickSquare(index){if(board.over)return;if(mode==='ai'&&board.turn===-1){notice(busy?'AI 正在后台思考，仍可悔棋或切换难度。':'轮到 AI，请点击重新计算或切换难度。');return;}const p=board.cells[index];if(selected===index){selected=-1;render();return;}if(p*board.turn>0){selected=index;render();return;}if(selected>=0){if(board.play([selected,index])){selected=-1;notice(board.over?board.result:(board.inCheck()?'将军！请先保护将帅。':''));save();render(true);requestAI();}else notice('这一步不合法，请选择标记的落点。');}}
svg.addEventListener('click',e=>{const target=e.target.closest('[data-square]');if(target)clickSquare(Number(target.dataset.square));});svg.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){const target=e.target.closest('[data-square]');if(target){e.preventDefault();clickSquare(Number(target.dataset.square));}}});
$('mode').addEventListener('change',e=>{stopAI();mode=e.target.value;selected=-1;notice(mode==='local'?'双人同屏：红黑双方均由本机操作。':'人机对弈：你执红方。');save();render();requestAI();});
$('level').addEventListener('change',e=>{stopAI();level=e.target.value;$('ai-info').textContent='将在下一次走棋时使用所选难度。';notice('已切换难度。');save();render();requestAI();});
$('retry').addEventListener('click',()=>{stopAI();notice('');requestAI();});
$('undo').addEventListener('click',()=>{stopAI();const endAction=board.history.at(-1)?.count===board.records.length;board.undo();if(!endAction&&mode==='ai'&&board.turn===-1&&board.history.length)board.undo();selected=-1;notice('已悔棋。');save();render(true);requestAI();});
function confirmAction(title,text,action){const dialog=$('confirm-dialog');$('confirm-title').textContent=title;$('confirm-text').textContent=text;dialog.returnValue='';dialog.onclose=()=>{if(dialog.returnValue==='yes')action();};dialog.showModal();}
$('new-game').addEventListener('click',()=>{const reset=()=>{stopAI();board=new Board();selected=-1;notice('新的一局，红方先行。');$('ai-info').textContent='无需远程桌面，每一步即时响应。';save();render();};if(board.records.length&&!board.over)confirmAction('开始新的一局？','当前棋局会被清空。',reset);else reset();});
$('resign').addEventListener('click',()=>confirmAction('确认认输？',((mode==='ai'||board.turn===1)?'红方':'黑方')+'将认输，本局结束。',()=>{stopAI();board.end(false,mode==='ai'?1:board.turn);selected=-1;notice(board.result);save();render();}));
$('draw').addEventListener('click',()=>confirmAction('协议和棋？','双方同意后，本局以和棋结束。',()=>{stopAI();board.end(true);selected=-1;notice(board.result);save();render();}));
$('flip').addEventListener('click',()=>{flipped=!flipped;save();render();});
$('export').addEventListener('click',()=>{const text=['中国象棋 · 本地网页版','原版 Java 由Carl与一名同伴手搓，移植版由 AI 移植。','',...board.records.map((r,i)=>`${i+1}. ${r.piece>0?'红方':'黑方'} ${r.text}${r.captured?'（吃'+NAMES[r.captured]+'）':''}`),'',board.result||'对局进行中'].join('\n');const url=URL.createObjectURL(new Blob([text],{type:'text/plain;charset=utf-8'})),a=document.createElement('a');a.href=url;a.download='象棋棋谱.txt';a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);});
window.addEventListener('pagehide',()=>{save();stopAI();});window.addEventListener('pageshow',e=>{if(e.persisted){render();requestAI();}});restore();render();requestAI();
