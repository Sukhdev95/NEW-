-- TestKosh: Student support, bug reports, question error reports, and feature suggestions.

BEGIN;

CREATE TABLE IF NOT EXISTS public.support_feedback (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    category TEXT NOT NULL CHECK (category IN ('bug', 'question_error', 'suggestion', 'account_help')),
    subject TEXT NOT NULL,
    message TEXT NOT NULL,
    screen_context TEXT NULL,
    status TEXT NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'in_review', 'resolved')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);

CREATE INDEX IF NOT EXISTS idx_support_feedback_user_created
    ON public.support_feedback (user_id, created_at DESC);

ALTER TABLE public.support_feedback ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Students can view own support feedback" ON public.support_feedback;
CREATE POLICY "Students can view own support feedback"
    ON public.support_feedback
    FOR SELECT
    TO authenticated
    USING (auth.uid() = user_id);

DROP POLICY IF EXISTS "Students can submit own support feedback" ON public.support_feedback;
CREATE POLICY "Students can submit own support feedback"
    ON public.support_feedback
    FOR INSERT
    TO authenticated
    WITH CHECK (auth.uid() = user_id);

GRANT SELECT, INSERT ON TABLE public.support_feedback TO authenticated;

COMMIT;
