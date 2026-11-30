# -*- coding: utf-8 -*-
import pytest
# -*- coding: utf-8 -*-
import pytest
# -*- coding: utf-8 -*-
import pytest
"""认证与令牌：登录、注册、鉴权边界。"""
from conftest import ADMIN, Client, login, uid


def test_login_success_returns_token_and_role(tenant):
    c = Client()
    r = c.post("/api/auth/login", json={"username": "tenant", "password": "123456"})
    assert r.code == 200
    assert r.data["token"] and r.data["tokenType"] == "Bearer"
    assert r.data["role"] == 0  # 租客
    assert r.data["expiresIn"] > 0


def test_login_wrong_password_rejected():
    c = Client()
    r = c.post("/api/auth/login", json={"username": "tenant", "password": "wrong-pass"})
    assert r.code == 1001, r.payload
    assert "data" not in (r.payload or {}) or r.payload.get("data") is None


def test_login_unknown_user_rejected():
    c = Client()
    r = c.post("/api/auth/login", json={"username": uid("ghost_"), "password": "123456"})
    assert r.code == 1001, r.payload


def test_login_missing_password_is_validation_error():
    c = Client()
    r = c.post("/api/auth/login", json={"username": "tenant"})
    # 缺字段应被参数校验拦住，不能 500
    assert r.code != 200 and r.code != 500, r.payload


@pytest.mark.xfail(reason="BUG-002 未认证返回 403 且 body 为空，非 401、非统一出参", strict=False)
def test_protected_endpoint_without_token_is_401(anon):
    r = anon.get("/api/user/profile")
    assert r.code == 401, r.payload


@pytest.mark.xfail(reason="BUG-002 非法 token 返回 403 且 body 为空，非统一出参", strict=False)
def test_protected_endpoint_with_garbage_token_is_rejected(anon):
    anon.token = "not-a-real-jwt"
    r = anon.get("/api/user/profile")
    assert r.code in (401, 1005), r.payload


def test_register_duplicate_username_rejected(fresh_tenant):
    c = Client()
    r = c.post(
        "/api/auth/register",
        json={"username": "tenant", "password": "123456", "phone": "13900000001"},
    )
    assert r.code == 1003, r.payload


@pytest.mark.xfail(reason="BUG-003 注销后旧 token 仍可用（无状态 JWT 无黑名单）", strict=False)
def test_logout_should_invalidate_token(tenant):
    """退出登录后，旧 token 不应还能访问受保护接口。

    这是安全预期；若失败说明服务端 JWT 无状态、注销只是前端清 token（见 BUG-007）。
    """
    fresh = login(*ADMIN)
    out = fresh.post("/api/auth/logout")
    assert out.code == 200
    after = fresh.get("/api/user/profile")
    assert after.code == 401, f"退出登录后旧 token 仍可用：{after.payload}"
