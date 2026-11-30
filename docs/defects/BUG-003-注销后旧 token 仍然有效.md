# BUG-003 注销后旧 token 仍然有效

| 项 | 内容 |
|---|---|
| 严重级别 | P1 |
| 模块 | AuthController.logout |
| 复现步骤 | 登录拿 token → 调 /api/auth/logout → 再用原 token 请求 /api/user/profile |
| 预期 | 401（token 失效） |
| 实际 | 200，正常返回用户信息 |
| 根因 | 无状态 JWT 无黑名单/版本号机制，logout 只返回成功 |
| 影响 | token 泄露后无法通过注销止损；换手机/公共电脑登录后旧凭据长期有效 |
| 建议修复 | Redis 存 jti 黑名单或用户级 tokenVersion |
| 状态 | 已提交，待开发修复（用例已用 xfail 标注并纳入回归） |

复现：`homestay-qa` 仓库 `pytest tests/api -k <对应用例>`；用例名见 `docs/TEST-REPORT.md`。