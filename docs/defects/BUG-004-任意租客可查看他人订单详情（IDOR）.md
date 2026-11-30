# BUG-004 任意租客可查看他人订单详情（IDOR）

| 项 | 内容 |
|---|---|
| 严重级别 | P0 |
| 模块 | OrderController.getOrderDetail |
| 复现步骤 | 租客 A 下单 → 租客 B 用该订单 id 请求 /api/user/orders/{id} |
| 预期 | 403 |
| 实际 | 200 + 完整订单（含 tenantId、金额、入住人信息） |
| 根因 | 详情接口只按 id 查询，未校验 tenantId 归属 |
| 影响 | 越权读取他人订单隐私，可枚举 id 遍历全站订单 |
| 建议修复 | 查询后校验 order.tenantId == 当前用户，或 SQL 条件带 tenant_id |
| 状态 | 已提交，待开发修复（用例已用 xfail 标注并纳入回归） |

复现：`homestay-qa` 仓库 `pytest tests/api -k <对应用例>`；用例名见 `docs/TEST-REPORT.md`。