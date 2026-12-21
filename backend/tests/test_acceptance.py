import io
import time
from concurrent.futures import ThreadPoolExecutor
from secrets import token_urlsafe
from uuid import uuid4
import psycopg
import pytest
from fastapi.testclient import TestClient
from PIL import Image
from app import db as dbmod
from app.main import app, hasher
from app.seed import seed

DEMO_PASSWORD = token_urlsafe(24)

def key(): return {'Idempotency-Key':str(uuid4())}

@pytest.fixture(scope='session',autouse=True)
def isolated_database(tmp_path_factory):
    base=dbmod.DATABASE_URL
    schema='acceptance_'+uuid4().hex
    from psycopg import sql
    with psycopg.connect(base,autocommit=True) as db: db.execute(sql.SQL('CREATE SCHEMA {}').format(sql.Identifier(schema)))
    try:
        dbmod.DATABASE_URL=base+('?options=-csearch_path%3D'+schema)
        with pytest.MonkeyPatch.context() as environment:
            environment.setenv("PHOTO_DIR", str(tmp_path_factory.mktemp("photos")))
            with TestClient(app) as c:
                seed(True, demo_password=DEMO_PASSWORD)
                yield c
    finally:
        dbmod.DATABASE_URL=base
        with psycopg.connect(base,autocommit=True) as db: db.execute(sql.SQL('DROP SCHEMA {} CASCADE').format(sql.Identifier(schema)))

@pytest.fixture
def c(isolated_database): return isolated_database

def token(c,login):
    r=c.post('/auth/login',json={'login':login,'password':DEMO_PASSWORD})
    assert r.status_code==200,r.text
    return {'Authorization':'Bearer '+r.json()['token']}

@pytest.fixture
def a(c): return token(c,'anna')
@pytest.fixture
def m(c): return token(c,'mikhail')
@pytest.fixture
def i(c): return token(c,'ivan')

def recipe_data():
    return dict(title='Проверочный рецепт',description='',category='Супы',minutes=25,servings=4,
      ingredients=[dict(name='Вода',amount='1,5',unit='л')],steps=['Доведите до кипения.'])

def group_ids(c,a):
    gs=c.get('/groups',headers=a).json()
    return next(g['id'] for g in gs if g['owner_id']==1),next(g['id'] for g in gs if g['owner_id']==2)

def test_catalog_search_pagination_performance(c):
    for _ in range(10):
        start=time.monotonic();r=c.get('/recipes');assert time.monotonic()-start<3
        assert r.status_code==200 and len(r.json()['items'])==20
    first=c.get('/recipes').json();second=c.get('/recipes?page=2').json()
    assert first['total']==200 and not ({r['id'] for r in first['items']}&{r['id'] for r in second['items']})
    results=c.get('/recipes',params={'q':'  СУП  ','category':'Супы','max_minutes':30}).json()['items']
    assert results and all('суп' in r['title'].lower() and r['minutes']<=30 and r['category']=='Супы' for r in results)
    assert c.get('/recipes?q=%25').json()['total']==0

def test_registration_password_hash_and_revocation(c):
    data={'login':'New_User','name':' Новый пользователь ','password':' spaced password '}
    r=c.post('/auth/register',json=data);assert r.status_code==201
    h={'Authorization':'Bearer '+r.json()['token']}
    assert c.post('/auth/register',json=data).status_code==409
    assert c.post('/auth/login',json={'login':'new_user','password':'spaced password'}).status_code==401
    with dbmod.connect() as db:
        ph=db.execute("SELECT password_hash FROM users WHERE login='new_user'").fetchone()['password_hash']
        assert ph.startswith('$argon2id$v=19$m=65536,t=3,p=4$') and hasher.verify(ph,' spaced password ')
    assert c.post('/auth/logout',headers=h).status_code==200
    assert c.get('/me',headers=h).status_code==401

def test_recipe_create_retry_edit_and_access(c,a,m):
    h=a|key();data=recipe_data()
    r=c.post('/recipes',headers=h,json=data);assert r.status_code==201,r.text
    rid=r.json()['id'];assert c.post('/recipes',headers=h,json=data).json()['id']==rid
    data['title']='Другое название'
    assert c.post('/recipes',headers=h,json=data).status_code==409
    assert c.put(f'/recipes/{rid}',headers=m,json=data).status_code==403
    assert c.put(f'/recipes/{rid}',headers=a,json=data).status_code==200
    assert c.get(f'/recipes/{rid}').json()['ingredients'][0]['amount']==1.5

def test_recipe_details_keep_order_after_full_replacement(c,a):
    data=recipe_data()
    data['ingredients'].append(dict(name='Мука',amount=2,unit='кг'))
    data['steps'].append('Добавьте муку.')
    rid=c.post('/recipes',headers=a|key(),json=data).json()['id']
    url=f'/recipes/{rid}'
    assert [item['name'] for item in c.get(url).json()['ingredients']]==['Вода','Мука']
    assert c.get(url).json()['steps']==data['steps']
    data['ingredients'].reverse()
    data['steps']=['Новая инструкция.']
    assert c.put(url,headers=a,json=data).status_code==200
    updated=c.get(url).json()
    assert [item['name'] for item in updated['ingredients']]==['Мука','Вода']
    assert updated['steps']==data['steps']
    with dbmod.connect() as db:
        assert db.execute('SELECT position FROM recipe_steps WHERE recipe_id=%s',(rid,)).fetchall()==[{'position':1}]

def test_validation_and_atomicity(c,a):
    before=c.get('/recipes').json()['total']
    data=recipe_data();data['steps']=[]
    assert c.post('/recipes',headers=a|key(),json=data).status_code==422
    data=recipe_data();data['ingredients'][0]['amount']=0
    assert c.post('/recipes',headers=a|key(),json=data).status_code==422
    assert c.get('/recipes').json()['total']==before
    assert c.post('/recipes',headers=a,json=recipe_data()).status_code==400

def test_rating_review_independence_and_owner_rules(c,a,m,i):
    rid=c.post('/recipes',headers=a|key(),json=recipe_data()).json()['id']
    assert c.put(f'/recipes/{rid}/rating',headers=a,json={'value':5}).status_code==403
    assert c.post(f'/recipes/{rid}/reviews',headers=a|key(),json={'text':'Свой'}).status_code==403
    for value in [5,3]: assert c.put(f'/recipes/{rid}/rating',headers=m,json={'value':value}).status_code==200
    detail=c.get(f'/recipes/{rid}').json();assert detail['rating']==3 and detail['rating_count']==1
    h=m|key();r=c.post(f'/recipes/{rid}/reviews',headers=h,json={'text':'Хороший рецепт'});assert r.status_code==201
    review=r.json()['id'];assert c.post(f'/recipes/{rid}/reviews',headers=h,json={'text':'Хороший рецепт'}).json()['id']==review
    assert c.post(f'/recipes/{rid}/reviews',headers=m|key(),json={'text':'Второй'}).status_code==409
    assert c.post(f'/reviews/{review}/reaction',headers=m,json={'value':1}).status_code==403
    for value,expected in [(1,1),(-1,-1),(-1,None)]:
        assert c.post(f'/reviews/{review}/reaction',headers=i,json={'value':value}).json()['value']==expected
    assert c.put(f'/reviews/{review}',headers=i,json={'text':'Чужой'}).status_code==403
    c.post(f'/reviews/{review}/reaction',headers=i,json={'value':1})
    assert c.delete(f'/reviews/{review}',headers=m).status_code==200
    with dbmod.connect() as db: assert db.execute('SELECT count(*) AS n FROM reactions WHERE review_id=%s',(review,)).fetchone()['n']==0
    assert c.get(f'/recipes/{rid}').json()['rating']==3

def test_favorites_are_server_side_and_unique(c,a):
    for _ in range(2): assert c.put('/recipes/1/favorite',headers=a).status_code==200
    assert len(c.get('/recipes?favorites=true',headers=a).json()['items'])==1
    c.delete('/recipes/1/favorite',headers=a)
    assert c.get('/recipes?favorites=true',headers=a).json()['items']==[]
    assert c.get('/recipes?favorites=true').status_code==401

def test_privacy_including_excluded_author(c,a,i):
    gid,_=group_ids(c,a);g=c.get(f'/groups/{gid}',headers=a).json();did=g['dishes'][0]['id']
    d=c.get(f'/dishes/{did}',headers=a).json();aid=d['attempts'][0]['id']
    assert d['attempts'][0]['author_id']==4
    for path in [f'/groups/{gid}',f'/dishes/{did}',f'/attempts/{aid}']:
        assert c.get(path,headers=i).status_code==404
        assert c.get(path).status_code==401
    assert c.get('/groups',headers=i).json()==[]

def test_expired_group_readable_and_no_writes(c,a,m):
    _,gid=group_ids(c,a);g=c.get(f'/groups/{gid}',headers=a).json()
    assert not g['writable']
    assert c.post(f'/groups/{gid}/dishes',headers=a|key(),json={'title':'Запрещённое блюдо'}).status_code==403
    assert c.post('/groups',headers=m|key(),json={'title':'Новая группа'}).status_code==403
    did=g['dishes'][0]['id']
    data=recipe_data();data['note']='Результат'
    assert c.post(f'/dishes/{did}/attempts',headers=a|key(),json=data).status_code==403

def test_subscription_activate_extend_expire(c,i):
    first=c.post('/subscription/activate',headers=i).json()
    second=c.post('/subscription/activate',headers=i).json()
    from datetime import datetime
    assert (datetime.fromisoformat(second['subscription_until'])-datetime.fromisoformat(first['subscription_until'])).days==30
    assert c.post('/subscription/expire',headers=i).json()['subscription_active'] is False

def test_invitations_membership_and_immediate_revocation(c,a,i):
    gid,_=group_ids(c,a)
    invitation=c.get('/invitations',headers=i).json()[0]['id']
    assert c.post(f'/invitations/{invitation}/answer',headers=a,json={'accept':True}).status_code==404
    assert c.post(f'/invitations/{invitation}/answer',headers=i,json={'accept':True}).status_code==200
    assert c.get(f'/groups/{gid}',headers=i).status_code==200
    assert c.post(f'/groups/{gid}/leave',headers=a).status_code==403
    assert c.post(f'/groups/{gid}/invitations',headers=a,json={'login':'ivan'}).status_code==409
    assert c.post(f'/groups/{gid}/invitations',headers=i,json={'login':'olga'}).status_code==403
    assert c.delete(f'/groups/{gid}/members/4',headers=a).status_code==200
    assert c.get(f'/groups/{gid}',headers=i).status_code==404
    inv=c.post(f'/groups/{gid}/invitations',headers=a,json={'login':'ivan'}).json()['id']
    assert c.post(f'/invitations/{inv}/answer',headers=i,json={'accept':False}).status_code==200
    assert c.get(f'/groups/{gid}',headers=i).status_code==404

def test_immutable_attempts_snapshot_and_parent(c,a,m):
    gid,_=group_ids(c,a);did=c.get(f'/groups/{gid}',headers=a).json()['dishes'][0]['id']
    old=c.get(f'/dishes/{did}',headers=a).json()['attempts'][0]['id']
    original=c.get(f'/attempts/{old}',headers=a).json()
    data=recipe_data();data.update(note='Уменьшили воду',parent_id=old)
    h=m|key();new=c.post(f'/dishes/{did}/attempts',headers=h,json=data)
    assert new.status_code==201,new.text
    assert c.post(f'/dishes/{did}/attempts',headers=h,json=data).json()==new.json()
    saved=c.get(f"/attempts/{new.json()['id']}",headers=a).json()
    assert saved['author_id']==2 and saved['parent_id']==old and saved['number']==4
    assert c.get(f'/attempts/{old}',headers=a).json()==original
    assert c.put(f'/attempts/{old}',headers=a,json=data).status_code==405
    with pytest.raises(psycopg.Error):
        with dbmod.connect() as db: db.execute('UPDATE attempts SET note=%s WHERE id=%s',('overwrite',old))

def test_concurrent_attempt_numbering_and_retry(c,a):
    gid,_=group_ids(c,a);did=c.get(f'/groups/{gid}',headers=a).json()['dishes'][0]['id']
    data=recipe_data();data['note']='Параллельная попытка'
    def send(_): return c.post(f'/dishes/{did}/attempts',headers=a|key(),json=data).json()
    with ThreadPoolExecutor(max_workers=4) as pool: results=list(pool.map(send,range(4)))
    assert len({r['number'] for r in results})==4
    h=a|key()
    with ThreadPoolExecutor(max_workers=3) as pool: same=list(pool.map(lambda _:c.post('/recipes',headers=h,json=recipe_data()).json(),range(3)))
    assert len({r['id'] for r in same})==1

def test_parent_from_another_dish_rejected(c,a):
    gid,_=group_ids(c,a);did=c.get(f'/groups/{gid}',headers=a).json()['dishes'][0]['id']
    other=c.post(f'/groups/{gid}/dishes',headers=a|key(),json={'title':'Другое блюдо'}).json()['id']
    aid=c.get(f'/dishes/{did}',headers=a).json()['attempts'][0]['id']
    data=recipe_data();data.update(note='Неверная связь',parent_id=aid)
    assert c.post(f'/dishes/{other}/attempts',headers=a|key(),json=data).status_code==422
    assert c.get(f'/dishes/{other}',headers=a).json()['attempts']==[]

def test_photo_validation_and_protected_download(c,a,i):
    buf=io.BytesIO();Image.new('RGB',(10,10),'green').save(buf,format='PNG');raw=buf.getvalue()
    gid,_=group_ids(c,a)
    r=c.post(f'/images?group_id={gid}',headers=a,files={'file':('test.png',raw,'image/png')});assert r.status_code==201,r.text
    iid=r.json()['id']
    assert c.get(f'/images/{iid}',headers=a).content==raw
    assert c.get(f'/images/{iid}',headers=i).status_code==404
    assert c.get(f'/images/{iid}').status_code==401
    data=recipe_data();data['image_id']=iid
    assert c.post('/recipes',headers=a|key(),json=data).status_code==403
    assert c.post('/images',headers=a,files={'file':('bad.png',b'not a photo','image/png')}).status_code==422
    assert c.post('/images',headers=a,files={'file':('huge.png',b'0'*5242881,'image/png')}).status_code==422

def test_failure_after_insert_rolls_back_everything(c,a,monkeypatch):
    from app import main
    original=main.operation
    before=c.get('/recipes').json()['total']
    h=a|key()
    def interrupted(db,uid,key,scope,body,action):
        def create_then_fail():
            action()
            raise main.Problem(503,'injected_failure','Тестовый сбой до фиксации транзакции')
        return original(db,uid,key,scope,body,create_then_fail)
    monkeypatch.setattr(main,'operation',interrupted)
    assert c.post('/recipes',headers=h,json=recipe_data()).status_code==503
    assert c.get('/recipes').json()['total']==before
    monkeypatch.setattr(main,'operation',original)
    assert c.post('/recipes',headers=h,json=recipe_data()).status_code==201
    assert c.get('/recipes').json()['total']==before+1


@pytest.mark.parametrize("field", ["q", "ingredient"])
@pytest.mark.parametrize("letter", ["x", "я", "🍲"])
@pytest.mark.parametrize("size", [99, 100, 101])
def test_search_length_in_unicode(c, field, letter, size):
    response = c.get("/recipes", params={field: "  " + letter * size + "  "})
    if size <= 100:
        assert response.status_code == 200 and response.json()["total"] == 0
    else:
        assert response.status_code == 422
        assert response.json() == {
            "code": "validation_error", "message": "Проверьте заполнение полей",
            "fields": {f"query.{field}": "Не более 100 символов"},
        }


def test_ingredient_filter_intersection_and_pages(c, a):
    def create(title, ingredient, minutes=25, category="Супы"):
        data = recipe_data()
        data.update(title=title, category=category, minutes=minutes)
        data["ingredients"].append({"name": ingredient, "amount": 1, "unit": "г"})
        response = c.post("/recipes", headers=a | key(), json=data)
        assert response.status_code == 201
        return response.json()["id"]

    def found(**params):
        response = c.get("/recipes", params=params)
        assert response.status_code == 200
        result = response.json()
        return result, [item["id"] for item in result["items"]]

    match = create("Ф08 Проверочный суп", "Чечевица")
    fast = create("Ф08 Быстрый суп", "Горох", 15)
    salad = create("Ф08 Салат", "Томат", 30, "Салаты")
    gid, _ = group_ids(c, a)
    did = c.get(f"/groups/{gid}", headers=a).json()["dishes"][0]["id"]
    private = recipe_data()
    private.update(title="Ф08 Приватный суп", note="Проверка приватности")
    private["ingredients"][0]["name"] = "Чечевица"
    assert c.post(f"/dishes/{did}/attempts", headers=a | key(), json=private).status_code == 201
    assert found(q="Ф08")[1] == [salad, fast, match]
    assert found(q=" ф08 ", ingredient=" ЧЕЧЕВ ")[1] == [match]
    assert found(q="Ф08", ingredient="ЧЕЧЕВ", category="Супы", max_minutes=30)[1] == [match]
    assert found(q="Ф08", ingredient="ЧЕЧЕВ", category="Супы", max_minutes=15)[1] == []
    assert found(q="Ф08", ingredient="ЧЕЧЕВ", category="Салаты")[1] == []
    assert found(q="Ф08", ingredient="   ", category="Супы", max_minutes=15)[1] == [fast]
    assert found(q="Ф08", ingredient="%")[1] == []
    ids = [create(f"Ф08 Страница {i}", "Гречка") for i in range(22)]
    first, a_ids = found(q="Ф08 Страница", ingredient="ГРЕЧ", page=1)
    second, b_ids = found(q="Ф08 Страница", ingredient="ГРЕЧ", page=2)
    assert first["total"] == second["total"] == 22
    assert first["has_more"] and not second["has_more"]
    assert len(a_ids) == 20 and len(b_ids) == 2 and a_ids + b_ids == ids[::-1]


def test_legacy_photo_migration_and_backup(c, a, i, tmp_path, monkeypatch):
    from app.photo_backup import export_photos, import_photos, verify_photos
    from app.photos import digest, photo_path
    from uuid import UUID
    public = io.BytesIO()
    private = io.BytesIO()
    Image.new("RGB", (10, 10), "green").save(public, format="PNG")
    Image.new("RGB", (10, 10), "blue").save(private, format="PNG")
    gid, _ = group_ids(c, a)
    did = c.get(f"/groups/{gid}", headers=a).json()["dishes"][0]["id"]
    images = []
    for data, url in [(public, "/images"), (private, f"/images?group_id={gid}")]:
        r = c.post(url, headers=a, files={"file": ("test.png", data.getvalue(), "image/png")})
        assert r.status_code == 201
        images.append(UUID(r.json()["id"]))
    data = recipe_data() | {"image_id": str(images[0])}
    recipe = c.post("/recipes", headers=a | key(), json=data).json()["id"]
    data = recipe_data() | {"image_id": str(images[1]), "note": "Старое фото"}
    attempt = c.post(f"/dishes/{did}/attempts", headers=a | key(), json=data).json()["id"]

    with dbmod.connect() as db:
        db.execute("ALTER TABLE images ADD COLUMN data BYTEA")
        for item in db.execute("SELECT id FROM images").fetchall():
            path = photo_path(item["id"])
            db.execute("UPDATE images SET data=%s WHERE id=%s", (path.read_bytes(), item["id"]))
            path.unlink()
        db.execute("ALTER TABLE images DROP COLUMN sha256")
        db.execute("ALTER TABLE images ALTER COLUMN data SET NOT NULL")

    def verify():
        assert c.get(f"/recipes/{recipe}").json()["image_id"] == str(images[0])
        assert c.get(f"/attempts/{attempt}", headers=a).json()["image_id"] == str(images[1])
        assert c.get(f"/images/{images[0]}").content == public.getvalue()
        assert c.get(f"/images/{images[1]}", headers=a).content == private.getvalue()
        assert c.get(f"/images/{images[1]}").status_code == 401
        assert c.get(f"/images/{images[1]}", headers=i).status_code == 404
        return [digest(photo_path(image_id).read_bytes()) for image_id in images]

    dbmod.initialize()
    migrated = verify()
    dbmod.initialize()
    assert verify() == migrated == [digest(public.getvalue()), digest(private.getvalue())]
    bundle = tmp_path / "bundle"
    bundle.mkdir()
    export_photos(bundle)
    monkeypatch.setenv("PHOTO_DIR", str(tmp_path / "restored"))
    import_photos(bundle)
    photo_path(images[0]).write_bytes(b"damaged file")
    assert c.get(f"/images/{images[0]}").status_code == 500
    import_photos(bundle)
    assert verify_photos() >= 2
    assert verify() == migrated
    print({"photo_ids": [str(image_id) for image_id in images], "sha256_before": migrated,
           "sha256_after_migration": migrated, "sha256_after_import": migrated})

