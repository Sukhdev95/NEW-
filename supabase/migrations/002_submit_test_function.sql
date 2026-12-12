
-- =========================================================
-- TESTKOSH: SECURE TEST SUBMISSION + IDEMPOTENCY
-- 1. Duplicate submission protection
-- 2. Server-side answer validation and scoring
-- 3. Approved and verified questions only
-- 4. Same key par retry karne se same Attempt ID milegi
-- =========================================================


-- =========================================================
-- PART 1: IDEMPOTENCY COLUMN
-- =========================================================

-- Purane attempts ke liye column add karein
ALTER TABLE public.test_attempts
ADD COLUMN IF NOT EXISTS idempotency_key UUID;

-- Existing attempts ko unique keys dein
UPDATE public.test_attempts
SET idempotency_key = gen_random_uuid()
WHERE idempotency_key IS NULL;

-- Ab har attempt ke paas key hona compulsory hai
ALTER TABLE public.test_attempts
ALTER COLUMN idempotency_key SET NOT NULL;

-- Ek student ki ek key se sirf ek attempt ban sakega
CREATE UNIQUE INDEX IF NOT EXISTS idx_test_attempts_user_idempotency
ON public.test_attempts (user_id, idempotency_key);


-- =========================================================
-- PART 2: OLD FUNCTION REMOVE
-- =========================================================

-- Purane 3-parameter function ko remove karein
DROP FUNCTION IF EXISTS public.submit_test_attempt(
    UUID,
    JSONB,
    INTEGER
);


-- =========================================================
-- PART 3: NEW SECURE SUBMISSION FUNCTION
-- =========================================================

CREATE OR REPLACE FUNCTION public.submit_test_attempt(
    p_test_id UUID,
    p_answers JSONB,
    p_idempotency_key UUID,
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
    v_existing_test_id UUID;

    v_total_questions INTEGER;
    v_attempted INTEGER;
    v_correct INTEGER;
    v_wrong INTEGER;
    v_unanswered INTEGER;

    v_obtained_marks NUMERIC(10,2);
    v_total_marks NUMERIC(10,2);

BEGIN

    -- -----------------------------------------------------
    -- 1. Logged-in student verify karein
    -- -----------------------------------------------------

    v_user_id := auth.uid();

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    IF p_test_id IS NULL THEN
        RAISE EXCEPTION 'Invalid test ID.';
    END IF;

    IF p_idempotency_key IS NULL THEN
        RAISE EXCEPTION 'Submission key is required.';
    END IF;


    -- -----------------------------------------------------
    -- 2. Check karein: kya isi key se attempt pehle bana hai?
    -- -----------------------------------------------------

    SELECT ta.id, ta.test_id
    INTO v_attempt_id, p_test_id
    FROM public.test_attempts ta
    WHERE ta.user_id = v_user_id
      AND ta.idempotency_key = p_idempotency_key;

    IF v_attempt_id IS NOT NULL THEN
        -- Same key kisi doosre test ke liye use nahi ho sakti
        SELECT ta.id, ta.test_id
	INTO v_attempt_id, v_existing_test_id
	FROM public.test_attempts ta
	WHERE ta.user_id = v_user_id
	  AND ta.idempotency_key = p_idempotency_key;

	IF v_attempt_id IS NOT NULL THEN

	    IF v_existing_test_id <> p_test_id THEN
	        RAISE EXCEPTION 'Idempotency key belongs to another test.';
	    END IF;

	    RETURN v_attempt_id;
	END IF;

        -- Retry par wahi purani Attempt ID return hogi
        RETURN v_attempt_id;
    END IF;


    -- -----------------------------------------------------
    -- 3. Answers ka format validate karein
    -- -----------------------------------------------------

    IF p_answers IS NULL
       OR jsonb_typeof(p_answers) <> 'array' THEN
        RAISE EXCEPTION 'Invalid answers format.';
    END IF;


    -- -----------------------------------------------------
    -- 4. Test Published aur Exam Active hona chahiye
    -- -----------------------------------------------------

    IF NOT EXISTS (
        SELECT 1
        FROM public.tests t
        JOIN public.exams e ON e.id = t.exam_id
        WHERE t.id = p_test_id
          AND t.is_published = TRUE
          AND e.is_active = TRUE
    ) THEN
        RAISE EXCEPTION 'Test is not available.';
    END IF;


    -- -----------------------------------------------------
    -- 5. Har active question approved aur verified hona chahiye
    -- -----------------------------------------------------

    IF EXISTS (
        SELECT 1
        FROM public.questions q
        LEFT JOIN public.question_quality_reviews qr
            ON qr.question_id = q.id
        WHERE q.test_id = p_test_id
          AND q.is_active = TRUE
          AND (
              qr.question_id IS NULL
              OR qr.review_status IS DISTINCT FROM 'approved'
              OR qr.source_verified IS DISTINCT FROM TRUE
              OR qr.answer_verified IS DISTINCT FROM TRUE
              OR qr.fact_verified IS DISTINCT FROM TRUE
          )
    ) THEN
        RAISE EXCEPTION
            'Test contains questions that are not approved and verified.';
    END IF;


    -- -----------------------------------------------------
    -- 6. Active questions ki total count
    -- -----------------------------------------------------

    SELECT COUNT(*)::INTEGER
    INTO v_total_questions
    FROM public.questions q
    WHERE q.test_id = p_test_id
      AND q.is_active = TRUE;

    IF v_total_questions = 0 THEN
        RAISE EXCEPTION 'No active questions found.';
    END IF;


    -- Har active question ka answer payload mein hona chahiye
    IF jsonb_array_length(p_answers) <> v_total_questions THEN
        RAISE EXCEPTION 'All test questions must be submitted.';
    END IF;


    -- -----------------------------------------------------
    -- 7. Duplicate question answers reject karein
    -- -----------------------------------------------------

    IF EXISTS (
        SELECT a.question_id
        FROM jsonb_to_recordset(p_answers)
        AS a(
            question_id UUID,
            selected_option_id UUID
        )
        GROUP BY a.question_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Duplicate question answers found.';
    END IF;


    -- -----------------------------------------------------
    -- 8. Har question aur selected option validate karein
    -- -----------------------------------------------------

    IF EXISTS (
        SELECT 1
        FROM jsonb_to_recordset(p_answers)
        AS a(
            question_id UUID,
            selected_option_id UUID
        )
        LEFT JOIN public.questions q
            ON q.id = a.question_id
           AND q.test_id = p_test_id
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


    -- Har active question ki correct answer entry honi chahiye
    IF EXISTS (
        SELECT 1
        FROM public.questions q
        LEFT JOIN public.question_answers ans
            ON ans.question_id = q.id
        WHERE q.test_id = p_test_id
          AND q.is_active = TRUE
          AND ans.question_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Correct answer is missing for a question.';
    END IF;


    -- -----------------------------------------------------
    -- 9. Server par score calculate karein
    -- -----------------------------------------------------

    SELECT
        COUNT(*)::INTEGER,

        COUNT(*) FILTER (
            WHERE a.selected_option_id IS NOT NULL
        )::INTEGER,

        COUNT(*) FILTER (
            WHERE a.selected_option_id = ans.correct_option_id
              AND a.selected_option_id IS NOT NULL
        )::INTEGER,

        COUNT(*) FILTER (
            WHERE a.selected_option_id IS NOT NULL
              AND a.selected_option_id <> ans.correct_option_id
        )::INTEGER,

        COUNT(*) FILTER (
            WHERE a.selected_option_id IS NULL
        )::INTEGER,

        COALESCE(
            SUM(
                CASE
                    WHEN a.selected_option_id = ans.correct_option_id
                        THEN q.marks
                    WHEN a.selected_option_id IS NOT NULL
                        THEN -q.negative_marks
                    ELSE 0
                END
            ), 0
        ),

        COALESCE(SUM(q.marks), 0)

    INTO
        v_total_questions,
        v_attempted,
        v_correct,
        v_wrong,
        v_unanswered,
        v_obtained_marks,
        v_total_marks

    FROM public.questions q

    LEFT JOIN jsonb_to_recordset(p_answers)
    AS a(
        question_id UUID,
        selected_option_id UUID
    )
        ON a.question_id = q.id

    LEFT JOIN public.question_answers ans
        ON ans.question_id = q.id

    WHERE q.test_id = p_test_id
      AND q.is_active = TRUE;


    -- -----------------------------------------------------
    -- 10. Attempt record save karein
    -- -----------------------------------------------------

    INSERT INTO public.test_attempts (
        user_id,
        test_id,
        idempotency_key,
        submitted_at,
        status,
        total_questions,
        attempted_questions,
        correct_answers,
        wrong_answers,
        unanswered_questions,
        obtained_marks,
        total_marks,
        time_taken_seconds
    )
    VALUES (
        v_user_id,
        p_test_id,
        p_idempotency_key,
        NOW(),
        'submitted',
        v_total_questions,
        v_attempted,
        v_correct,
        v_wrong,
        v_unanswered,
        v_obtained_marks,
        v_total_marks,
        GREATEST(COALESCE(p_time_taken_seconds, 0), 0)
    )
    ON CONFLICT (user_id, idempotency_key)
    DO NOTHING
    RETURNING id INTO v_attempt_id;


    -- -----------------------------------------------------
    -- 11. Concurrent retry handle karein
    -- -----------------------------------------------------

    IF v_attempt_id IS NULL THEN

        SELECT ta.id
        INTO v_attempt_id
        FROM public.test_attempts ta
        WHERE ta.user_id = v_user_id
          AND ta.idempotency_key = p_idempotency_key;

        IF v_attempt_id IS NULL THEN
            RAISE EXCEPTION 'Unable to retrieve submitted attempt.';
        END IF;

        IF NOT EXISTS (
            SELECT 1
            FROM public.test_attempts ta
            WHERE ta.id = v_attempt_id
              AND ta.test_id = p_test_id
        ) THEN
            RAISE EXCEPTION 'Idempotency key belongs to another test.';
        END IF;

        RETURN v_attempt_id;
    END IF;


    -- -----------------------------------------------------
    -- 12. Question-wise answers save karein
    -- -----------------------------------------------------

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

        COALESCE(
            a.selected_option_id = ans.correct_option_id,
            FALSE
        ),

        CASE
            WHEN a.selected_option_id = ans.correct_option_id
                THEN q.marks
            WHEN a.selected_option_id IS NOT NULL
                THEN -q.negative_marks
            ELSE 0
        END

    FROM public.questions q

    LEFT JOIN jsonb_to_recordset(p_answers)
    AS a(
        question_id UUID,
        selected_option_id UUID
    )
        ON a.question_id = q.id

    LEFT JOIN public.question_answers ans
        ON ans.question_id = q.id

    WHERE q.test_id = p_test_id
      AND q.is_active = TRUE;


    -- -----------------------------------------------------
    -- 13. Attempt ID return karein
    -- -----------------------------------------------------

    RETURN v_attempt_id;

END;
$$;


-- =========================================================
-- PART 4: FUNCTION PERMISSIONS
-- =========================================================

-- Sabhi public roles ki purani permissions remove karein
REVOKE ALL ON FUNCTION public.submit_test_attempt(
    UUID,
    JSONB,
    UUID,
    INTEGER
)
FROM PUBLIC, anon;

-- Sirf logged-in students function call kar sakte hain
GRANT EXECUTE ON FUNCTION public.submit_test_attempt(
    UUID,
    JSONB,
    UUID,
    INTEGER
)
TO authenticated;


-- =========================================================
-- END: TESTKOSH IDEMPOTENCY MIGRATION
-- =========================================================
