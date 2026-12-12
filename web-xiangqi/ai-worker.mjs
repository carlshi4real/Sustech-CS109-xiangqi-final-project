// AI 移植：后台搜索与神经网络推理；绝不在页面主线程运行搜索。
import {Board,evaluate,neuralScore,validPosition} from './engine.mjs';
let weights=null;
const ABORT=Symbol('deadline');
export function chooseMove(position,level='hard',model=null,budget=level==='hell'?900:400){
 const b=new Board(position.cells,position.turn);const root=b.legalMoves();if(!root.length)return {move:null,depth:0,nodes:0};
 if(level==='easy')return {move:root[Math.floor(Math.random()*root.length)],depth:0,nodes:0};
 const started=performance.now(),deadline=started+budget;let nodes=0,completed=0,best=root[0];
 const material=[0,10000,100,150,250,500,255,30];
 const order=moves=>moves.sort((a,c)=>(material[Math.abs(b.cells[c[1]])]*10-material[Math.abs(b.cells[c[0]])])-(material[Math.abs(b.cells[a[1]])]*10-material[Math.abs(b.cells[a[0]])]));
 const score=()=>level==='hell'&&model?neuralScore(b,model):evaluate(b);
 function search(depth,alpha,beta,ply){nodes++;if((nodes&63)===0&&performance.now()>deadline)throw ABORT;const moves=b.legalMoves();if(!moves.length)return b.turn===1?-1000000+ply:1000000-ply;if(depth===0)return score();const red=b.turn===1;let value=red?-Infinity:Infinity;
 for(const m of order(moves)){const u=b.make(m);let v;try{v=search(depth-1,alpha,beta,ply+1);}finally{b.unmake(u);}if(red){value=Math.max(value,v);alpha=Math.max(alpha,value);}else{value=Math.min(value,v);beta=Math.min(beta,value);}if(alpha>=beta)break;}return value;}
 for(let depth=1;depth<=(level==='hell'?3:2);depth++){let candidate=root[0],value=b.turn===1?-Infinity:Infinity,alpha=-Infinity,beta=Infinity;const red=b.turn===1;try{
 for(const m of order([...root])){if(performance.now()>deadline)throw ABORT;const u=b.make(m);let v;try{v=search(depth-1,alpha,beta,1);}finally{b.unmake(u);}if((red&&v>value)||(!red&&v<value)){value=v;candidate=m;}if(red)alpha=Math.max(alpha,value);else beta=Math.min(beta,value);}
 best=candidate;completed=depth;
 }catch(e){if(e!==ABORT)throw e;break;}}
 return {move:best,depth:completed,nodes,ms:Math.round(performance.now()-started)};
}
if(typeof self!=='undefined')self.onmessage=async({data})=>{
 const {id,position,level,modelUrl}=data;
 try{if(!validPosition(position.cells,position.turn))throw Error('局面数据无效');
 if(level==='hell'&&!weights){const response=await fetch(modelUrl);if(!response.ok)throw Error('模型下载失败，请切换困难模式重试');const buffer=await response.arrayBuffer();if(buffer.byteLength!==40417*4)throw Error('模型文件不完整');weights=new Float32Array(buffer);if(!weights.every(Number.isFinite))throw Error('模型参数无效');}
 self.postMessage({id,...chooseMove(position,level,weights)});
 }catch(error){self.postMessage({id,error:error.message||'AI 暂时不可用'});}
};
