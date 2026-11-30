# -*- coding: utf-8 -*-
import pytest
# -*- coding: utf-8 -*-
import pytest
"""订单：价格、状态机、权限、库存联动。"""
from conftest import create_order, days, make_property, query, scalar, set_calendar


def _order(client, listing, ci=60, co=61):
    r = create_order(client, listing["id"], days(ci), days(co))
    assert r.code == 200, r.payload
    return r.data


def test_create_order_price_is_nights_times_base(fresh_tenant, listing):
    o = _order(fresh_tenant, listing, 60, 63)
    assert o["nights"] == 3
    assert float(o["totalPrice"]) == listing["base_price"] * 3, o
    assert float(o["payAmount"]) == float(o["totalPrice"])
    assert o["status"] == 0 and o["orderNo"].startswith("ORD")


def test_create_order_writes_one_item_per_night(fresh_tenant, listing, db):
    o = _order(fresh_tenant, listing, 64, 66)
    n = scalar(db, "SELECT COUNT(*) FROM order_item WHERE order_id=%s", (o["id"],))
    assert n == 2, f"两晚订单应有 2 条明细，实际 {n}"


def test_checkout_before_checkin_rejected(fresh_tenant, listing):
    r = create_order(fresh_tenant, listing["id"], days(70), days(70))
    assert r.code != 200, r.payload


def test_any_day_out_of_stock_blocks_whole_order(fresh_tenant, listing, landlord):
    set_calendar(landlord, listing["id"], days(72), 300, 5)
    set_calendar(landlord, listing["id"], days(73), 300, 0)
    r = create_order(fresh_tenant, listing["id"], days(72), days(74))
    assert r.code == 3004, f"其中一天没库存却整单通过：{r.payload}"


def test_pay_order_sets_status_and_payment_record(fresh_tenant, listing, db):
    o = _order(fresh_tenant, listing, 76, 77)
    r = fresh_tenant.post(f"/api/user/orders/{o['id']}/pay")
    assert r.code == 200, r.payload
    row = query(db, "SELECT status, pay_time FROM orders WHERE id=%s", (o["id"],))[0]
    assert row["status"] == 1 and row["pay_time"] is not None
    pay = query(db, "SELECT pay_amount, pay_status FROM payment_record WHERE order_id=%s", (o["id"],))
    assert len(pay) == 1 and pay[0]["pay_status"] == 1
    assert float(pay[0]["pay_amount"]) == float(o["payAmount"])


def test_pay_twice_rejected(fresh_tenant, listing):
    o = _order(fresh_tenant, listing, 78, 79)
    assert fresh_tenant.post(f"/api/user/orders/{o['id']}/pay").code == 200
    again = fresh_tenant.post(f"/api/user/orders/{o['id']}/pay")
    assert again.code == 3003, again.payload


def test_cannot_pay_others_order(fresh_tenant, tenant, listing):
    o = _order(fresh_tenant, listing, 80, 81)
    r = tenant.post(f"/api/user/orders/{o['id']}/pay")
    assert r.code == 403, f"别的租客能支付我的订单：{r.payload}"


def test_cancel_unpaid_restores_stock(fresh_tenant, listing, landlord, db):
    day = days(82)
    set_calendar(landlord, listing["id"], day, 300, 3)
    o = _order(fresh_tenant, listing, 82, 83)
    before = scalar(db, "SELECT stock FROM price_calendar WHERE property_id=%s AND date=%s", (listing["id"], day))
    r = fresh_tenant.post(f"/api/user/orders/{o['id']}/cancel", json={"reason": "不想去了"})
    assert r.code == 200, r.payload
    after = scalar(db, "SELECT stock FROM price_calendar WHERE property_id=%s AND date=%s", (listing["id"], day))
    assert after == before + 1, f"取消后库存未回补：{before} -> {after}"
    st = scalar(db, "SELECT status FROM orders WHERE id=%s", (o["id"],))
    assert st == 3


@pytest.mark.xfail(reason="BUG-005 取消已支付订单无退款/冲正记录", strict=False)
def test_cancel_paid_order_leaves_no_refund_record(fresh_tenant, listing, db):
    """已支付订单被取消：应产生退款记录或明确拒绝。

    现状：允许取消、库存回补，但 payment_record 仍是「支付成功」，没有任何退款痕迹（BUG-008）。
    """
    o = _order(fresh_tenant, listing, 84, 85)
    assert fresh_tenant.post(f"/api/user/orders/{o['id']}/pay").code == 200
    r = fresh_tenant.post(f"/api/user/orders/{o['id']}/cancel", json={"reason": "临时有事"})
    assert r.code == 200, f"已支付订单不允许取消也可以接受，但不能 500：{r.payload}"
    refunds = query(
        db,
        "SELECT * FROM payment_record WHERE order_id=%s AND (pay_status<>1 OR pay_amount<0)",
        (o["id"],),
    )
    assert refunds, "取消已支付订单后没有任何退款/冲正记录，账目与实收不一致"


@pytest.mark.xfail(reason="BUG-004 任意租客可查看他人订单详情（IDOR）", strict=False)
def test_order_detail_of_other_tenant_forbidden(fresh_tenant, tenant, listing):
    o = _order(fresh_tenant, listing, 86, 87)
    r = tenant.get(f"/api/user/orders/{o['id']}")
    assert r.code == 403, f"能看别人的订单详情：{r.payload}"


@pytest.mark.xfail(reason="BUG-001 未配置价格日历的日期下单报 500：deductStock 插入 PriceCalendar 时未带 price，而该列 NOT NULL 无默认值", strict=False)
def test_booking_without_price_calendar_should_succeed(fresh_tenant, landlord, admin, listing):
    """没配日历时 checkStock 按默认库存 10 放行，deductStock 却插了一条 price 为空的记录 → 500。

    这是「房东没维护日历时，客人下不了单」的直接表现，属于主流程缺陷。
    """
    from conftest import make_property
    fresh = make_property(landlord, admin, seed=False)
    r = create_order(fresh_tenant, fresh["id"], days(150), days(151))
    assert r.code == 200, f"未配日历时下单失败：{r.status} {r.payload}"