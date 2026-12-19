"""Practice 6.6. Run integration cases against a separate test database."""
import os
from uuid import uuid4

import psycopg
import pytest
from fastapi.testclient import TestClient
from psycopg import sql
from psycopg.conninfo import make_conninfo
from pydantic import ValidationError

from app import db
from app.main import app, sha
from app.schemas import RatingInput, ReviewInput


@pytest.mark.parametrize("data,error", [
    ({"value": 1}, None),
    ({"value": 3}, None),
    ({"value": 5}, None),
    ({"value": 0}, "greater_than_equal"),
    ({"value": 6}, "less_than_equal"),
    ({"value": 2.5}, "int_type"),
    ({"value": "3"}, "int_type"),
    ({"value": True}, "int_type"),
    ({"value": None}, "int_type"),
    ({}, "missing"),
    ({"value": 2, "x": 1}, "extra_forbidden"),
], ids=[f"M1-{i:02}" for i in range(1, 12)])
def test_rating(data, error):
    if error is None:
        assert RatingInput(**data).model_dump() == data
    else:
        with pytest.raises(ValidationError) as exc:
            RatingInput(**data)
        assert [e["type"] for e in exc.value.errors()] == [error]


@pytest.mark.parametrize("data,result", [
    ({"text": "Я"}, "Я"),
    ({"text": "  Суп вкусный! "}, "Суп вкусный!"),
    ({"text": "а" * 2000}, "а" * 2000),
    ({"text": ""}, "too_short"),
    ({"text": "   "}, "too_short"),
    ({"text": "а" * 2001}, "too_long"),
    ({"text": 1}, "string_type"),
    ({"text": None}, "string_type"),
    ({}, "missing"),
    ({"text": "Да", "x": 1}, "extra_forbidden"),
], ids=[f"M2-{i:02}" for i in range(1, 11)])
def test_review(data, result):
    if result in ("Я", "Суп вкусный!", "а" * 2000):
        assert ReviewInput(**data).model_dump() == {"text": result}
    else:
        with pytest.raises(ValidationError) as exc:
            ReviewInput(**data)
        assert [e["type"] for e in exc.value.errors()] == [result]


@pytest.fixture(scope="module")
def schema(tmp_path_factory):
    base = os.getenv("PRACTICE_DATABASE_URL")
    if not base:
        pytest.skip("Set PRACTICE_DATABASE_URL for integration tests")
    name = "practice66_" + uuid4().hex
    ident = sql.Identifier(name)
    with psycopg.connect(base, autocommit=True) as admin:
        admin.execute(sql.SQL("CREATE SCHEMA {}").format(ident))
        try:
            with pytest.MonkeyPatch.context() as patch:
                url = make_conninfo(base, options="-csearch_path=" + name)
                patch.setattr(db, "DATABASE_URL", url)
                patch.setenv("PHOTO_DIR", str(tmp_path_factory.mktemp("pics")))
                patch.setenv("DATABASE_AUTO_INIT", "true")
                with TestClient(app) as client:
                    yield client
        finally:
            admin.execute(sql.SQL("DROP SCHEMA {} CASCADE").format(ident))


@pytest.fixture
def api(schema):
    with db.connect() as conn:
        conn.execute("TRUNCATE users RESTART IDENTITY CASCADE")
        for login in ("A", "B", "C"):
            conn.execute("INSERT INTO users(login,name,password_hash) "
                         "VALUES (%s,%s,'unused')", (login, login))
            conn.execute("INSERT INTO sessions(token_hash,user_id) "
                         "SELECT %s,id FROM users WHERE login=%s",
                         (sha(login), login))
        conn.execute("INSERT INTO recipes(author_id,title,category,"
                     "minutes,servings) VALUES (1,'Суп','Супы',10,2)")
    return schema


def execute(query):
    with db.connect() as conn:
        cur = conn.execute(query)
        if cur.description:
            return [tuple(r.values()) for r in cur.fetchall()]


def check(response, status, expected):
    assert response.status_code == status, response.text
    data = response.json()
    assert (data["code"] if status >= 400 else data) == expected


def headers(user):
    return {"Authorization": "Bearer " + user} if user else {}


@pytest.mark.parametrize("user,rid,value,status,error", [
    ("B", 1, 5, 200, None),
    ("B", 1, 1, 200, None),
    ("A", 1, 3, 403, "own_recipe"),
    ("B", 9, 3, 404, "not_found"),
    ("", 1, 3, 401, "unauthorized"),
    ("B", 1, 6, 422, "validation_error"),
], ids=[f"I1-{i:02}" for i in range(1, 7)])
def test_rate(api, user, rid, value, status, error):
    path = f"/recipes/{rid}/rating"
    if value == 1:
        for who, score in [("B", 5), ("C", 3)]:
            check(api.put(path, headers=headers(who), json={"value": score}),
                  200, {"value": score})
        assert execute("SELECT avg(value) FROM ratings") == [(4,)]
    response = api.put(path, headers=headers(user), json={"value": value})
    check(response, status, error or {"value": value})
    rows = execute("SELECT user_id,value FROM ratings ORDER BY user_id")
    assert rows == ([] if error else [(2, 5)] if value == 5 else [(2, 1), (3, 3)])
    assert execute("SELECT * FROM reviews") == []


@pytest.mark.parametrize("user,rid,mode,status,error", [
    ("B", 1, "new", 201, None),
    ("B", 1, "rated", 201, None),
    ("A", 1, "own", 403, "own_recipe"),
    ("B", 9, "missing", 404, "not_found"),
    ("", 1, "guest", 401, "unauthorized"),
    ("B", 1, "blank", 422, "validation_error"),
    ("B", 1, "no_key", 400, "idempotency_required"),
    ("B", 1, "repeat", 201, None),
    ("B", 1, "conflict", 409, "idempotency_conflict"),
    ("B", 1, "duplicate", 409, "review_exists"),
], ids=[f"I2-{i:02}" for i in range(1, 11)])
def test_add(api, user, rid, mode, status, error):
    path = f"/recipes/{rid}/reviews"
    h = headers(user)
    if mode != "no_key":
        h["Idempotency-Key"] = "review01"
    if mode == "rated":
        execute("INSERT INTO ratings(user_id,recipe_id,value) VALUES(2,1,1)")
    prior = mode in ("repeat", "conflict", "duplicate")
    body = {"text": "  Вкусно  "}
    if prior:
        check(api.post(path, headers=h, json=body), 201, {"id": 1})
    if mode == "duplicate":
        h["Idempotency-Key"] = "review02"
    if mode in ("blank", "conflict"):
        body["text"] = " " if mode == "blank" else "Иначе"
    check(api.post(path, headers=h, json=body), status, error or {"id": 1})
    rows = execute("SELECT id,author_id,recipe_id,text FROM reviews")
    assert rows == ([(1, 2, 1, "Вкусно")] if prior or not error else [])
    scores = execute("SELECT user_id,value FROM ratings")
    assert scores == ([(2, 1)] if mode == "rated" else [])


@pytest.fixture
def saved(api):
    execute("INSERT INTO reviews(author_id,recipe_id,text) "
            "VALUES(2,1,'Суп')")
    execute("INSERT INTO reactions(user_id,review_id,value) VALUES(3,1,1)")
    return api


@pytest.mark.parametrize("user,rid,text,status,error", [
    ("B", 1, " Новый ", 200, None),
    ("C", 1, "Новый", 403, "forbidden"),
    ("B", 9, "Новый", 404, "not_found"),
    ("", 1, "Новый", 401, "unauthorized"),
    ("B", 1, " ", 422, "validation_error"),
], ids=[f"I3-{i:02}" for i in range(1, 6)])
def test_edit(saved, user, rid, text, status, error):
    response = saved.put(f"/reviews/{rid}", headers=headers(user),
                         json={"text": text})
    check(response, status, error or {"id": 1})
    rows = execute("SELECT id,author_id,recipe_id,text FROM reviews")
    assert rows == [(1, 2, 1, "Суп" if error else "Новый")]
    assert execute("SELECT value FROM reactions") == [(1,)]


@pytest.mark.parametrize("user,rid,status,error", [
    ("B", 1, 200, None),
    ("C", 1, 403, "forbidden"),
    ("B", 9, 404, "not_found"),
    ("", 1, 401, "unauthorized"),
], ids=[f"I4-{i:02}" for i in range(1, 5)])
def test_delete(saved, user, rid, status, error):
    response = saved.delete(f"/reviews/{rid}", headers=headers(user))
    check(response, status, error or {"ok": True})
    assert execute("SELECT id FROM reviews") == ([(1,)] if error else [])
    reactions = execute("SELECT review_id FROM reactions")
    assert reactions == ([(1,)] if error else [])


ACCOUNT = dict(login="Chef_1", name=" Анна ", password="Recipe26")


def signup(api):
    r = api.post("/auth/register", json=ACCOUNT)
    assert r.status_code == 201
    return r.json()["token"]


@pytest.mark.parametrize("change,status", [
    ({}, 201),
    (dict(login="abc", name="Ян"), 201),
    (dict(login="z"*30, name="А"*50, password="x"*64), 201),
    (dict(login="ab"), 422),
    (dict(login="a"*31), 422),
    (dict(login="шеф"), 422),
    (dict(login="a b"), 422),
    (dict(name=" Я "), 422),
    (dict(name="Я"*51), 422),
    (dict(password="p"*7), 422),
    (dict(password="p"*65), 422),
    (dict(login="CHEF_1"), 409),
], ids=[f"I5-{i:02}" for i in range(1, 13)])
def test_register(api, change, status):
    if status == 409:
        signup(api)
    body = ACCOUNT | change
    r = api.post("/auth/register", json=body)
    if status == 201:
        assert r.status_code == 201
        token = r.json()["token"]
        profile = r.json()["user"]
        assert profile["login"] == body["login"].lower()
        assert profile["name"] == body["name"].strip()
        assert "password_hash" not in profile
        assert api.get("/me", headers=headers(token)).json() == profile
        stored = execute("SELECT password_hash FROM users WHERE id=4")[0][0]
        assert stored != body["password"] and stored.startswith("$argon2")
    else:
        check(r, status, "login_taken" if status == 409 else "validation_error")
    n = 3 if status == 422 else 4
    for table in ("users", "sessions"):
        assert execute(f"SELECT count(*) FROM {table}") == [(n,)]


@pytest.mark.parametrize("login,pwd,status", [
    ("chef_1", "Recipe26", 200),
    (" CHEF_1 ", "Recipe26", 200),
    ("chef_1", "wrong", 401),
    ("nobody", "Recipe26", 401),
    ("x"*31, "Recipe26", 422),
    ("chef_1", "x"*65, 422),
], ids=[f"I6-{i:02}" for i in range(1, 7)])
def test_login(api, login, pwd, status):
    old = signup(api)
    r = api.post("/auth/login", json=dict(login=login, password=pwd))
    if status == 200:
        assert r.status_code == 200
        token = r.json()["token"]
        assert old != token and r.json()["user"]["id"] == 4
        assert api.get("/me", headers=headers(token)).json()["id"] == 4
    else:
        code = "invalid_credentials" if status == 401 else "validation_error"
        check(r, status, code)
    count = execute("SELECT count(*) FROM sessions WHERE user_id=4")
    assert count == [(2 if status == 200 else 1,)]


@pytest.mark.parametrize("token,status", [
    ("B", 200), ("unknown", 401), ("", 401), ("expired", 401),
], ids=[f"I7-{i:02}" for i in range(1, 5)])
def test_logout(api, token, status):
    if token == "expired":
        execute("UPDATE sessions SET expires_at=now() WHERE user_id=2")
        token = "B"
    r = api.post("/auth/logout", headers=headers(token))
    check(r, status, {"ok": True} if status == 200 else "unauthorized")
    check(api.get("/me", headers=headers(token)), 401, "unauthorized")
    assert api.get("/me", headers=headers("C")).json()["id"] == 3
    assert execute("SELECT count(*) FROM sessions") == [(2 if status == 200 else 3,)]


def soup():
    return dict(title="Проверочный суп", category="Супы", minutes=25,
                servings=4, ingredients=[
                    dict(name="Вода", amount="1,5", unit="л"),
                    dict(name="Чечевица", amount=100, unit="г")],
                steps=["Промыть", "Варить"])


@pytest.mark.parametrize("mode,status,code", [
    ("new", 201, None),
    ("repeat", 201, None),
    ("changed", 409, "idempotency_conflict"),
    ("guest", 401, "unauthorized"),
    ("no_key", 400, "idempotency_required"),
    ("short", 400, "idempotency_required"),
    ("long", 400, "idempotency_required"),
    ("max_key", 201, None),
    ("steps", 422, "validation_error"),
    ("ingredients", 422, "validation_error"),
    ("minutes", 422, "validation_error"),
    ("photo", 404, "not_found"),
    ("foreign", 403, "forbidden"),
], ids=[f"I8-{i:02}" for i in range(1, 14)])
def test_create(api, mode, status, code):
    h = headers("" if mode == "guest" else "B")
    if mode != "no_key":
        length = {"short": 7, "long": 129, "max_key": 128}.get(mode, 8)
        h["Idempotency-Key"] = "r"*length
    body = soup()
    if mode in ("repeat", "changed"):
        check(api.post("/recipes", json=body, headers=h), 201, {"id": 2})
        if mode == "changed":
            body["title"] = "Другой суп"
    if mode in ("steps", "ingredients", "minutes"):
        body[mode] = 0 if mode == "minutes" else []
    if mode in ("photo", "foreign"):
        body["image_id"] = str(uuid4())
        if mode == "foreign":
            with db.connect() as conn:
                conn.execute("INSERT INTO images(id,owner_id,mime,sha256) "
                             "VALUES(%s,1,'image/png','demo')", (body["image_id"],))
    r = api.post("/recipes", json=body, headers=h)
    check(r, status, code or {"id": 2})
    ok = status == 201 or mode == "changed"
    for table, n in [("operations", 1), ("recipe_steps", 2),
                     ("recipe_ingredients", 2)]:
        assert execute(f"SELECT count(*) FROM {table}") == [(n if ok else 0,)]
    assert execute("SELECT count(*) FROM recipes") == [(2 if ok else 1,)]
    if ok:
        card = api.get("/recipes/2").json()
        expected = soup()
        expected["ingredients"][0]["amount"] = 1.5
        assert all(card[k] == v for k, v in expected.items())
        assert card["author_id"] == 2


@pytest.mark.parametrize("user,rid,repeat,status", [
    ("B", 1, False, 200), ("B", 1, True, 200),
    ("", 1, False, 401), ("B", 9, False, 404),
], ids=[f"I9-{i:02}" for i in range(1, 5)])
def test_favorite(api, user, rid, repeat, status):
    path = f"/recipes/{rid}/favorite"
    if repeat:
        check(api.put(path, headers=headers(user)), 200, {"favorite": True})
    r = api.put(path, headers=headers(user))
    expected = {200: {"favorite": True}, 401: "unauthorized", 404: "not_found"}
    check(r, status, expected[status])
    assert execute("SELECT user_id FROM favorites") == ([(2,)] if status == 200 else [])
    for who in ("B", "C"):
        data = api.get("/recipes?favorites=true", headers=headers(who)).json()
        assert data["total"] == int(who == "B" and status == 200)


@pytest.mark.parametrize("user,rid,exists,status", [
    ("B", 1, True, 200), ("B", 1, False, 200),
    ("B", 9, True, 200), ("", 1, True, 401),
], ids=[f"J1-{i:02}" for i in range(1, 5)])
def test_unfavorite(api, user, rid, exists, status):
    execute("INSERT INTO favorites VALUES(3,1)")
    if exists:
        execute("INSERT INTO favorites VALUES(2,1)")
    r = api.delete(f"/recipes/{rid}/favorite", headers=headers(user))
    check(r, status, {"favorite": False} if status == 200 else "unauthorized")
    remains = exists and (rid != 1 or status == 401)
    rows = execute("SELECT user_id FROM favorites ORDER BY user_id")
    assert rows == ([(2,), (3,)] if remains else [(3,)])


FILTER = dict(q="СУП", category="Супы", ingredient=" ЧЕЧЕВИЦА ")


@pytest.mark.parametrize("params,user,expected", [
    (dict(FILTER, max_minutes=30), "", [2]),
    (dict(FILTER, max_minutes=15), "", []),
    (dict(FILTER, ingredient="", max_minutes=30), "", [2, 1]),
    (dict(q="я"*99), "", []),
    (dict(q="я"*100), "", []),
    (dict(q="я"*101), "", 422),
    (dict(ingredient="я"*99), "", []),
    (dict(ingredient="я"*100), "", []),
    (dict(ingredient="я"*101), "", 422),
    (dict(category="Другое"), "", 422),
    (dict(max_minutes=45), "", 422),
    (dict(page=0), "", 422),
    (dict(mine=True), "", 401),
    (dict(favorites=True), "", 401),
    (dict(mine=True), "A", [1]),
    (dict(favorites=True), "C", [2]),
    (dict(q="%"), "", []),
    (dict(q="_"), "", []),
    (dict(page=1), "", list(range(22, 2, -1))),
    (dict(page=2), "", [2, 1]),
    (dict(max_minutes=60), "", [2, 1]),
], ids=[f"J2-{i:02}" for i in range(1, 22)])
def test_catalog(api, params, user, expected):
    h = headers("B") | {"Idempotency-Key": "soup0001"}
    check(api.post("/recipes", json=soup(), headers=h), 201, {"id": 2})
    execute("INSERT INTO favorites VALUES(3,2)")
    paging = bool(params.get("page"))
    if paging:
        execute("INSERT INTO recipes(author_id,title,category,minutes,servings) "
                "SELECT 1,'Суп','Супы',10,1 FROM generate_series(1,20)")
    r = api.get("/recipes", params=params, headers=headers(user))
    if isinstance(expected, int):
        check(r, expected, "unauthorized" if expected == 401 else "validation_error")
        for field in ("q", "ingredient"):
            if field in params:
                assert r.json()["fields"]["query." + field] == "Не более 100 символов"
    else:
        assert r.status_code == 200
        data = r.json()
        assert [x["id"] for x in data["items"]] == expected
        assert data["total"] == (22 if paging else len(expected))
        assert data["page"] == params.get("page", 1)
        assert data["has_more"] == (params.get("page") == 1)
        assert all("description" not in x for x in data["items"])
