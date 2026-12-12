// Local preview only. No game computation or shared game state on this server.
import http from 'node:http';
import fs from 'node:fs/promises';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
const root=fileURLToPath(new URL('.',import.meta.url));
http.createServer(async(req,res)=>{
 try{let name=decodeURIComponent(new URL(req.url,'http://localhost').pathname);if(name==='/'||name==='/projects/xiangqi')name='/index.html';name=name.replace(/^\/games\/xiangqi-native\//,'/');const file=path.resolve(root,'.'+name);if(!file.startsWith(root)){res.writeHead(403);res.end();return;}const data=await fs.readFile(file);const types={'.mjs':'text/javascript','.css':'text/css','.html':'text/html; charset=utf-8','.json':'application/json','.f32':'application/octet-stream'};res.writeHead(200,{'Content-Type':types[path.extname(file)]||'application/octet-stream','Cache-Control':'no-cache'});res.end(data);}catch{res.writeHead(404);res.end('Not found');}
}).listen(4173,'127.0.0.1',()=>console.log('Preview: http://127.0.0.1:4173'));
