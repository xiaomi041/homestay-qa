# -*- coding: utf-8 -*-
import pytest
"""数据一致性：接口说成功之后，库里是否真的对得上。"""
from conftest import create_order, days, query, scalar, set_calendar, uid


def test_order_total_equals_sum_of_items(fresh_tenant, listing, db):
    r = create_order(fresh_tenant, listing["id"], days(110), days(114))
    assert r.code == 200, r.payload
    oid = r.data["id"]
    total = scalar(db, "SELECT total_price FROM orders WHERE id=%s", (oid,))
    items = scalar(db, "SELECT COALESCE(SUM(price),0) FROM order_item WHERE order_id=%s", (oid,))
    assert float(total) == float(items), f"订单总价 {total} 与明细合计 {items} 不等"


def test_price_calendar_overrides_base_price(fresh_tenant, listing, landlord, db):
    day = days(115)
    set_calendar(landlord, listing["id"], day, 888, 5)
    r = create_order(fresh_tenant, listing["id"], day, days(116))
    assert r.code == 200, r.payload
    assert float(r.data["totalPrice"]) == 888.0, f"未按日历价计价：{r.data['total_price']}"


def test_stock_decremented_by_exactly_one(fresh_tenant, listing, landlord, db):
    day = days(117)
    set_calendar(landlord, listing["id"], day, 300, 7)
    create_order(fresh_tenant, listing["id"], day, days(118))
    assert scalar(db, "SELECT stock FROM price_calendar WHERE property_id=%s AND date=%s", (listing["id"], day)) == 6


def test_admin_property_list_pagination(admin):
    """管理端房源列表支持 page/pageSize，返回 list + total。"""
    r = admin.get("/api/admin/properties?page=1&pageSize=5")
    assert r.code == 200
    data = r.data or {}
    assert len(data.get("list", [])) <= 5
    assert "total" in data


@pytest.mark.xfail(reason="BUG-007 房东侧没有订单视图（/api/landlord/orders 404）", strict=False)
def test_landlord_sees_order_of_own_property(landlord, fresh_tenant, listing):
    """房东应能看到自己房源的订单（用于接单/排房）。"""
    create_order(fresh_tenant, listing["id"], days(119), days(120))
    r = landlord.get("/api/landlord/properties")
    assert r.code == 200
    # 房东订单列表若不存在，这里会失败，说明缺少房东侧订单视图（BUG-010）
    orders = landlord.get("/api/landlord/orders?page=1&size=10")
    assert orders.code == 200, f"房东没有订单视图，无法接单：{orders.payload}"
@pytest.mark.xfail(reason="BUG-010 订单号随机段只有 4 位，日均 600 单时撞号期望 18 次；撞号会让支付流水号重复并抛 500", strict=False)
def test_order_no_has_enough_entropy(fresh_tenant, listing):
    """订单号 = ORD + 日期(8 位) + 随机数(4 位)，一天只有 1 万种。

    按生日问题，当天 n 单的撞号期望是 n(n-1)/(2*10000)：日均 600 单约 18 次、
    1000 单约 50 次。撞号后 payment_record.pay_no 也是同源拼出来的，
    支付接口会直接抛 500（库里已有该堆栈）。
    """
    import re
    nos = []
    for i in range(6):
        r = create_order(fresh_tenant, listing["id"], days(190 + i), days(191 + i))
        assert r.code == 200, r.payload
        nos.append(r.data["orderNo"])
    m = re.fullmatch(r"ORD(\d{8})(\d+)", nos[0])
    assert m, f"订单号格式变了：{nos[0]}"
    random_len = len(m.group(2))
    assert random_len >= 6, f"随机段只有 {random_len} 位，单日 1 万种组合不足以避开撞号"