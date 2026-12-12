-- TestKosh: privacy-safe student account deletion with anonymous test history.
-- Apply only after reviewing this migration against the live Supabase schema.
-- This migration does not delete tests, questions, options, or attempt_answers.

BEGIN;

-- Historical attempts must remain, but must no longer identify the student.
-- Drop any live FK from test_attempts.user_id to auth.users, if one exists.
DO $$
DECLARE
    v_constraint RECORD;
BEGIN
    FOR v_constraint IN
        SELECT con.conname
          FROM pg_constraint con
          JOIN pg_class rel ON rel.oid = con.conrelid
          JOIN pg_namespace ns ON ns.oid = rel.relnamespace
          JOIN unnest(con.conkey) AS key(attnum) ON TRUE
          JOIN pg_attribute att
            ON att.attrelid = rel.oid
           AND att.attnum = key.attnum
          JOIN pg_class ref_rel ON ref_rel.oid = con.confrelid
          JOIN pg_namespace ref_ns ON ref_ns.oid = ref_rel.relnamespace
         WHERE con.contype = 'f'
           AND ns.nspname = 'public'
           AND rel.relname = 'test_attempts'
           AND att.attname = 'user_id'
           AND ref_ns.nspname = 'auth'
           AND ref_rel.relname = 'users'
    LOOP
        EXECUTE format(
            'ALTER TABLE public.test_attempts DROP CONSTRAINT %I',
            v_constraint.conname
        );
    END LOOP;
END;
$$;

ALTER TABLE public.test_attempts
    ALTER COLUMN user_id DROP NOT NULL;

-- All active attempts are cancelled before their owner reference is removed.
-- A fresh idempotency UUID prevents the old student's key from being retained.
CREATE OR REPLACE FUNCTION public.anonymize_student_account(p_user_id UUID)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_anonymous_id UUID := gen_random_uuid();
    v_attempts_count INTEGER := 0;
    v_history_count INTEGER := 0;
BEGIN
    -- This RPC is callable only from the trusted Edge Function using service role.
    IF COALESCE(auth.role(), '') <> 'service_role' THEN
        RAISE EXCEPTION 'Service role is required.';
    END IF;

    IF p_user_id IS NULL THEN
        RAISE EXCEPTION 'Student user ID is required.';
    END IF;

    -- Never allow student self-service deletion to remove an admin identity.
    IF EXISTS (
        SELECT 1
          FROM public.admin_users au
         WHERE au.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'Admin accounts cannot be deleted through this endpoint.';
    END IF;

    -- Cancel active attempts and anonymize every historical attempt.
    UPDATE public.test_attempts ta
       SET status = CASE
                        WHEN ta.status = 'in_progress' THEN 'cancelled'
                        ELSE ta.status
                    END,
           submitted_at = CASE
                              WHEN ta.status = 'in_progress'
                                  THEN COALESCE(ta.submitted_at, clock_timestamp())
                              ELSE ta.submitted_at
                          END,
           time_taken_seconds = CASE
                                    WHEN ta.status = 'in_progress'
                                        THEN GREATEST(
                                            0,
                                            FLOOR(EXTRACT(EPOCH FROM (
                                                clock_timestamp() - ta.started_at
                                            )))::INTEGER
                                        )
                                    ELSE ta.time_taken_seconds
                                END,
           user_id = NULL,
           idempotency_key = gen_random_uuid()
     WHERE ta.user_id = p_user_id;

    GET DIAGNOSTICS v_attempts_count = ROW_COUNT;

    -- Preserve audit rows while removing the original student reference and
    -- replacing free-text fields that could contain personal information.
    UPDATE public.student_account_history
       SET student_id = v_anonymous_id,
           action = 'account_deleted_anonymized',
           reason = 'Account deleted by user',
           performed_by = NULL
     WHERE student_id = p_user_id;

    GET DIAGNOSTICS v_history_count = ROW_COUNT;

    -- Remove data owned by this student. Shared academic content is untouched.
    DELETE FROM public.student_devices
     WHERE user_id = p_user_id;

    DELETE FROM public.saved_questions
     WHERE user_id = p_user_id;

    DELETE FROM public.student_revision_progress
     WHERE user_id = p_user_id;

    DELETE FROM public.announcement_reads
     WHERE user_id = p_user_id;

    DELETE FROM public.student_account_status
     WHERE user_id = p_user_id;

    DELETE FROM public.profiles
     WHERE id = p_user_id;

    RETURN jsonb_build_object(
        'success', TRUE,
        'anonymized_attempts', v_attempts_count,
        'anonymized_history_rows', v_history_count
    );
END;
$$;

REVOKE ALL ON FUNCTION public.anonymize_student_account(UUID)
    FROM PUBLIC, anon, authenticated;

GRANT EXECUTE ON FUNCTION public.anonymize_student_account(UUID)
    TO service_role;

COMMIT;
