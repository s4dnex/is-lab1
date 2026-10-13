create or replace function labwork_minimal_point_sum()
    returns double precision as
$$
select coalesce(sum(minimal_point), 0)
from labwork;
$$ language sql;


create or replace function labwork_with_max_description()
    returns setof labwork as
$$
select *
from labwork
where description = (select max(description) from labwork)
order by id
limit 1;
$$ language sql;


create or replace function labwork_count_by_author(p_author_id bigint)
    returns bigint as
$$
select count(*)
from labwork
where author_id = p_author_id;
$$ language sql;


create or replace function labwork_decrease_difficulty(p_labwork_id integer, p_steps integer)
    returns labwork as
$$
declare
    c_scale constant varchar[] := array ['VERY_EASY', 'IMPOSSIBLE', 'INSANE', 'HOPELESS', 'TERRIBLE'];
    v_labwork        labwork;
    v_position       integer;
begin
    if p_steps is null or p_steps <= 0 then
        raise exception 'The number of steps must be positive';
    end if;

    select * into v_labwork from labwork where id = p_labwork_id for update;
    if not found then
        raise exception 'Lab work % does not exist', p_labwork_id;
    end if;
    if v_labwork.difficulty is null then
        raise exception 'Lab work % has no difficulty to decrease', p_labwork_id;
    end if;

    v_position := array_position(c_scale, v_labwork.difficulty);
    if p_steps >= v_position then
        raise exception 'Difficulty % of lab work % can be decreased by at most % step(s)',
            v_labwork.difficulty, p_labwork_id, v_position - 1;
    end if;

    update labwork
    set difficulty = c_scale[v_position - p_steps]
    where id = p_labwork_id
    returning * into v_labwork;

    return v_labwork;
end;
$$ language plpgsql;


create or replace function labwork_add_to_discipline(p_labwork_id integer, p_discipline_id bigint)
    returns labwork as
$$
declare
    v_labwork labwork;
begin
    select * into v_labwork from labwork where id = p_labwork_id for update;
    if not found then
        raise exception 'Lab work % does not exist', p_labwork_id;
    end if;

    perform 1 from discipline where id = p_discipline_id for share;
    if not found then
        raise exception 'Discipline % does not exist', p_discipline_id;
    end if;

    if v_labwork.discipline_id = p_discipline_id then
        raise exception 'Lab work % already belongs to discipline %', p_labwork_id, p_discipline_id;
    end if;

    update labwork
    set discipline_id = p_discipline_id
    where id = p_labwork_id
    returning * into v_labwork;

    return v_labwork;
end;
$$ language plpgsql;