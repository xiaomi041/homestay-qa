import pytest
"""房源：创建、审核、上架可见性、编辑退回待审、参数校验。"""
from conftest import days, make_property, query, set_calendar, uid


def _payload(**over):
    p = {
        "title": uid("房源_"),
        "description": "d",
        "province": "湖北省",
        "city": "武汉市",
        "district": "洪山区",
        "addressDetail": "测试路 2 号",
        "propertyType": 1,
        "maxGuests": 2,
        "bedroomCount": 1,
        "bedCount": 1,
        "bathroomCount": 1,
        "squareMeters": 50,
        "basePrice": 200,
    }
    p.update(over)
    return p


def test_new_property_is_pending(landlord, db):
    r = landlord.post("/api/landlord/properties", json=_payload())
    assert r.code == 200, r.payload
    pid = r.data["id"]
    status = query(db, "SELECT status FROM property WHERE id=%s", (pid,))[0]["status"]
    assert status == 0, "新建房源应为待审核(0)"


def test_pending_property_not_in_public_list(landlord, anon):
    p = landlord.post("/api/landlord/properties", json=_payload()).data
    r = anon.get("/api/public/properties?page=1&size=50")
    ids = {x["id"] for x in (r.data or {}).get("records", [])}
    assert p["id"] not in ids, "未审核房源出现在了公开列表"


def test_approved_property_is_visible(landlord, admin, anon):
    p = make_property(landlord, admin)
    assert anon.get(f"/api/public/properties/{p['id']}").code == 200
    lst = anon.get("/api/public/properties?page=1&size=50")
    assert p["id"] in {x["id"] for x in (lst.data or {}).get("records", [])}


def test_edit_approved_property_falls_back_to_pending(landlord, admin, db):
    p = make_property(landlord, admin)
    r = landlord.put(f"/api/landlord/properties/{p['id']}", json=_payload(title=uid("改名_")))
    assert r.code == 200, r.payload
    status = query(db, "SELECT status FROM property WHERE id=%s", (p["id"],))[0]["status"]
    assert status == 0, "修改已上架房源后应重新待审"


def test_property_detail_not_found(anon):
    assert anon.get("/api/public/properties/99999999").code == 2001


def test_cannot_order_pending_property(landlord, fresh_tenant, admin):
    from conftest import create_order

    p = landlord.post("/api/landlord/properties", json=_payload()).data
    r = create_order(fresh_tenant, p["id"], days(40), days(41))
    assert r.code == 2003, f"未审核房源可下单：{r.payload}"


def test_create_property_missing_title_is_rejected(landlord):
    r = landlord.post("/api/landlord/properties", json=_payload(title=None))
    assert r.code != 200 and r.code != 500, f"缺标题竟然成功：{r.payload}"


def test_calendar_stock_zero_blocks_booking(landlord, admin, fresh_tenant):
    from conftest import create_order

    p = make_property(landlord, admin)
    set_calendar(landlord, p["id"], days(50), 300, 0)
    r = create_order(fresh_tenant, p["id"], days(50), days(51))
    assert r.code == 3004, f"库存为 0 仍可下单：{r.payload}"


@pytest.mark.xfail(reason="BUG-011 同一天重复设置日历会插入多行（price_calendar 缺 (property_id, date) 唯一约束）", strict=False)
def test_calendar_update_keeps_single_row(landlord, listing, db):
    """同一天被设置两次后应有且仅有一行，否则扣库存命中的是哪一行不确定。"""
    day = days(170)
    set_calendar(landlord, listing["id"], day, 300, 5)
    set_calendar(landlord, listing["id"], day, 300, 5)
    n = scalar(db, "SELECT COUNT(*) FROM price_calendar WHERE property_id=%s AND date=%s", (listing["id"], day))
    assert n == 1, f"同一天存在 {n} 行价格日历"