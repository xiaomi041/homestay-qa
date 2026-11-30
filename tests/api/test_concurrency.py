# -*- coding: utf-8 -*-
import pytest
"""并发与库存：同房源同日多请求不超卖、锁竞争不 500。"""
from concurrent.futures import ThreadPoolExecutor

from conftest import create_order, days, login, make_property, query, scalar, set_calendar


def _book(listing, tenant_name, ci, co):
    c = login(tenant_name, "qa123456")
    return create_order(c, listing["id"], days(ci), days(co))


@pytest.mark.xfail(reason="BUG-008 并发下单库存扣减与订单数不一致（账实不符）", strict=False)
def test_parallel_bookings_never_oversell(landlord, admin, db):
    """库存 10，12 个并发请求：成功不超过 10，且库存不为负。"""
    p = make_property(landlord, admin)
    day = days(90)
    set_calendar(landlord, p["id"], day, 300, 10)

    from conftest import uid

    names = []
    for _ in range(12):
        n = uid("qa_c_")
        c = login_and_register(n)
        names.append(n)

    def one(n):
        return _book(p, n, 90, 91)

    with ThreadPoolExecutor(max_workers=12) as pool:
        results = list(pool.map(one, names))

    codes = [r.code for r in results]
    ok = codes.count(200)
    assert ok <= 10, f"超卖：成功 {ok} 单，库存只有 10"
    assert 500 not in codes, f"并发下出现 500：{codes}"
    stock = scalar(db, "SELECT stock FROM price_calendar WHERE property_id=%s AND date=%s", (p["id"], day))
    assert stock >= 0, f"库存被扣成负数：{stock}"
    sold = scalar(db, "SELECT COUNT(*) FROM order_item WHERE date=%s", (day,))
    assert ok <= 10 and stock + ok <= 10, f"账实不符：下单 {ok}、库存 {stock}"


def test_concurrent_requests_do_not_return_500(landlord, admin):
    """锁竞争应返回明确业务码（7001 系统繁忙），而不是 500。"""
    p = make_property(landlord, admin)

    from conftest import uid

    names = [uid("qa_d_") for _ in range(6)]
    for n in names:
        login_and_register(n)

    with ThreadPoolExecutor(max_workers=6) as pool:
        results = list(pool.map(lambda n: _book(p, n, 92, 93), names))

    for r in results:
        assert r.code in (200, 3004, 7001), f"并发返回了意外结果：{r.payload}"


def test_cancel_then_stock_back_to_original(landlord, admin, fresh_tenant, db):
    p = make_property(landlord, admin)
    day = days(94)
    set_calendar(landlord, p["id"], day, 300, 5)
    o = create_order(fresh_tenant, p["id"], day, days(95)).data
    mid = scalar(db, "SELECT stock FROM price_calendar WHERE property_id=%s AND date=%s", (p["id"], day))
    fresh_tenant.post(f"/api/user/orders/{o['id']}/cancel", json={"reason": "test"})
    back = scalar(db, "SELECT stock FROM price_calendar WHERE property_id=%s AND date=%s", (p["id"], day))
    assert mid == 4 and back == 5, f"库存流转不对：5 -> {mid} -> {back}"


def login_and_register(name: str):
    from conftest import Client, login

    c = Client()
    c.post("/api/auth/register", json={"username": name, "password": "qa123456", "phone": "13900000002"})
    return login(name, "qa123456")
