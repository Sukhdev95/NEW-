-- TestKosh: Privacy-safe student leaderboard RPC.
-- Aggregates submitted test_attempts across students without exposing PII
-- (email or mobile number), returning display name, XP, score %, and accuracy.

BEGIN;

CREATE OR REPLACE FUNCTION public.get_student_leaderboard(
    p_period TEXT DEFAULT 'all',
    p_test_id UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID := auth.uid();
    v_period TEXT := COALESCE(LOWER(TRIM(p_period)), 'all');
    v_cutoff TIMESTAMPTZ;
    v_entries JSONB := '[]'::JSONB;
    v_my_entry JSONB := NULL;
    v_total_participants INTEGER := 0;
BEGIN
    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    IF v_period = 'week' THEN
        v_cutoff := date_trunc('week', clock_timestamp());
    ELSIF v_period = 'month' THEN
        v_cutoff := date_trunc('month', clock_timestamp());
    ELSE
        v_period := 'all';
        v_cutoff := NULL;
    END IF;

    WITH aggregated AS (
        SELECT
            ta.user_id,
            COALESCE(NULLIF(TRIM(p.full_name), ''), 'Student') AS display_name,
            COUNT(*)::INTEGER AS tests_completed,
            SUM(COALESCE(ta.obtained_marks, 0))::DOUBLE PRECISION AS total_obtained_marks,
            SUM(COALESCE(ta.total_marks, 0))::DOUBLE PRECISION AS total_max_marks,
            SUM(COALESCE(ta.correct_answers, 0))::INTEGER AS total_correct,
            SUM(COALESCE(ta.wrong_answers, 0))::INTEGER AS total_wrong,
            SUM(COALESCE(ta.attempted_questions, 0))::INTEGER AS total_attempted,
            ROUND(AVG(COALESCE(ta.time_taken_seconds, 0)))::INTEGER AS avg_time_seconds,
            GREATEST(
                0,
                ROUND(
                    SUM(GREATEST(0::DOUBLE PRECISION, COALESCE(ta.obtained_marks, 0))) * 10
                    + SUM(COALESCE(ta.correct_answers, 0)) * 5
                    + COUNT(*) * 25
                )
            )::INTEGER AS xp_points
        FROM public.test_attempts AS ta
        LEFT JOIN public.profiles AS p
            ON p.id = ta.user_id
        WHERE ta.status = 'submitted'
          AND ta.user_id IS NOT NULL
          AND (p_test_id IS NULL OR ta.test_id = p_test_id)
          AND (
              v_cutoff IS NULL
              OR COALESCE(ta.submitted_at, ta.created_at) >= v_cutoff
          )
        GROUP BY ta.user_id, p.full_name
    ),
    scored AS (
        SELECT
            a.user_id,
            a.display_name,
            a.tests_completed,
            a.total_obtained_marks,
            a.total_max_marks,
            CASE
                WHEN a.total_max_marks <= 0 THEN 0.0
                ELSE ROUND(((a.total_obtained_marks / a.total_max_marks) * 100.0)::NUMERIC, 1)::DOUBLE PRECISION
            END AS percentage,
            CASE
                WHEN (a.total_correct + a.total_wrong) <= 0 THEN 0.0
                ELSE ROUND(((a.total_correct::DOUBLE PRECISION / (a.total_correct + a.total_wrong)) * 100.0)::NUMERIC, 1)::DOUBLE PRECISION
            END AS accuracy,
            a.total_correct,
            a.total_wrong,
            a.total_attempted,
            a.avg_time_seconds,
            a.xp_points,
            (a.user_id = v_user_id) AS is_current_user
        FROM aggregated AS a
    ),
    ranked AS (
        SELECT
            ROW_NUMBER() OVER (
                ORDER BY
                    s.xp_points DESC,
                    s.percentage DESC,
                    s.accuracy DESC,
                    s.tests_completed DESC,
                    s.user_id ASC
            )::INTEGER AS rank,
            s.*
        FROM scored AS s
    )
    SELECT
        COALESCE(
            (
                SELECT jsonb_agg(
                    jsonb_build_object(
                        'rank', r.rank,
                        'user_id', r.user_id,
                        'display_name', r.display_name,
                        'tests_completed', r.tests_completed,
                        'total_obtained_marks', r.total_obtained_marks,
                        'total_max_marks', r.total_max_marks,
                        'percentage', r.percentage,
                        'accuracy', r.accuracy,
                        'total_correct', r.total_correct,
                        'total_wrong', r.total_wrong,
                        'total_attempted', r.total_attempted,
                        'avg_time_seconds', r.avg_time_seconds,
                        'xp_points', r.xp_points,
                        'is_current_user', r.is_current_user
                    )
                    ORDER BY r.rank ASC
                )
                FROM ranked AS r
                WHERE r.rank <= 100
            ),
            '[]'::JSONB
        ),
        (
            SELECT jsonb_build_object(
                'rank', r.rank,
                'user_id', r.user_id,
                'display_name', r.display_name,
                'tests_completed', r.tests_completed,
                'total_obtained_marks', r.total_obtained_marks,
                'total_max_marks', r.total_max_marks,
                'percentage', r.percentage,
                'accuracy', r.accuracy,
                'total_correct', r.total_correct,
                'total_wrong', r.total_wrong,
                'total_attempted', r.total_attempted,
                'avg_time_seconds', r.avg_time_seconds,
                'xp_points', r.xp_points,
                'is_current_user', r.is_current_user
            )
            FROM ranked AS r
            WHERE r.is_current_user = TRUE
            LIMIT 1
        ),
        (SELECT COUNT(*)::INTEGER FROM ranked)
    INTO v_entries, v_my_entry, v_total_participants;

    RETURN jsonb_build_object(
        'period', v_period,
        'test_id', p_test_id,
        'total_participants', v_total_participants,
        'entries', v_entries,
        'my_entry', v_my_entry
    );
END;
$$;

REVOKE ALL ON FUNCTION public.get_student_leaderboard(TEXT, UUID)
    FROM PUBLIC, anon;

GRANT EXECUTE ON FUNCTION public.get_student_leaderboard(TEXT, UUID)
    TO authenticated;

COMMIT;
