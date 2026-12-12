// AI 移植版。原版 Java：Carl与一名同伴手搓。
// Signed pieces: red positive, black negative; K A E H R C P = 1..7.
export const NAMES={1:'帅',2:'仕',3:'相',4:'马',5:'车',6:'炮',7:'兵','-1':'将','-2':'士','-3':'象','-4':'马','-5':'車','-6':'砲','-7':'卒'};
const HORSE=[[2,1],[2,-1],[-2,1],[-2,-1],[1,2],[1,-2],[-1,2],[-1,-2]];
const DIAG=[[1,1],[1,-1],[-1,1],[-1,-1]];
const STRAIGHT=[[1,0],[-1,0],[0,1],[0,-1]];
const inside=(r,c)=>r>=0&&r<10&&c>=0&&c<9;
export const row=i=>Math.floor(i/9),col=i=>i%9;
export function initialCells(){const a=new Int8Array(90),back=[5,4,3,2,1,2,3,4,5];for(let c=0;c<9;c++){a[c]=-back[c];a[81+c]=back[c];}for(let c=0;c<9;c+=2){a[27+c]=-7;a[54+c]=7;}a[19]=a[25]=-6;a[64]=a[70]=6;return a;}
export class Board {
 constructor(cells=initialCells(),turn=1){this.cells=Int8Array.from(cells);this.turn=turn;this.kings=[this.cells.indexOf(1),this.cells.indexOf(-1)];this.over=false;this.result='';this.records=[];this.history=[];this.last=null;}
 snapshot(){return {cells:Array.from(this.cells),turn:this.turn};}
 // Local movement only; complete legality is checked after a temporary move.
 pseudo(from,to){if(from===to||from<0||from>=90||to<0||to>=90)return false;const p=this.cells[from];if(!p)return false;const r=row(from),c=col(from),tr=row(to),tc=col(to),dr=tr-r,dc=tc-c,ar=Math.abs(dr),ac=Math.abs(dc),red=p>0;
 switch(Math.abs(p)){
 case 1:return tc>=3&&tc<=5&&(red?tr>=7:tr<=2)&&ar+ac===1;
 case 2:return tc>=3&&tc<=5&&(red?tr>=7:tr<=2)&&ar===1&&ac===1;
 case 3:return ar===2&&ac===2&&(red?tr>=5:tr<=4)&&this.cells[(r+dr/2)*9+c+dc/2]===0;
 case 4:if(!((ar===2&&ac===1)||(ar===1&&ac===2)))return false;return this.cells[(r+(ar===2?dr/2:0))*9+c+(ac===2?dc/2:0)]===0;
 case 5:case 6:{if(dr!==0&&dc!==0)return false;const step=dr===0?Math.sign(dc):Math.sign(dr)*9;let n=0;for(let i=from+step;i!==to;i+=step)if(this.cells[i])n++;return Math.abs(p)===5?n===0:n===(this.cells[to]?1:0);}
 case 7:return (dr===(red?-1:1)&&dc===0)||((red?r<=4:r>=5)&&dr===0&&ac===1);
 default:return false;}}
 inCheck(side=this.turn){const own=this.kings[side===1?0:1],other=this.kings[side===1?1:0];if(own<0||other<0)return true;
 if(col(own)===col(other)){let blocked=false;for(let i=Math.min(own,other)+9;i<Math.max(own,other);i+=9)if(this.cells[i]){blocked=true;break;}if(!blocked)return true;}
 for(let i=0;i<90;i++)if(this.cells[i]*side<0&&this.pseudo(i,own))return true;return false;}
 make(move){const [from,to]=move,p=this.cells[from],captured=this.cells[to],oldTurn=this.turn;this.cells[to]=p;this.cells[from]=0;if(Math.abs(p)===1)this.kings[p>0?0:1]=to;this.turn=-oldTurn;return {from,to,p,captured,oldTurn};}
 unmake(u){this.cells[u.from]=u.p;this.cells[u.to]=u.captured;if(Math.abs(u.p)===1)this.kings[u.p>0?0:1]=u.from;this.turn=u.oldTurn;}
 legalMoves(side=this.turn,firstOnly=false){if(this.over)return [];const moves=[];const add=(from,to)=>{const p=this.cells[from],target=this.cells[to];if(target*side>0||Math.abs(target)===1)return false;const u=this.make([from,to]),safe=!this.inCheck(side);this.unmake(u);if(safe)moves.push([from,to]);return safe&&firstOnly;};
 for(let from=0;from<90;from++){const p=this.cells[from];if(p*side<=0)continue;const type=Math.abs(p),r=row(from),c=col(from);
 if(type===5||type===6){for(const [dr,dc]of STRAIGHT){let screen=false;for(let tr=r+dr,tc=c+dc;inside(tr,tc);tr+=dr,tc+=dc){const to=tr*9+tc,target=this.cells[to];if(type===5){if(add(from,to))return moves;if(target)break;}else if(!screen){if(target)screen=true;else if(add(from,to))return moves;}else if(target){if(add(from,to))return moves;break;}}}}
 else {let deltas;if(type===1)deltas=STRAIGHT;else if(type===2)deltas=DIAG;else if(type===3)deltas=DIAG.map(([dr,dc])=>[dr*2,dc*2]);else if(type===4)deltas=HORSE;else deltas=p>0?(r<=4?[[-1,0],[0,1],[0,-1]]:[[-1,0]]):(r>=5?[[1,0],[0,1],[0,-1]]:[[1,0]]);
 for(const [dr,dc]of deltas){const tr=r+dr,tc=c+dc;if(inside(tr,tc)&&this.pseudo(from,tr*9+tc)&&add(from,tr*9+tc))return moves;}}
 }return moves;}
 save(){this.history.push({cells:this.cells.slice(),turn:this.turn,over:this.over,result:this.result,count:this.records.length,last:this.last});}
 play(move){if(!this.legalMoves().some(m=>m[0]===move[0]&&m[1]===move[1]))return false;this.save();const p=this.cells[move[0]],captured=this.cells[move[1]],text=notation(move,p);this.make(move);this.records.push({move:[...move],piece:p,captured,text});this.last=[...move];if(!this.legalMoves(this.turn,true).length){this.over=true;this.result=(this.turn===1?'黑方':'红方')+'获胜，对方'+(this.inCheck()?'被将死':'困毙');}return true;}
 end(draw=false,side=this.turn){if(this.over)return;this.save();this.over=true;this.result=draw?'双方同意和棋':(side===1?'黑方':'红方')+'获胜，对方认输';}
 undo(){const s=this.history.pop();if(!s)return false;this.cells=s.cells;this.turn=s.turn;this.kings=[this.cells.indexOf(1),this.cells.indexOf(-1)];this.over=s.over;this.result=s.result;this.records.length=s.count;this.last=s.last;return true;}
}
export function notation([from,to],p){const red=p>0,number=n=>red?'零一二三四五六七八九'[n]:String(n),file=c=>red?9-c:c+1,fr=row(from),tr=row(to);if(fr===tr)return NAMES[p]+number(file(col(from)))+'平'+number(file(col(to)));const forward=red?tr<fr:tr>fr,target=[2,3,4].includes(Math.abs(p))?file(col(to)):Math.abs(tr-fr);return NAMES[p]+number(file(col(from)))+(forward?'进':'退')+number(target);}
const VALUES=[0,10000,100,150,250,500,255,30];
export function evaluate(board){let score=0;for(let i=0;i<90;i++){const p=board.cells[i];if(!p)continue;const type=Math.abs(p);let v=VALUES[type];if(type===7){const progress=p>0?9-row(i):row(i);if(progress>=5){v+=20;if(progress>=7&&progress<=8)v+=10;if(col(i)>=3&&col(i)<=5)v+=5;}}
 if(type===4){const r=row(i),c=col(i);for(const[dr,dc]of HORSE){const tr=r+dr,tc=c+dc;if(inside(tr,tc)&&board.cells[tr*9+tc]*p<=0&&board.pseudo(i,tr*9+tc))v+=2;}}score+=(p>0?1:-1)*v;}return score;}
export function encode(board){const a=new Float64Array(1261);for(let i=0;i<90;i++){const p=board.cells[i];if(p)a[((p>0?0:7)+Math.abs(p)-1)*90+i]=1;}a[1260]=board.turn;return a;}
export function neuralScore(board,w){const h=new Float64Array(32);for(let j=0;j<32;j++)h[j]=w[40352+j]+board.turn*w[1260*32+j];for(let i=0;i<90;i++){const p=board.cells[i];if(!p)continue;const offset=(((p>0?0:7)+Math.abs(p)-1)*90+i)*32;for(let j=0;j<32;j++)h[j]+=w[offset+j];}let value=w[40416];for(let j=0;j<32;j++)value+=Math.tanh(h[j])*w[40384+j];return Math.max(-999999,Math.min(999999,value*1000));}
export function validPosition(cells,turn){return Array.isArray(cells)&&cells.length===90&&cells.every(p=>Number.isInteger(p)&&p>=-7&&p<=7)&&cells.filter(p=>p===1).length===1&&cells.filter(p=>p===-1).length===1&&(turn===1||turn===-1);}
