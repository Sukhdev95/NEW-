-- TestKosh: complete RPC set used by the current student test-taking flow.
-- Apply after 005_server_authoritative_test_time.sql.
-- This migration is additive and preserves cancelled attempts for audit/history.

BEGIN;

-- The app cancels an unfinished attempt when a student exits or starts a fresh one.
ALTER TABLE public.test_attempts
    DROP CONSTRAINT IF EXISTS test_attempts_status_check;

ALTER TABLE public.test_attempts
    ADD CONSTRAINT test_attempts_status_check
    CHECK (status IN ('in_progress', 'submitted', 'cancelled'));

ALTER TABLE public.test_attempts
    ADD COLUMN IF NOT EXISTS idempotency_key UUID;

UPDATE public.test_attempts
   SET idempotency_key = gen_random_uuid()
 WHERE idempotency_key IS NULL;

ALTER TABLE public.test_attempts
    ALTER COLUMN idempotency_key SET NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS idx_test_attempts_user_idempotency
    ON public.test_attempts (user_id, idempotency_key);

ALTER TABLE public.attempt_answers
    ADD COLUMN IF NOT EXISTS is_marked_for_review BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX IF NOT EXISTS idx_test_attempts_user_test_status
    ON public.test_attempts (user_id, test_id, status);

-- Start a new attempt, while keeping previous unfinished attempts as cancelled.
CREATE OR REPLACE FUNCTION public.start_fresh_test_attempt(
    p_test_id UUID,
    p_idempotency_key UUID
)
RETURNS TABLE (attempt_id UUID, idempotency_key UUID)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID;
    v_existing_id UUID;
    v_existing_test_id UUID;
    v_existing_status TEXT;
    v_question_count INTEGER;
BEGIN
    v_user_id := auth.uid();

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    IF p_test_id IS NULL OR p_idempotency_key IS NULL THEN
        RAISE EXCEPTION 'Test ID and idempotency key are required.';
    END IF;

    SELECT ta.id, ta.test_id, ta.status
      INTO v_existing_id, v_existing_test_id, v_existing_status
      FROM public.test_attempts AS ta
     WHERE ta.user_id = v_user_id
       AND ta.idempotency_key = p_idempotency_key
     FOR UPDATE;

    IF v_existing_id IS NOT NULL THEN
        IF v_existing_test_id <> p_test_id THEN
            RAISE EXCEPTION 'Idempotency key belongs to another test.';
        END IF;

        IF v_existing_status <> 'in_progress' THEN
            RAISE EXCEPTION 'This attempt key has already been used.';
        END IF;

        RETURN QUERY
        SELECT v_existing_id, p_idempotency_key;
        RETURN;
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM public.tests AS t
         WHERE t.id = p_test_id
           AND t.is_published = TRUE
    ) THEN
        RAISE EXCEPTION 'Test is not available.';
    END IF;

    SELECT COUNT(*)::INTEGER
      INTO v_question_count
      FROM public.test_questions AS tq
      JOIN public.questions AS q ON q.id = tq.question_id
     WHERE tq.test_id = p_test_id
       AND q.is_active = TRUE;

    IF v_question_count = 0 THEN
        RAISE EXCEPTION 'No active questions found for this test.';
    END IF;

    -- Only approved questions with all verification flags may enter a live test.
    IF EXISTS (
        SELECT 1
          FROM public.test_questions AS tq
          JOIN public.questions AS q ON q.id = tq.question_id
         WHERE tq.test_id = p_test_id
           AND q.is_active = TRUE
           AND NOT EXISTS (
               SELECT 1
                 FROM public.question_quality_reviews AS qr
                WHERE qr.question_id = q.id
                  AND qr.review_status = 'approved'
                  AND qr.source_verified = TRUE
                  AND qr.answer_verified = TRUE
                  AND qr.fact_verified = TRUE
           )
    ) THEN
        RAISE EXCEPTION 'Test contains questions that are not approved and verified.';
    END IF;

    -- Preserve previous unfinished attempts, but do not leave them active.
    UPDATE public.test_attempts AS ta
       SET status = 'cancelled',
           submitted_at = clock_timestamp(),
           time_taken_seconds = GREATEST(
               0,
               FLOOR(EXTRACT(EPOCH FROM (clock_timestamp() - ta.started_at)))::INTEGER
           )
     WHERE ta.user_id = v_user_id
       AND ta.test_id = p_test_id
       AND ta.status = 'in_progress';

    INSERT INTO public.test_attempts (
        user_id,
        test_id,
        idempotency_key,
        status,
        total_questions,
        started_at
    )
    VALUES (
        v_user_id,
        p_test_id,
        p_idempotency_key,
        'in_progress',
        v_question_count,
        clock_timestamp()
    )
    RETURNING id INTO v_existing_id;

    RETURN QUERY
    SELECT v_existing_id, p_idempotency_key;
END;
$$;

-- Save one answer and its review flag. Scoring is calculated only at finalization.
CREATE OR REPLACE FUNCTION public.save_test_attempt_answer(
    p_attempt_id UUID,
    p_question_id UUID,
    p_selected_option_id UUID,
    p_is_marked_for_review BOOLEAN DEFAULT FALSE
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID;
    v_test_id UUID;
    v_status TEXT;
BEGIN
    v_user_id := auth.uid();

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    IF p_attempt_id IS NULL OR p_question_id IS NULL THEN
        RAISE EXCEPTION 'Attempt ID and question ID are required.';
    END IF;

    SELECT ta.test_id, ta.status
      INTO v_test_id, v_status
      FROM public.test_attempts AS ta
     WHERE ta.id = p_attempt_id
       AND ta.user_id = v_user_id
     FOR UPDATE;

    IF v_test_id IS NULL OR v_status <> 'in_progress' THEN
        RAISE EXCEPTION 'Active test attempt not found.';
    END IF;

    IF NOT EXISTS (
        SELECT 1
          FROM public.test_questions AS tq
          JOIN public.questions AS q ON q.id = tq.question_id
         WHERE tq.test_id = v_test_id
           AND tq.question_id = p_question_id
           AND q.is_active = TRUE
    ) THEN
        RAISE EXCEPTION 'Question does not belong to this active test.';
    END IF;

    IF p_selected_option_id IS NOT NULL AND NOT EXISTS (
        SELECT 1
          FROM public.question_options AS qo
         WHERE qo.id = p_selected_option_id
           AND qo.question_id = p_question_id
    ) THEN
        RAISE EXCEPTION 'Selected option does not belong to this question.';
    END IF;

    INSERT INTO public.attempt_answers (
        attempt_id,
        question_id,
        selected_option_id,
        is_marked_for_review
    )
    VALUES (
        p_attempt_id,
        p_question_id,
        p_selected_option_id,
        COALESCE(p_is_marked_for_review, FALSE)
    )
    ON CONFLICT (attempt_id, question_id)
    DO UPDATE SET
        selected_option_id = EXCLUDED.selected_option_id,
        is_marked_for_review = EXCLUDED.is_marked_for_review;
END;
$$;

-- Persist the complete set of review marks, including unanswered questions.
CREATE OR REPLACE FUNCTION public.save_attempt_review_marks(
    p_attempt_id UUID,
    p_question_ids UUID[]
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID;
    v_test_id UUID;
    v_status TEXT;
    v_review_ids UUID[] := COALESCE(p_question_ids, ARRAY[]::UUID[]);
BEGIN
    v_user_id := auth.uid();

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    SELECT ta.test_id, ta.status
      INTO v_test_id, v_status
      FROM public.test_attempts AS ta
     WHERE ta.id = p_attempt_id
       AND ta.user_id = v_user_id
     FOR UPDATE;

    -- Review flags are written after finalize_test_attempt succeeds, so
    -- allow both active and just-submitted attempts owned by this student.
    IF v_test_id IS NULL OR v_status NOT IN ('in_progress', 'submitted') THEN
        RAISE EXCEPTION 'Test attempt not found.';
    END IF;

    IF EXISTS (
        SELECT 1
          FROM unnest(v_review_ids) AS ids(question_id)
         WHERE NOT EXISTS (
             SELECT 1
               FROM public.test_questions AS tq
              WHERE tq.test_id = v_test_id
                AND tq.question_id = ids.question_id
         )
    ) THEN
        RAISE EXCEPTION 'Review list contains a question outside this test.';
    END IF;

    INSERT INTO public.attempt_answers (
        attempt_id,
        question_id,
        selected_option_id,
        is_marked_for_review
    )
    SELECT
        p_attempt_id,
        tq.question_id,
        NULL,
        tq.question_id = ANY(v_review_ids)
      FROM public.test_questions AS tq
     WHERE tq.test_id = v_test_id
    ON CONFLICT (attempt_id, question_id)
    DO UPDATE SET
        is_marked_for_review = EXCLUDED.is_marked_for_review;
END;
$$;

-- Cancel only the signed-in student's own unfinished attempt.
CREATE OR REPLACE FUNCTION public.cancel_test_attempt(
    p_attempt_id UUID
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_user_id UUID;
BEGIN
    v_user_id := auth.uid();

    IF v_user_id IS NULL THEN
        RAISE EXCEPTION 'Please login first.';
    END IF;

    UPDATE public.test_attempts AS ta
       SET status = 'cancelled',
           submitted_at = clock_timestamp(),
           time_taken_seconds = GREATEST(
               0,
               FLOOR(EXTRACT(EPOCH FROM (clock_timestamp() - ta.started_at)))::INTEGER
           )
     WHERE ta.id = p_attempt_id
       AND ta.user_id = v_user_id
       AND ta.status = 'in_progress';

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Active test attempt not found.';
    END IF;
END;
$$;

REVOKE ALL ON FUNCTION public.start_fresh_test_attempt(UUID, UUID) FROM PUBLIC, anon;
REVOKE ALL ON FUNCTION public.save_test_attempt_answer(UUID, UUID, UUID, BOOLEAN) FROM PUBLIC, anon;
REVOKE ALL ON FUNCTION public.save_attempt_review_marks(UUID, UUID[]) FROM PUBLIC, anon;
REVOKE ALL ON FUNCTION public.cancel_test_attempt(UUID) FROM PUBLIC, anon;

GRANT EXECUTE ON FUNCTION public.start_fresh_test_attempt(UUID, UUID) TO authenticated;
GRANT EXECUTE ON FUNCTION public.save_test_attempt_answer(UUID, UUID, UUID, BOOLEAN) TO authenticated;
GRANT EXECUTE ON FUNCTION public.save_attempt_review_marks(UUID, UUID[]) TO authenticated;
GRANT EXECUTE ON FUNCTION public.cancel_test_attempt(UUID) TO authenticated;

COMMIT;