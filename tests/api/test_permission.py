"""权限矩阵：匿名 / 租客 / 房东 / 管理员 × 接口边界。

断言口径说明：
- 越权时服务端确实返回 HTTP 403（行为正确），但**响应体为空**、不走统一 Result 信封，
  因此这里断言 HTTP 状态码，信封问题单独由 test_forbidden_uses_unified_envelope 跟踪（BUG-002）。
"""
import pytest

from conftest import create_order, days, make_property


def test_public_endpoints_open_to_anonymous(anon):
    assert anon.get("/api/public/properties?page=1&size=5").code == 200
    assert anon.get("/api/public/properties/hot").code == 200


def test_tenant_cannot_create_property(fresh_tenant):
    r = fresh_tenant.post("/api/landlord/properties", json={"title": "越权房源", "basePrice": 100})
    assert r.status == 403, f"租客创建房源未被拦：{r}"


def test_landlord_cannot_read_admin_stats(landlord):
    assert landlord.get("/api/admin/stats").status == 403


def test_tenant_cannot_read_admin_orders(tenant):
    assert tenant.get("/api/admin/orders").status == 403


def test_tenant_cannot_audit_property(fresh_tenant, listing):
    r = fresh_tenant.put(f"/api/admin/properties/{listing['id']}/audit?status=1")
    assert r.status == 403, f"租客审核房源未被拦：{r}"
    assert fresh_tenant.get(f"/api/public/properties/{listing['id']}").code == 200


@pytest.mark.xfail(reason="BUG-002：403 响应体为空，未走统一 Result 信封", strict=False)
def test_forbidden_uses_unified_envelope(tenant):
    """越权时前端拿到的是空 body，无法按统一约定提示错误。"""
    r = tenant.get("/api/admin/orders")
    assert r.code == 403, f"403 但响应体不是统一出参：status={r.status} body={r.payload}"


@pytest.mark.xfail(reason="BUG-012 createOrder 未校验 tenant_id != landlord_id，房东可给自己的房源下单", strict=False)
def test_landlord_cannot_order_own_property(landlord, admin):
    """房东给自己房源下单：业务上应禁止（不能自己订自己）。"""
    mine = make_property(landlord, admin)
    r = create_order(landlord, mine["id"], days(30), days(31))
    assert r.code != 200, f"房东给自己的房源下单成功了：{r.payload}"


def test_admin_can_list_all_orders(admin):
    r = admin.get("/api/admin/orders?page=1&pageSize=5")
    assert r.code == 200, r.payload
    assert "list" in (r.data or {})


def test_tenant_sees_only_own_orders(fresh_tenant, tenant, listing):
    create_order(fresh_tenant, listing["id"], days(40), days(41))
    create_order(tenant, listing["id"], days(42), days(43))
    mine = fresh_tenant.get("/api/user/orders")
    other = tenant.get("/api/user/orders")
    assert mine.code == 200 and other.code == 200
    my_ids = {o["id"] for o in (mine.data or [])}
    other_ids = {o["id"] for o in (other.data or [])}
    assert my_ids and other_ids
    assert my_ids.isdisjoint(other_ids), f"两个租客看到了同一批订单：{my_ids & other_ids}"


@pytest.mark.xfail(reason="BUG-009 缺少必填参数返回 500 + 通用文案，应为 400 + 指明缺哪个参数", strict=False)
def test_missing_required_param_returns_400(admin, listing):
    """审核接口的 status 是必填 query 参数，不传时服务端抛 500。

    前端拿不到「缺哪个参数」，排查只能翻日志；同类问题在 @RequestParam 必填处普遍存在。
    """
    r = admin.put(f"/api/admin/properties/{listing['id']}/audit")
    assert r.status == 400, f"缺参数返回了 {r.status}：{r.payload}"