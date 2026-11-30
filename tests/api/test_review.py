# -*- coding: utf-8 -*-
import pytest
"""评价：前置条件、唯一性、审核与公示。"""
from conftest import create_order, days, pay_order, query, scalar, set_calendar


def _paid_order(client, listing, ci=100, co=101):
    r = create_order(client, listing["id"], days(ci), days(co))
    assert r.code == 200, r.payload
    oid = r.data["id"]
    p = pay_order(client, oid)
    assert p.code == 200, p.payload
    return oid


def _review(client, oid, rating=5, content="很好"):
    return client.post("/api/user/reviews", json={"orderId": oid, "rating": rating, "content": content})


def test_review_paid_order_ok_and_pending(fresh_tenant, listing, db):
    oid = _paid_order(fresh_tenant, listing)
    r = _review(fresh_tenant, oid)
    assert r.code == 200, r.payload
    st = scalar(db, "SELECT status FROM review WHERE order_id=%s", (oid,))
    assert st == 0, "新评价应为待审核"


def test_review_unpaid_order_rejected(fresh_tenant, listing):
    o = create_order(fresh_tenant, listing["id"], days(102), days(103)).data
    r = _review(fresh_tenant, o["id"])
    assert r.code != 200, f"未支付订单可以评价：{r.payload}"


def test_review_twice_rejected(fresh_tenant, listing):
    oid = _paid_order(fresh_tenant, listing, 104, 105)
    assert _review(fresh_tenant, oid).code == 200
    assert _review(fresh_tenant, oid).code == 3006


def test_review_of_others_order_forbidden(fresh_tenant, tenant, listing):
    oid = _paid_order(fresh_tenant, listing, 106, 107)
    r = _review(tenant, oid)
    assert r.code == 403, f"能给别人的订单评价：{r.payload}"


def test_review_hidden_until_approved(fresh_tenant, listing, admin, landlord, anon):
    oid = _paid_order(fresh_tenant, listing, 108, 109)
    r = _review(fresh_tenant, oid, content="这条评价审核前不该出现")
    assert r.code == 200
    rid = r.data["id"]
    before = anon.get(f"/api/public/reviews/{listing['id']}")
    assert "这条评价审核前不该出现" not in str(before.payload)

    a = admin.put(f"/api/admin/reviews/{rid}/audit?status=1&auditMsg=ok")
    assert a.code == 200, a.payload
    after = anon.get(f"/api/public/reviews/{listing['id']}")
    assert "这条评价审核前不该出现" in str(after.payload), "审核通过后评价仍未公示"


@pytest.mark.xfail(reason="BUG-006 行程未开始即可评价（订单无完成态）", strict=False)
def test_review_allowed_before_stay_ends(fresh_tenant, listing, db):
    """订单只有「待支付/已支付/已取消」，没有「已完成」。

    结果：入住还没开始（未来日期）就能评价，等于评价不绑定真实交易完成（BUG-009）。
    """
    oid = _paid_order(fresh_tenant, listing, 120, 125)  # 五天后才入住
    r = _review(fresh_tenant, oid, content="还没住就评价")
    statuses = query(db, "SELECT DISTINCT status FROM orders")
    assert 2 not in {row["status"] for row in statuses}, "系统里出现了未定义的状态值"
    assert r.code != 200, "行程开始前就能提交评价，评价与真实入住脱钩"
