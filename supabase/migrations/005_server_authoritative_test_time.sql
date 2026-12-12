-- TestKosh: server-authoritative elapsed time for test attempts.
-- Apply after 004_finalize_test_attempt_time.sql.
-- p_time_taken_seconds remains in the signature for API compatibility, but
-- elapsed time is derived from started_at using the database clock.

-- TestKosh: existing in-progress attempt ko safely submit karein.
-- Purana submit_test_attempt same idempotency key par sirf ID return karta tha,
-- jis se start_fresh_test_attempt se banaye gaye attempt ka time 0 reh jata tha.

CREATE OR REPLACE FUNCTION public.finalize_test_attempt(
    p_attempt_id UUID,
    p_test_id UUID,
    p_answers JSONB,
    p_time_taken_seconds INTEGER DEFAULT 0
)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID;
    v_attempt_id UUID;
    v_status TEXT;
    v_total_questions INTEGER;
    v_attempted INTEGER;
    v_correct INTEGER;
    v_wrong INTEGER;
    v_unanswered INTEGER;
    v_obtained_marks NUMERIC(10,2);
    v_total_marks NUMERIC(10,2);
    v_started_at TIMESTAMPTZ;
    v_elapsed_seconds INTEGER;
BEGIN
    v_user_id := auth.uid();

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    IF p_attempt_id IS NULL OR p_test_id IS NULL THEN
        RAISE EXCEPTION 'Invalid attempt or test ID.';
    END IF;

    IF p_answers IS NULL OR jsonb_typeof(p_answers) <> 'array' THEN
        RAISE EXCEPTION 'Invalid answers format.';
    END IF;

    -- Sirf current student ka isi test wala attempt lock karein.
    SELECT ta.id, ta.status, ta.started_at
      INTO v_attempt_id, v_status, v_started_at
      FROM public.test_attempts ta
     WHERE ta.id = p_attempt_id
       AND ta.user_id = v_user_id
       AND ta.test_id = p_test_id
     FOR UPDATE;

    IF v_attempt_id IS NULL THEN
        RAISE EXCEPTION 'Active test attempt not found.';
    END IF;

    -- Retry par dobara scoring ya elapsed-time update na karein.
    -- Original submit ka server-calculated duration hi final rahega.
    IF v_status = 'submitted' THEN
        RETURN v_attempt_id;
    END IF;

    IF v_status <> 'in_progress' THEN
        RAISE EXCEPTION 'This attempt cannot be submitted.';
    END IF;

    SELECT COUNT(*)::INTEGER
      INTO v_total_questions
      FROM public.test_questions tq
      JOIN public.questions q ON q.id = tq.question_id
     WHERE tq.test_id = p_test_id
       AND q.is_active = TRUE;

    IF v_total_questions = 0 THEN
        RAISE EXCEPTION 'No active questions found.';
    END IF;

    IF jsonb_array_length(p_answers) <> v_total_questions THEN
        RAISE EXCEPTION 'All test questions must be submitted.';
    END IF;

    IF EXISTS (
        SELECT a.question_id
          FROM jsonb_to_recordset(p_answers)
               AS a(question_id UUID, selected_option_id UUID)
         GROUP BY a.question_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Duplicate question answers found.';
    END IF;

    -- Payload mein sirf isi test ke active questions hone chahiye.
    IF EXISTS (
        SELECT 1
          FROM jsonb_to_recordset(p_answers)
               AS a(question_id UUID, selected_option_id UUID)
          LEFT JOIN public.test_questions tq
            ON tq.test_id = p_test_id
           AND tq.question_id = a.question_id
          LEFT JOIN public.questions q
            ON q.id = tq.question_id
           AND q.is_active = TRUE
         WHERE q.id IS NULL
            OR (
                a.selected_option_id IS NOT NULL
                AND NOT EXISTS (
                    SELECT 1
                      FROM public.question_options o
                     WHERE o.id = a.selected_option_id
                       AND o.question_id = a.question_id
                )
            )
    ) THEN
        RAISE EXCEPTION 'Invalid question or option found.';
    END IF;

    IF EXISTS (
        SELECT 1
          FROM public.test_questions tq
          JOIN public.questions q ON q.id = tq.question_id
          LEFT JOIN public.question_answers ans ON ans.question_id = q.id
         WHERE tq.test_id = p_test_id
           AND q.is_active = TRUE
           AND ans.question_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Correct answer is missing for a question.';
    END IF;

    SELECT
        COUNT(*)::INTEGER,
        COUNT(*) FILTER (WHERE a.selected_option_id IS NOT NULL)::INTEGER,
        COUNT(*) FILTER (
            WHERE a.selected_option_id = ans.correct_option_id
              AND a.selected_option_id IS NOT NULL
        )::INTEGER,
        COUNT(*) FILTER (
            WHERE a.selected_option_id IS NOT NULL
              AND a.selected_option_id <> ans.correct_option_id
        )::INTEGER,
        COUNT(*) FILTER (WHERE a.selected_option_id IS NULL)::INTEGER,
        COALESCE(SUM(
            CASE
                WHEN a.selected_option_id = ans.correct_option_id
                    THEN COALESCE(tq.marks, q.marks, 1)
                WHEN a.selected_option_id IS NOT NULL
                    THEN -COALESCE(tq.negative_marks, q.negative_marks, 0)
                ELSE 0
            END
        ), 0),
        COALESCE(SUM(COALESCE(tq.marks, q.marks, 1)), 0)
      INTO
        v_total_questions,
        v_attempted,
        v_correct,
        v_wrong,
        v_unanswered,
        v_obtained_marks,
        v_total_marks
      FROM public.test_questions tq
      JOIN public.questions q ON q.id = tq.question_id
      LEFT JOIN jsonb_to_recordset(p_answers)
           AS a(question_id UUID, selected_option_id UUID)
        ON a.question_id = q.id
      LEFT JOIN public.question_answers ans ON ans.question_id = q.id
     WHERE tq.test_id = p_test_id
       AND q.is_active = TRUE;

    -- Auto-save se pehle se aaye answer rows ko final answer se update karein.
    INSERT INTO public.attempt_answers (
        attempt_id,
        question_id,
        selected_option_id,
        is_correct,
        marks_awarded
    )
    SELECT
        v_attempt_id,
        q.id,
        a.selected_option_id,
        COALESCE(a.selected_option_id = ans.correct_option_id, FALSE),
        CASE
            WHEN a.selected_option_id = ans.correct_option_id
                THEN COALESCE(tq.marks, q.marks, 1)
            WHEN a.selected_option_id IS NOT NULL
                THEN -COALESCE(tq.negative_marks, q.negative_marks, 0)
            ELSE 0
        END
      FROM public.test_questions tq
      JOIN public.questions q ON q.id = tq.question_id
      LEFT JOIN jsonb_to_recordset(p_answers)
           AS a(question_id UUID, selected_option_id UUID)
        ON a.question_id = q.id
      LEFT JOIN public.question_answers ans ON ans.question_id = q.id
     WHERE tq.test_id = p_test_id
       AND q.is_active = TRUE
    ON CONFLICT (attempt_id, question_id)
    DO UPDATE SET
        selected_option_id = EXCLUDED.selected_option_id,
        is_correct = EXCLUDED.is_correct,
        marks_awarded = EXCLUDED.marks_awarded;

    -- Duration database clock se calculate karein. Client ke time value par
    -- trust nahi karte, isliye app/network latency bhi actual elapsed time mein
    -- include hoti hai aur client clock change se result manipulate nahi hota.
    v_elapsed_seconds := GREATEST(
        0,
        FLOOR(EXTRACT(EPOCH FROM (clock_timestamp() - v_started_at)))::INTEGER
    );

    UPDATE public.test_attempts
       SET status = 'submitted',
           submitted_at = NOW(),
           total_questions = v_total_questions,
           attempted_questions = v_attempted,
           correct_answers = v_correct,
           wrong_answers = v_wrong,
           unanswered_questions = v_unanswered,
           obtained_marks = v_obtained_marks,
           total_marks = v_total_marks,
           time_taken_seconds = v_elapsed_seconds
     WHERE id = v_attempt_id;

    RETURN v_attempt_id;
END;
$$;

REVOKE ALL ON FUNCTION public.finalize_test_attempt(UUID, UUID, JSONB, INTEGER)
FROM PUBLIC, anon;

GRANT EXECUTE ON FUNCTION public.finalize_test_attempt(UUID, UUID, JSONB, INTEGER)
TO authenticated;