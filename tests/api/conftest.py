"""民宿租房系统接口自动化：公共夹具。

设计原则
1. 用例之间互不依赖：每个用例自己造数据（新租客 / 新房源），不靠库里既有记录。
2. 需要确认「接口说成功，库里真的对」的地方，一律回库核对（pymysql）。
3. 业务失败与 HTTP 失败分开断言：本系统业务错误走 HTTP 200 + body.code。
"""
from __future__ import annotations

import os
import uuid
from dataclasses import dataclass, field
from datetime import date, timedelta
from typing import Any

import pymysql
import pytest
import requests

BASE_URL = os.getenv("HOMESTAY_BASE", "http://127.0.0.1:8088")
DB = dict(
    host=os.getenv("HOMESTAY_DB_HOST", "127.0.0.1"),
    port=int(os.getenv("HOMESTAY_DB_PORT", "3306")),
    user=os.getenv("HOMESTAY_DB_USER", "root"),
    password=os.getenv("HOMESTAY_DB_PASSWORD", "041996"),
    database=os.getenv("HOMESTAY_DB_NAME", "homestay_booking"),
    charset="utf8mb4",
    autocommit=True,
    cursorclass=pymysql.cursors.DictCursor,
)

ADMIN = ("admin", "123456")
LANDLORD = ("landlord", "123456")
TENANT = ("tenant", "123456")


def uid(prefix: str = "") -> str:
    return f"{prefix}{uuid.uuid4().hex[:8]}"


def days(n: int) -> str:
    """相对今天 n 天的 ISO 日期。"""
    return (date.today() + timedelta(days=n)).isoformat()


@dataclass
class Resp:
    status: int
    payload: Any
    raw: str = ""

    @property
    def code(self) -> int | None:
        return self.payload.get("code") if isinstance(self.payload, dict) else None

    @property
    def data(self) -> Any:
        return self.payload.get("data") if isinstance(self.payload, dict) else None

    @property
    def message(self) -> str:
        return (self.payload or {}).get("message", "") if isinstance(self.payload, dict) else ""

    def __repr__(self) -> str:  # 断言失败时看得懂
        return f"<HTTP {self.status} code={self.code} msg={self.message!r}>"


@dataclass
class Client:
    token: str | None = None
    user_id: int | None = None
    role: int | None = None
    session: requests.Session = field(default_factory=requests.Session)

    def request(self, method: str, path: str, **kwargs) -> Resp:
        headers = kwargs.pop("headers", {})
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        resp = self.session.request(
            method, BASE_URL + path, headers=headers, timeout=15, **kwargs
        )
        try:
            payload = resp.json()
        except ValueError:
            payload = None
        return Resp(resp.status_code, payload, resp.text[:500])

    def get(self, path: str, **kw) -> Resp:
        return self.request("GET", path, **kw)

    def post(self, path: str, **kw) -> Resp:
        return self.request("POST", path, **kw)

    def put(self, path: str, **kw) -> Resp:
        return self.request("PUT", path, **kw)

    def delete(self, path: str, **kw) -> Resp:
        return self.request("DELETE", path, **kw)


def login(username: str, password: str = "123456") -> Client:
    c = Client()
    r = c.post("/api/auth/login", json={"username": username, "password": password})
    assert r.code == 200, f"登录失败：{r} body={r.payload}"
    d = r.data
    c.token = d["token"]
    c.user_id = d.get("userId")
    c.role = d.get("role")
    return c


@pytest.fixture(scope="session")
def admin() -> Client:
    return login(*ADMIN)


@pytest.fixture(scope="session")
def landlord() -> Client:
    return login(*LANDLORD)


@pytest.fixture(scope="session")
def tenant() -> Client:
    return login(*TENANT)


@pytest.fixture()
def anon() -> Client:
    return Client()


@pytest.fixture()
def fresh_tenant() -> Client:
    """注册一个新租客，避免与库里既有订单互相干扰。"""
    name = uid("qa_t_")
    c = Client()
    r = c.post(
        "/api/auth/register",
        json={"username": name, "password": "qa123456", "phone": "13900000000", "realName": "QA"},
    )
    assert r.code == 200, f"注册失败：{r} {r.payload}"
    return login(name, "qa123456")


@pytest.fixture()
def db():
    conn = pymysql.connect(**DB)
    try:
        yield conn
    finally:
        conn.close()


def query(db, sql: str, args: tuple = ()) -> list[dict]:
    with db.cursor() as cur:
        cur.execute(sql, args)
        return cur.fetchall()


def scalar(db, sql: str, args: tuple = ()):
    rows = query(db, sql, args)
    if not rows:
        return None
    return list(rows[0].values())[0]


def _seed_calendar(pid: int, price: float, stock: int = 20, start_days: int = 1, end_days: int = 200) -> None:
    """直接用 SQL 预置日历，避免 setup 阶段发上百次 HTTP。

    默认从明天开始铺到 200 天后：用例里常用的 days(3)~days(30) 必须落在
    已预置区间内，否则会踩 BUG-001（未配日历下单 500），本地残留数据会掩盖这个坑。
    """
    conn = pymysql.connect(host=DB["host"], port=DB["port"], user=DB["user"],
                           password=DB["password"], database=DB["database"], charset="utf8mb4")
    try:
        rows = [(pid, days(i), price, stock) for i in range(start_days, end_days)]
        with conn.cursor() as cur:
            cur.executemany(
                "INSERT INTO price_calendar(property_id, date, price, stock) VALUES(%s,%s,%s,%s)",
                rows,
            )
        conn.commit()
    finally:
        conn.close()


def make_property(landlord: Client, admin: Client, *, base_price: float = 300.0, approve: bool = True,
                  seed: bool = True) -> dict:
    """房东建房源（可选管理员审核通过），返回 {id, base_price, landlord_id}。

    seed=True 时预置 40~200 天后的日历（价格=base_price、库存 20）。
    不预置日历会踩到 BUG-001：下单时 deductStock 往 price_calendar 插行却不带 price，
    而该列 NOT NULL 无默认值 → HTTP 500。
    """
    payload = {
        "title": uid("QA房源_"),
        "description": "接口自动化测试房源",
        "province": "湖北省",
        "city": "武汉市",
        "district": "洪山区",
        "addressDetail": "测试路 1 号",
        "propertyType": 1,
        "maxGuests": 4,
        "bedroomCount": 2,
        "bedCount": 2,
        "bathroomCount": 1,
        "squareMeters": 88,
        "basePrice": base_price,
    }
    r = landlord.post("/api/landlord/properties", json=payload)
    assert r.code == 200, f"建房源失败：{r} {r.payload}"
    pid = r.data["id"]
    if approve:
        a = admin.put(f"/api/admin/properties/{pid}/audit?status=1&auditMsg=ok")
        assert a.code == 200, f"审核失败：{a} {a.payload}"
    if seed:
        _seed_calendar(pid, base_price)
    return {"id": pid, "base_price": base_price, "landlord_id": landlord.user_id}


@pytest.fixture()
def listing(landlord, admin) -> dict:
    return make_property(landlord, admin)


def set_calendar(landlord: Client, pid: int, day: str, price: float, stock: int) -> None:
    """设置某天价格与库存。

    走 SQL 而不是接口：updateCalendar 对同一天会再插一行（price_calendar 没有
    (property_id, date) 唯一约束，见 BUG-010），测试里用接口会造成同一天多行、
    扣库存时命中哪一行不确定。
    """
    conn = pymysql.connect(host=DB["host"], port=DB["port"], user=DB["user"],
                           password=DB["password"], database=DB["database"], charset="utf8mb4")
    try:
        with conn.cursor() as cur:
            cur.execute("DELETE FROM price_calendar WHERE property_id=%s AND date=%s", (pid, day))
            cur.execute(
                "INSERT INTO price_calendar(property_id, date, price, stock) VALUES(%s,%s,%s,%s)",
                (pid, day, price, stock),
            )
        conn.commit()
    finally:
        conn.close()


def create_order(client: Client, pid: int, check_in: str, check_out: str, guests: int = 1) -> Resp:
    """下订单。

    注意：服务端的订单号只有 4 位随机数（BUG-010），同一天订单多了会撞号，
    撞号时支付流水号重复又直接抛 500。这里对 500 做一次重试，属于测试侧的规避，
    不代表已修复——BUG-010 本身由 test_order_no_is_unique 跟踪。
    """
    for attempt in range(3):
        r = client.post(
            "/api/user/orders",
            json={"propertyId": pid, "checkInDate": check_in, "checkOutDate": check_out, "guestCount": guests},
        )
        if r.status != 500:
            return r
    return r


def pay_order(client: Client, oid: int) -> Resp:
    """支付；同样规避 BUG-010 引起的偶发 500（pay_no 与 order_no 同源）。"""
    r = client.post(f"/api/user/orders/{oid}/pay")
    if r.status == 500:
        r = client.post(f"/api/user/orders/{oid}/pay")
    return r
