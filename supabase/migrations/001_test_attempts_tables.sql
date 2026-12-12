
-- ==========================================
-- TESTKOSH: TEST ATTEMPTS TABLE
-- Student ke test attempts aur result ke liye
-- ==========================================

CREATE TABLE IF NOT EXISTS public.test_attempts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    user_id UUID NOT NULL
        REFERENCES auth.users(id) ON DELETE CASCADE,

    test_id UUID NOT NULL
        REFERENCES public.tests(id) ON DELETE CASCADE,

    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    submitted_at TIMESTAMPTZ,

    status TEXT NOT NULL DEFAULT 'in_progress'
        CHECK (status IN ('in_progress', 'submitted')),

    total_questions INTEGER NOT NULL DEFAULT 0,
    attempted_questions INTEGER NOT NULL DEFAULT 0,
    correct_answers INTEGER NOT NULL DEFAULT 0,
    wrong_answers INTEGER NOT NULL DEFAULT 0,
    unanswered_questions INTEGER NOT NULL DEFAULT 0,

    obtained_marks NUMERIC(10,2) NOT NULL DEFAULT 0,
    total_marks NUMERIC(10,2) NOT NULL DEFAULT 0,

    time_taken_seconds INTEGER NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ==========================================
-- TESTKOSH: ATTEMPT ANSWERS TABLE
-- Student ke selected answers save karne ke liye
-- ==========================================

CREATE TABLE IF NOT EXISTS public.attempt_answers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    attempt_id UUID NOT NULL
        REFERENCES public.test_attempts(id) ON DELETE CASCADE,

    question_id UUID NOT NULL
        REFERENCES public.questions(id) ON DELETE CASCADE,

    selected_option_id UUID
        REFERENCES public.question_options(id) ON DELETE SET NULL,

    -- Ye values server-side calculate hongi
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    marks_awarded NUMERIC(10,2) NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    UNIQUE (attempt_id, question_id)
);

-- ==========================================
-- INDEXES: Database performance ke liye
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_attempts_user_id
ON public.test_attempts(user_id);

CREATE INDEX IF NOT EXISTS idx_attempts_test_id
ON public.test_attempts(test_id);

CREATE INDEX IF NOT EXISTS idx_attempt_answers_attempt_id
ON public.attempt_answers(attempt_id);

-- ==========================================
-- ROW LEVEL SECURITY
-- ==========================================

ALTER TABLE public.test_attempts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.attempt_answers ENABLE ROW LEVEL SECURITY;

-- Student sirf apne attempts dekh sakta hai
CREATE POLICY "Students can view own attempts"
ON public.test_attempts
FOR SELECT
TO authenticated
USING (auth.uid() = user_id);

-- Student sirf apne attempt ke answers dekh sakta hai
CREATE POLICY "Students can view own attempt answers"
ON public.attempt_answers
FOR SELECT
TO authenticated
USING (
    EXISTS (
        SELECT 1
        FROM public.test_attempts
        WHERE test_attempts.id = attempt_answers.attempt_id
        AND test_attempts.user_id = auth.uid()
    )
);

-- Direct student writes abhi allow nahi hain.
-- Answers aur scoring secure server-side function se save honge.

GRANT SELECT ON public.test_attempts TO authenticated;
GRANT SELECT ON public.attempt_answers TO authenticated;
