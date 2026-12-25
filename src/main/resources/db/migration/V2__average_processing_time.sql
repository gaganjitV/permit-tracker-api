-- Average seconds from SUBMITTED to a decision. NULL when nothing has been decided.
-- It joins the log to itself: one copy finds the submit row, the other the decision row.
CREATE FUNCTION average_processing_seconds() RETURNS numeric
    LANGUAGE plpgsql STABLE
AS $$
DECLARE
    result numeric;
BEGIN
    SELECT avg(extract(epoch FROM decided.changed_at - submitted.changed_at))
    INTO result
    FROM status_changes submitted
    JOIN status_changes decided ON decided.application_id = submitted.application_id
    WHERE submitted.to_status = 'SUBMITTED'
      AND decided.to_status IN ('APPROVED', 'DENIED');

    RETURN result;
END;
$$;
