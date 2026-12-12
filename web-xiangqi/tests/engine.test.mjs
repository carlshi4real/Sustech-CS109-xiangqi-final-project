import assert from 'node:assert/strict';
import fs from 'node:fs';
import {Board,evaluate,neuralScore,notation,encode,initialCells} from '../engine.mjs';
import {chooseMove} from '../ai-worker.mjs';
const raw=fs.readFileSync(new URL('../model-v2.f32',import.meta.url));const w=new Float32Array(raw.buffer.slice(raw.byteOffset,raw.byteOffset+raw.byteLength));let checks=0;
const ok=(value,msg)=>{assert.ok(value,msg);checks++};
for(const line of fs.readFileSync(new URL('./java-positions.jsonl',import.meta.url),'utf8').trim().split('\n')){
 const f=JSON.parse(line),b=new Board(f.cells,f.turn),before=JSON.stringify(b.snapshot());
 assert.deepEqual(b.legalMoves().map(([a,c])=>a*90+c).sort((a,c)=>a-c),f.legal.sort((a,c)=>a-c));checks++;
 ok(b.inCheck(1)===f.redCheck,'red check');ok(b.inCheck(-1)===f.blackCheck,'black check');
 ok(evaluate(b)===f.evaluation,'handcrafted score');ok(Math.abs(neuralScore(b,w)-f.neural)<.502,'neural prediction, allowing Java integer rounding');
 ok(JSON.stringify(b.snapshot())===before,'queries must not mutate state');
}
let b=new Board();ok(b.legalMoves().length===44,'opening legal moves');ok(encode(b).filter(x=>x===1).length===33,'32 pieces + turn');
ok(!b.pseudo(54,55),'soldier before river');ok(!b.pseudo(81,36),'rook blocked');ok(b.pseudo(64,1),'cannon single screen capture');
b.cells[73]=7;ok(!b.pseudo(82,65),'horse leg');b=new Board();b.cells[75]=7;ok(!b.pseudo(83,67),'elephant eye');
ok(notation([64,67],6)==='炮八平五');ok(notation([1,20],-4)==='马2进3');
const start=new Board();let snap=JSON.stringify(start.snapshot());ok(start.play([54,45]));ok(start.play(start.legalMoves()[0]));ok(start.undo());ok(start.undo());ok(JSON.stringify(start.snapshot())===snap);ok(start.records.length===0);
start.end();ok(start.over);ok(start.undo());ok(!start.over);start.end(true);ok(start.result==='双方同意和棋');start.undo();ok(!start.over);
let cells=new Int8Array(90);cells[4]=-1;cells[85]=1;cells[40]=5;b=new Board(cells);ok(!b.legalMoves().some(m=>m[0]===40&&m[1]===39),'generals may not face');
cells=new Int8Array(90);cells[4]=-1;cells[85]=1;cells[76]=2;cells[12]=cells[14]=5;b=new Board(cells,-1);ok(!b.inCheck());ok(b.legalMoves().length===0,'stalemate loses');ok(chooseMove(b.snapshot(),'hard').move===null);
cells[13]=5;b=new Board(cells,-1);ok(b.inCheck());ok(b.legalMoves().length===0,'checkmate');
for(const level of ['easy','hard','hell']){b=new Board();b.play([54,45]);const before=JSON.stringify(b.snapshot()),legal=b.legalMoves();const t=performance.now(),r=chooseMove(b.snapshot(),level,w,level==='hell'?700:300);ok(legal.some(m=>m[0]===r.move[0]&&m[1]===r.move[1]),level+' legal result');ok(JSON.stringify(b.snapshot())===before);ok(performance.now()-t<1500,level+' bounded time');console.log(level,r);}
let positions=fs.readFileSync(new URL('./java-positions.jsonl',import.meta.url),'utf8').trim().split('\n').map(JSON.parse);const w64=fs.readFileSync(process.env.JAVA_WEIGHTS || new URL('../../XiangQi/models-v2/weights.txt',import.meta.url),'utf8').trim().split('\n').slice(2).map(Number);let maxError=0;
for(const p of positions){b=new Board(p.cells,p.turn);maxError=Math.max(maxError,Math.abs(neuralScore(b,w)-neuralScore(b,w64)));}
ok(maxError<.001,'float32 export error');
console.log(`PASS ${checks} assertions; 240 Java positions match; max float32 error=${maxError.toFixed(6)} cp`);
