-- Apply as the schema owner with CREATEROLE after app.db initializes public.
BEGIN;
DO $$
BEGIN
 IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recipes_api') THEN
   CREATE ROLE recipes_api NOLOGIN;
 END IF;
 IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recipes_report') THEN
   CREATE ROLE recipes_report NOLOGIN;
 END IF;
END $$;

GRANT USAGE ON SCHEMA public TO recipes_api, recipes_report;
GRANT SELECT ON public.users, public.sessions, public.groups, public.memberships,
 public.invitations, public.images, public.recipes, public.recipe_categories,
 public.recipe_ingredients, public.recipe_steps, public.favorites, public.ratings,
 public.reviews, public.reactions, public.dishes, public.attempts, public.operations
 TO recipes_api;
GRANT INSERT ON public.users, public.sessions, public.groups, public.memberships,
 public.invitations, public.images, public.recipes, public.recipe_ingredients,
 public.recipe_steps, public.favorites, public.ratings, public.reviews,
 public.reactions, public.dishes, public.attempts, public.operations TO recipes_api;
GRANT UPDATE (subscription_until) ON public.users TO recipes_api;
-- FOR UPDATE requires an UPDATE privilege on at least one column of the locked table.
GRANT UPDATE (title) ON public.groups, public.dishes TO recipes_api;
GRANT UPDATE (status) ON public.invitations TO recipes_api;
GRANT UPDATE (title,description,category,minutes,servings,image_id,updated_at)
 ON public.recipes TO recipes_api;
GRANT UPDATE (value) ON public.ratings, public.reactions TO recipes_api;
GRANT UPDATE (text) ON public.reviews TO recipes_api;
GRANT DELETE ON public.sessions, public.memberships, public.recipe_ingredients,
 public.recipe_steps, public.favorites, public.reviews, public.reactions TO recipes_api;
GRANT USAGE ON SEQUENCE public.users_id_seq, public.groups_id_seq,
 public.invitations_id_seq, public.recipes_id_seq, public.reviews_id_seq,
 public.dishes_id_seq, public.attempts_id_seq TO recipes_api;

REVOKE EXECUTE ON FUNCTION public.change_demo_subscription(bigint,boolean),
 public.protect_attempt() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.change_demo_subscription(bigint,boolean) TO recipes_api;
GRANT SELECT ON public.catalog_overview, public.catalog_daily_activity TO recipes_report;
COMMIT;
