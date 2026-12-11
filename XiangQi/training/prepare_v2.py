# AI-assisted：合并数据并固定按局划分；旧验证、测试局保持隔离。
import csv,json,sys
from pathlib import Path
import numpy as np
root=Path('/Users/carlshi/Documents/GitHub/xiangqi-final-project/XiangQi')
out=Path(sys.argv[1]) if len(sys.argv)>1 else root/'training'
out.mkdir(parents=True,exist_ok=True)
with (root/'training-batch.csv').open() as f:
 r=csv.reader(f);header=next(r);old=list(r)
with (root/'training-guided.csv').open() as f:
 r=csv.reader(f);assert next(r)==header;new=list(r)
report=json.loads((root/'models/report.json').read_text())
split={k:v['games'] for k,v in report['splits'].items()}
games=np.random.default_rng(4242).permutation(np.unique([int(r[0]) for r in new]))+20
split['validation']+=games[:6].tolist();split['test']+=games[6:12].tolist();split['train']+=games[12:].tolist()
# 旧数据先加入，避免其留出局面被新数据复制到训练集。
seen={tuple(r[2:-1]) for r in old};combined=list(old)
for row in new:
 assert len(row)==1264
 key=tuple(row[2:-1])
 if key in seen: continue
 seen.add(key);row[0]=str(int(row[0])+20);combined.append(row)
with (out/'training-v2.csv').open('w') as f:
 w=csv.writer(f);w.writerow(header);w.writerows(combined)
(out/'split-v2.json').write_text(json.dumps(split,indent=2))
print('新增有效样本',len(new),'合并去重后',len(combined),'局数',len({r[0] for r in combined}))
