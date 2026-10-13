-- Removes the tables and functions of the application together with the stored data:
--   psql -h <host> -d <database> -f drop.sql
-- The application creates them again on its next start, so this is the way to rebuild
-- the schema after an entity class has been changed.

drop function if exists labwork_add_to_discipline(integer, bigint);
drop function if exists labwork_decrease_difficulty(integer, integer);
drop function if exists labwork_count_by_author(bigint);
drop function if exists labwork_with_max_description();
drop function if exists labwork_minimal_point_sum();

drop table if exists labwork;
drop table if exists person;
drop table if exists location;
drop table if exists coordinates;
drop table if exists discipline;
