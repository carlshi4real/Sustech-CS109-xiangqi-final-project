# AI-assisted：完整棋盘神经网络、反向传播、Adam 更新和按局验证。
# 用法：python3 train_model.py 数据.csv 输出目录
import hashlib
import json
import sys
from pathlib import Path
import numpy as np


def forward(x, params):
    w1, b1, w2, b2 = params
    hidden = np.tanh(x @ w1 + b1)
    return hidden, hidden @ w2 + b2


def gradients(x, y, params):
    hidden, pred = forward(x, params)
    error = 2 * (pred - y) / len(x)
    dh = (error @ params[2].T) * (1 - hidden * hidden)
    return [x.T @ dh, dh.sum(axis=0), hidden.T @ error, error.sum(axis=0)]


def train(data_path, out_path, split_path=None):
    raw = np.loadtxt(data_path, delimiter=',', skiprows=1)
    assert raw.ndim == 2 and raw.shape[1] == 1264
    assert np.isfinite(raw).all()
    x, cp = raw[:, 2:-1], raw[:, -1:]
    # 1000 cp 为一个数值单位；输出仍是评分，不是胜率。
    y = cp / 1000.0
    rng = np.random.default_rng(42)
    games = rng.permutation(np.unique(raw[:, 0]).astype(int))
    assert len(games) >= 10
    if split_path:
        split = json.loads(Path(split_path).read_text())
        train_games = np.array(split['train'])
        val_games = np.array(split['validation'])
        test_games = np.array(split['test'])
        assert set(train_games).isdisjoint(val_games)
        assert set(train_games).isdisjoint(test_games)
        assert set(val_games).isdisjoint(test_games)
        assert set(games) == set(train_games) | set(val_games) | set(test_games)
    else:
        test_games, val_games, train_games = games[:3], games[3:6], games[6:]
    masks = [np.isin(raw[:, 0], group) for group in (train_games, val_games, test_games)]
    tr, va, te = masks
    assert not (set(map(tuple, x[tr])) & set(map(tuple, x[va])))
    assert not (set(map(tuple, x[tr])) & set(map(tuple, x[te])))
    assert not (set(map(tuple, x[va])) & set(map(tuple, x[te])))
    params = [rng.normal(0, np.sqrt(1/1261), (1261,32)), np.zeros(32),
              rng.normal(0, np.sqrt(1/32), (32,1)), np.zeros(1)]
    # 数值差分检查反向传播，避免训练公式写错仍然输出文件。
    tiny_x, tiny_y = x[tr][:4], y[tr][:4]
    analytic = gradients(tiny_x, tiny_y, params)
    for k, index in [(0,(85,0)), (1,(0,)), (2,(0,0)), (3,(0,))]:
        old = params[k][index]; eps = 1e-5
        params[k][index] = old + eps
        plus = np.mean((forward(tiny_x, params)[1]-tiny_y)**2)
        params[k][index] = old - eps
        minus = np.mean((forward(tiny_x, params)[1]-tiny_y)**2)
        params[k][index] = old
        assert np.isclose((plus-minus)/(2*eps), analytic[k][index], atol=1e-6)
    m = [np.zeros_like(p) for p in params]; v = [np.zeros_like(p) for p in params]
    best_loss = float('inf'); best = None; stale = 0; t = 0; history = []
    train_indices = np.flatnonzero(tr)
    for epoch in range(1,301):
        order = rng.permutation(train_indices)
        for start in range(0,len(order),64):
            batch = order[start:start+64]; grads = gradients(x[batch],y[batch],params); t += 1
            for k, grad in enumerate(grads):
                m[k] = .9*m[k] + .1*grad
                v[k] = .999*v[k] + .001*grad*grad
                params[k] -= .001*(m[k]/(1-.9**t))/(np.sqrt(v[k]/(1-.999**t))+1e-8)
        val_loss = float(np.mean((forward(x[va],params)[1]-y[va])**2))
        history.append({'epoch':epoch,'validation_mse':val_loss})
        if val_loss < best_loss - 1e-6:
            best_loss = val_loss; best = [p.copy() for p in params]; best_epoch = epoch; stale = 0
        else:
            stale += 1
        if epoch % 10 == 0: print('epoch',epoch,'validation MSE',round(val_loss,4),flush=True)
        if stale >= 30: break
    out = Path(out_path); out.mkdir(parents=True,exist_ok=True)
    np.savez(out/'model.npz', w1=best[0],b1=best[1],w2=best[2],b2=best[3])
    # 供 Java 后续按同一顺序逐个读取；第一行是格式，第二行是维度和评分缩放。
    with (out/'weights.txt').open('w') as f:
        f.write('XIANGQI_MLP_V1\n1261 32 1000\n')
        for p in best:
            for value in p.flat: f.write(format(float(value),'.17g')+'\n')
    baseline = float(y[tr].mean())
    report = {'architecture':'1261 -> tanh(32) -> 1; output multiplied by 1000 cp',
              'dataset_sha256':hashlib.sha256(Path(data_path).read_bytes()).hexdigest(),
              'seed':42,'best_epoch':best_epoch,'epochs_run':epoch,
              'splits':{},'warning':'Small-data model; evaluation error is not playing strength.'}
    for name,mask,group in zip(['train','validation','test'],masks,[train_games,val_games,test_games]):
        prediction = forward(x[mask],best)[1]*1000
        report['splits'][name] = {'games':group.tolist(),'samples':int(mask.sum()),
             'mae_cp':float(np.mean(np.abs(prediction-cp[mask]))),
             'constant_baseline_mae_cp':float(np.mean(np.abs(baseline*1000-cp[mask])))}
    (out/'report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2))
    (out/'history.json').write_text(json.dumps(history))
    # 导出一条输入及期望输出，供后续 Java 推理核对。
    index = np.flatnonzero(te)[0]
    np.savetxt(out/'prediction-check.txt',np.r_[x[index],forward(x[index:index+1],best)[1].item()*1000],fmt='%.17g')
    loaded = np.load(out/'model.npz')
    assert np.allclose(forward(x[te],[loaded[n] for n in ['w1','b1','w2','b2']])[1],forward(x[te],best)[1])
    print(json.dumps(report,ensure_ascii=False,indent=2))

if __name__ == '__main__':
    train(sys.argv[1],sys.argv[2],sys.argv[3] if len(sys.argv)>3 else None)
