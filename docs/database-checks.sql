-- A healthy database returns zero rows for the integrity checks.
SELECT 'owner_without_membership' AS check_name, g.id
FROM groups g
WHERE NOT EXISTS (
    SELECT 1 FROM memberships m WHERE m.group_id=g.id AND m.user_id=g.owner_id
)
UNION ALL
SELECT 'parent_from_different_dish', a.id
FROM attempts a JOIN attempts parent ON parent.id=a.parent_id
WHERE parent.dish_id<>a.dish_id
UNION ALL
SELECT 'incomplete_recipe', r.id
FROM recipes r
WHERE NOT EXISTS (SELECT 1 FROM recipe_ingredients i WHERE i.recipe_id=r.id)
   OR NOT EXISTS (SELECT 1 FROM recipe_steps s WHERE s.recipe_id=r.id)
ORDER BY check_name,id;

-- Public recipes with the highest average rating, with stable tie-breaking.
SELECT r.id, r.title, r.category, round(avg(a.value),2) AS average_rating,
       count(*) AS rating_count
FROM recipes r JOIN ratings a ON a.recipe_id=r.id
GROUP BY r.id,r.title,r.category
ORDER BY avg(a.value) DESC,rating_count DESC,r.id
LIMIT 5;

EXPLAIN (ANALYZE, BUFFERS)
SELECT d.id, d.title, count(a.id) AS attempt_count
FROM dishes d LEFT JOIN attempts a ON a.dish_id=d.id
WHERE d.group_id=(SELECT min(id) FROM groups)
GROUP BY d.id,d.title
ORDER BY d.id;
