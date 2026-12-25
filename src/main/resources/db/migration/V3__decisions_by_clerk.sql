-- One row for each clerk: how many applications they approved or denied, and the average
-- seconds from SUBMITTED to their decision.
CREATE FUNCTION decisions_by_clerk()
    RETURNS TABLE (clerk varchar, decisions bigint, average_seconds numeric)
    LANGUAGE sql STABLE
AS $$
    SELECT decided.changed_by,
           count(*),
           avg(extract(epoch FROM decided.changed_at - submitted.changed_at))
    FROM status_changes submitted
    JOIN status_changes decided ON decided.application_id = submitted.application_id
    WHERE submitted.to_status = 'SUBMITTED'
      AND decided.to_status IN ('APPROVED', 'DENIED')
    GROUP BY decided.changed_by
    ORDER BY decided.changed_by;
$$;
