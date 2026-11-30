CREATE TABLE IF NOT EXISTS users (
 id BIGSERIAL PRIMARY KEY, login TEXT NOT NULL UNIQUE, name TEXT NOT NULL,
 password_hash TEXT NOT NULL, subscription_until TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS sessions (
 token_hash TEXT PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
 expires_at TIMESTAMPTZ NOT NULL DEFAULT now() + interval '30 days'
);
CREATE TABLE IF NOT EXISTS groups (
 id BIGSERIAL PRIMARY KEY, owner_id BIGINT NOT NULL REFERENCES users(id),
 title TEXT NOT NULL, description TEXT NOT NULL DEFAULT '', created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS memberships (
 group_id BIGINT NOT NULL REFERENCES groups(id), user_id BIGINT NOT NULL REFERENCES users(id),
 PRIMARY KEY(group_id,user_id)
);
CREATE TABLE IF NOT EXISTS invitations (
 id BIGSERIAL PRIMARY KEY, group_id BIGINT NOT NULL REFERENCES groups(id),
 sender_id BIGINT NOT NULL REFERENCES users(id), recipient_id BIGINT NOT NULL REFERENCES users(id),
 status TEXT NOT NULL DEFAULT 'pending' CHECK(status IN ('pending','accepted','declined')),
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS pending_invitation ON invitations(group_id,recipient_id) WHERE status='pending';
CREATE TABLE IF NOT EXISTS images (
 id UUID PRIMARY KEY, owner_id BIGINT NOT NULL REFERENCES users(id), group_id BIGINT REFERENCES groups(id),
 mime TEXT NOT NULL, sha256 TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS recipe_categories (
 name TEXT PRIMARY KEY
);
INSERT INTO recipe_categories(name)
VALUES ('Завтраки'), ('Супы'), ('Основные блюда'), ('Салаты'), ('Десерты'), ('Напитки')
ON CONFLICT DO NOTHING;
CREATE TABLE IF NOT EXISTS recipes (
 id BIGSERIAL PRIMARY KEY, author_id BIGINT NOT NULL REFERENCES users(id), title TEXT NOT NULL,
 description TEXT NOT NULL DEFAULT '', category TEXT NOT NULL, minutes INT NOT NULL CHECK(minutes BETWEEN 1 AND 1440),
 servings INT NOT NULL CHECK(servings BETWEEN 1 AND 100),
 image_id UUID REFERENCES images(id), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 CONSTRAINT recipes_category_fkey FOREIGN KEY (category) REFERENCES recipe_categories(name)
);
CREATE TABLE IF NOT EXISTS recipe_ingredients (
 recipe_id BIGINT NOT NULL REFERENCES recipes(id) ON DELETE CASCADE,
 position INT NOT NULL CHECK(position BETWEEN 1 AND 50),
 name TEXT NOT NULL CHECK(char_length(btrim(name)) BETWEEN 1 AND 100),
 amount DOUBLE PRECISION NOT NULL CHECK(amount > 0 AND amount <= 10000),
 unit TEXT NOT NULL CHECK(unit IN ('г','кг','мл','л','шт.','ч. л.','ст. л.')),
 PRIMARY KEY(recipe_id,position)
);
CREATE TABLE IF NOT EXISTS recipe_steps (
 recipe_id BIGINT NOT NULL REFERENCES recipes(id) ON DELETE CASCADE,
 position INT NOT NULL CHECK(position BETWEEN 1 AND 30),
 instruction TEXT NOT NULL CHECK(char_length(btrim(instruction)) BETWEEN 1 AND 1000),
 PRIMARY KEY(recipe_id,position)
);
-- Upgrade databases created before the recipe details were moved out of JSONB.
DO $$
BEGIN
 IF EXISTS (
   SELECT 1 FROM pg_attribute WHERE attrelid='recipes'::regclass
   AND attname='ingredients' AND NOT attisdropped
 ) THEN
   INSERT INTO recipe_ingredients(recipe_id,position,name,amount,unit)
   SELECT r.id, i.n, i.value->>'name', (i.value->>'amount')::double precision, i.value->>'unit'
   FROM recipes r CROSS JOIN LATERAL jsonb_array_elements(r.ingredients) WITH ORDINALITY AS i(value,n);

   INSERT INTO recipe_steps(recipe_id,position,instruction)
   SELECT r.id, s.n, s.value
   FROM recipes r CROSS JOIN LATERAL jsonb_array_elements_text(r.steps) WITH ORDINALITY AS s(value,n);

   ALTER TABLE recipes DROP COLUMN ingredients, DROP COLUMN steps;
 END IF;
 IF NOT EXISTS (
   SELECT 1 FROM pg_constraint WHERE conrelid='recipes'::regclass AND conname='recipes_category_fkey'
 ) THEN
   ALTER TABLE recipes ADD CONSTRAINT recipes_category_fkey
     FOREIGN KEY (category) REFERENCES recipe_categories(name);
 END IF;
END $$;
CREATE INDEX IF NOT EXISTS recipe_catalog ON recipes(created_at DESC,id DESC);
CREATE INDEX IF NOT EXISTS recipe_category ON recipes(category,minutes);
CREATE INDEX IF NOT EXISTS recipe_author ON recipes(author_id,created_at DESC,id DESC);
CREATE INDEX IF NOT EXISTS recipe_image ON recipes(image_id) WHERE image_id IS NOT NULL;
CREATE TABLE IF NOT EXISTS favorites (
 user_id BIGINT NOT NULL REFERENCES users(id), recipe_id BIGINT NOT NULL REFERENCES recipes(id), PRIMARY KEY(user_id,recipe_id)
);
CREATE TABLE IF NOT EXISTS ratings (
 user_id BIGINT NOT NULL REFERENCES users(id), recipe_id BIGINT NOT NULL REFERENCES recipes(id),
 value INT NOT NULL CHECK(value BETWEEN 1 AND 5), PRIMARY KEY(user_id,recipe_id)
);
CREATE TABLE IF NOT EXISTS reviews (
 id BIGSERIAL PRIMARY KEY, author_id BIGINT NOT NULL REFERENCES users(id), recipe_id BIGINT NOT NULL REFERENCES recipes(id),
 text TEXT NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(author_id,recipe_id)
);
CREATE TABLE IF NOT EXISTS reactions (
 user_id BIGINT NOT NULL REFERENCES users(id), review_id BIGINT NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
 value INT NOT NULL CHECK(value IN (-1,1)), PRIMARY KEY(user_id,review_id)
);
CREATE TABLE IF NOT EXISTS dishes (
 id BIGSERIAL PRIMARY KEY, group_id BIGINT NOT NULL REFERENCES groups(id), title TEXT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE IF NOT EXISTS attempts (
 id BIGSERIAL PRIMARY KEY, dish_id BIGINT NOT NULL REFERENCES dishes(id), author_id BIGINT NOT NULL REFERENCES users(id),
 number INT NOT NULL, parent_id BIGINT REFERENCES attempts(id), snapshot JSONB NOT NULL, note TEXT NOT NULL,
 image_id UUID REFERENCES images(id), created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(dish_id,number)
);
CREATE TABLE IF NOT EXISTS operations (
 user_id BIGINT NOT NULL REFERENCES users(id), key TEXT NOT NULL, fingerprint TEXT NOT NULL,
 response JSONB NOT NULL, PRIMARY KEY(user_id,key)
);
CREATE INDEX IF NOT EXISTS ratings_recipe ON ratings(recipe_id) INCLUDE (value);
CREATE INDEX IF NOT EXISTS reviews_recipe ON reviews(recipe_id,created_at DESC,id DESC);
CREATE INDEX IF NOT EXISTS reactions_review ON reactions(review_id);
CREATE INDEX IF NOT EXISTS memberships_user ON memberships(user_id,group_id);
CREATE INDEX IF NOT EXISTS invitations_pending_recipient ON invitations(recipient_id,id DESC) WHERE status='pending';
CREATE INDEX IF NOT EXISTS dishes_group ON dishes(group_id,created_at DESC,id DESC);

CREATE OR REPLACE FUNCTION change_demo_subscription(account_id BIGINT, extend_subscription BOOLEAN)
RETURNS TIMESTAMPTZ LANGUAGE sql AS $$
 UPDATE users
 SET subscription_until = CASE WHEN extend_subscription
   THEN greatest(subscription_until,now()) + interval '30 days'
   ELSE now()
 END
 WHERE id=account_id
 RETURNING subscription_until
$$;

CREATE OR REPLACE VIEW catalog_overview AS
SELECT c.name AS category, count(r.id) AS recipe_count,
       round(avg(r.minutes),1) AS average_minutes
FROM recipe_categories c LEFT JOIN recipes r ON r.category=c.name
GROUP BY c.name;

CREATE OR REPLACE VIEW catalog_daily_activity AS
SELECT activity_date, sum(recipes) AS recipe_count, sum(reviews) AS review_count
FROM (
 SELECT (created_at AT TIME ZONE 'Europe/Moscow')::date AS activity_date, 1 AS recipes, 0 AS reviews FROM recipes
 UNION ALL
 SELECT (created_at AT TIME ZONE 'Europe/Moscow')::date AS activity_date, 0 AS recipes, 1 AS reviews FROM reviews
) activity
GROUP BY activity_date;

CREATE OR REPLACE FUNCTION protect_attempt() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN RAISE EXCEPTION 'Saved attempts are immutable'; END $$;
DROP TRIGGER IF EXISTS attempts_immutable ON attempts;
CREATE TRIGGER attempts_immutable BEFORE UPDATE OR DELETE ON attempts FOR EACH ROW EXECUTE FUNCTION protect_attempt();
