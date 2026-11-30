# homestay-qa：民宿租房系统接口测试

![api-tests](https://github.com/xiaomi041/homestay-qa/actions/workflows/api.yml/badge.svg)

被测系统是一个开源民宿预订后端（Spring Boot 3 + MyBatis-Plus + MySQL + Redis + JWT），
本地起在 `http://127.0.0.1:8088`。本仓库是它的**接口自动化测试**：53 条用例、12 个缺陷、一套可直接复跑的环境脚本。

## 为什么值得看

1. **不是照着接口文档抄用例，是照着业务规则判**。用例断言的是"钱对不对、库存对不对、谁的订单谁能看"，不是"接口返回 200"。
2. **缺陷是我跑出来的，不是猜的**：53 条用例跑出 12 个缺陷（2 个 P0、4 个 P1、6 个 P2），每个都能复现、都写了根因代码行。
3. **断言失败会被当成证据保留**：已知缺陷用 `xfail` 标注并写清 BUG 编号，套件保持全绿的同时不掩盖问题。

## 结果

```
53 条用例：40 通过 / 13 个已知缺陷（xfail，对应 12 个缺陷单）
覆盖 6 个模块：认证与令牌 8、权限矩阵 10、房源与日历 9、订单 11、并发 3、一致性 6、评价 6（含跨模块）
```

缺陷清单（详见 `docs/defects/`）：

| 编号 | 级别 | 问题 |
|---|---|---|
| BUG-001 | P0 | 未配置价格日历的日期下单返回 500（主流程不可用） |
| BUG-004 | P0 | 任意租客可查看他人订单详情（IDOR） |
| BUG-008 | P0 | 并发下单库存扣减与订单数不一致（账实不符） |
| BUG-002 | P1 | 未认证/越权返回 403 且响应体为空，不走统一出参 |
| BUG-003 | P1 | 注销后旧 token 仍有效 |
| BUG-005 | P1 | 取消已支付订单无退款/冲正记录 |
| BUG-010 | P1 | 订单号随机段只有 4 位，撞号会让支付 500 |
| BUG-006 | P2 | 行程未开始即可评价（订单缺完成态） |
| BUG-007 | P2 | 房东侧没有订单视图（404） |
| BUG-009 | P2 | 缺少必填参数返回 500 而非 400 |
| BUG-011 | P2 | 同一天重复设置日历会插入多行 |
| BUG-012 | P2 | createOrder 未校验租客与房东不同人，房东可给自己的房源下单（自买自卖） |

## 环境（Windows，本地已跑通）

| 组件 | 版本 / 位置 |
|---|---|
| JDK | `C:\Java\jdk1.8.0_491` |
| Maven | `C:\Users\32341\PycharmProjects\_tools\apache-maven-3.9.16`（`-s settings-qa.xml` 用阿里云镜像） |
| MySQL | 8.0.46，`127.0.0.1:3306`，库 `homestay_booking` |
| Redis | `docker run -d -p 6379:6379 redis:7-alpine` |
| Python | 仓库内 `.venv`（pytest 9.2.0 / requests / pymysql） |

启动后端：

```powershell
cd backend
mvn -B -s <settings-qa.xml> -DskipTests package
java -jar target\homestay-boot-1.0.0.jar --spring.profiles.active=dev
```

种子账号：`admin` / `landlord` / `tenant`，密码均 `123456`（`DataInitializer` 自动播种）。

## 跑测试

```powershell
.\.venv\Scripts\python.exe -m pytest tests/api -q          # 全量
.\.venv\Scripts\python.exe -m pytest tests/api -q -ra      # 看 xfail 原因（对应 BUG 编号）
.\.venv\Scripts\python.exe -m pytest tests/api/test_order.py -q
```

## 结构

```
tests/api/
  conftest.py          客户端、登录、房源/日历/订单构造、DB 直查
  test_auth.py         登录、注册、未认证与非法令牌、注销
  test_permission.py   匿名/租客/房东/管理员 × 越权矩阵
  test_property.py     建房、审核、上架可见性、编辑退回待审、日历库存
  test_order.py        下单、计价、支付、取消、（不）退款
  test_concurrency.py  并发下单不超卖、并发不 500、取消回补
  test_consistency.py  接口说成功后库里对不对（总价=明细和、库存-1、订单号唯一）
  test_review.py       评价前置条件、唯一性、审核公示
docs/
  TEST-REPORT.md       测试报告（策略、数据、缺陷、未覆盖风险）
  defects/BUG-*.md     12 张缺陷单
```

## 已知限制（写在前面，别当没看见）

- 只测接口层，**没有前端 E2E**；金额相关只核对接口与库表，不涉及真实支付渠道。
- 并发用例是**同一进程内 10 路线程**，不是分布式压测；结论只对"同机并发"成立。
- 部分用例为绕开 BUG-010（订单号撞号）在测试侧做了重试，**这不代表缺陷已修**。
- 评价/收藏等次要模块的用例深度低于订单主链路。
