# SUSTech CS109 · 中国象棋

我们是 Carl（[@carlshi4real](https://github.com/carlshi4real)）和 [@Echoripple](https://github.com/Echoripple)。这是我们两个人用 Java 和 Swing 做的中国象棋期末项目。

## 项目里有什么

[Java 桌面版](XiangQi/) 支持双人对局、三档人机对战、走棋提示、悔棋、投降和求和。游客可以直接对局，登录后可以保存、管理和逐步回放棋谱。

## 实现思路和注意事项

### 1. AI 落子与动画衔接

AI 在后台计算，等搜索完成、棋子移动和特效都播放结束后，定时器才允许落子。这样普通走棋不用额外等一段固定时间，吃子和将军也有时间播完。

记得用简单模式试一下吃子，听听语音有没有被下一步打断。等待时如果悔棋或重开，还要核对当前快照，避免 AI 把上一个局面的走法用到新棋盘上。

相关代码见 [ChessController](XiangQi/src/main/java/edu/sustech/xiangqi/controller/ChessController.java) 的 `playAiMove()` 和 [BoardPanel](XiangQi/src/main/java/edu/sustech/xiangqi/view/BoardPanel.java) 的 `isMovePlaying()`。

### 2. 棋子走法与将帅安全

如果将帅之间只隔着一辆红车，红车横移虽然符合车的走法，却会让将帅照面。

我们把判断分成两层。每种棋子的 `canMove()` 负责自身走法，比如[炮](XiangQi/src/main/java/edu/sustech/xiangqi/model/CannonPiece.java)走空位时中间不能有子，吃子时必须恰好隔一个子。[Board.isLegalMove()](XiangQi/src/main/java/edu/sustech/xiangqi/model/Board.java) 再临时走一步，检查己方将帅是否安全，随后还原局面。

试走后要注意恢复起点、终点原有的棋子，以及将帅坐标。可以连续选中几次棋子，检查显示合法落点时棋局有没有变化。

### 3. 零步棋谱与回放

开局直接认输，或者双方立即同意和棋，都会得到一盘有结果、没有走法的棋。这个例子让我们重新区分了三种数据。

| 数据 | 回答的问题 | 开局直接认输时 |
| --- | --- | --- |
| [Move](XiangQi/src/main/java/edu/sustech/xiangqi/model/Move.java) 走法 | 哪个位置的棋子走到了哪里？ | 没有走法 |
| [GameSnapshot](XiangQi/src/main/java/edu/sustech/xiangqi/model/GameSnapshot.java) 快照 | 当时棋盘和回合是什么状态？ | 棋子仍在初始位置 |
| 对局结果 | 这盘棋为什么结束？ | 红方认输，黑方获胜 |

[RecordPanel](XiangQi/src/main/java/edu/sustech/xiangqi/view/RecordPanel.java) 回放第 1 步时读取下标 0 的走法。开局没有上一手，直接传入空值，避免访问下标 -1。记得检查零步棋谱能否正常显示结局。

### 4. 存档校验

内存里保留快照，方便悔棋和回放。文件里记录走法和结局。例如开局红炮从 b2 吃掉 b9 的黑马，走法记作 `b2b9`，中间的黑炮充当炮架。

[GameArchive](XiangQi/src/main/java/edu/sustech/xiangqi/model/GameArchive.java) 读取新版棋谱时会核对摘要，再从初始棋盘逐步调用 `tryMove()`，最后核对结局。这样读档和实际下棋就共用同一套规则。摘要能帮助发现内容变化，不能证明文件从未被恶意修改。

测试时建议用棋谱副本。改一个字符可以检查摘要校验。要单独测试非法走法，测试数据需要先通过摘要校验，否则程序会在验证走法之前返回。

### 5. AI 难度与评分

简单模式随机选合法走法。困难模式用手工评分，地狱模式加载神经网络权重来给局面打分。后两者共用 [SearchAi](XiangQi/src/main/java/edu/sustech/xiangqi/ai/SearchAi.java) 的 Minimax 搜索和 Alpha-Beta 剪枝。搜索负责比较后续走法，评分器负责估计搜索到的局面对谁更有利。

注意 [NeuralEvaluator](XiangQi/src/main/java/edu/sustech/xiangqi/ai/NeuralEvaluator.java) 加载权重失败时会退回手工评分。比较两种评分方式前，记得检查 `isModelLoaded()`，再用相同局面和搜索深度做对照。

## 高级功能的量化标准

除了 AI 对战，GitHub 协作、背景图和背景音乐也可以放在高级功能里展示。记得说明每项做到了什么程度，具体计分以当学期评分表为准。

- **GitHub 协作**　挑一两个功能，用提交记录展示两个人如何分工、合并代码和修复问题。
- **界面与音效**　展示哪些界面用了背景图、棋盘和棋子是否有配套样式，以及背景音乐能否循环播放、独立开关。
- **AI 对战**　用同一组局面比较各档的平均用时，记录有多少次选中了参考走法。

## 双人协作

我们把正式落子统一交给 `Board.tryMove()`。界面负责把起点和终点传给控制器，AI 在棋盘副本上搜索。合并代码后主要检查这三点。

- 非法走法之后，棋盘、回合和历史都不变。
- 一次合法落子只切换一次回合，只增加一条走法。
- 悔棋、存档再读档之后，双方看到的棋盘、轮到谁走和对局结果都一致。

仓库里保留了[最初的双人分工计划](docs/象棋项目双人分工与开发框架.md)，可以和最后的实现对照看。计划反映的是当时的设想，实际开发中也使用了 ChatGPT / Codex 辅助。Java 版的 `GameArchive.java` 由 AI 生成。
