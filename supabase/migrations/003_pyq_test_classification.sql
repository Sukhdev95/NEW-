-- TestKosh: PYQ classification and bilingual test metadata
-- Supabase SQL Editor में एक बार चलाएँ। यह Migration दोबारा चलाने पर भी सुरक्षित है।

-- Questions में PYQ / Practice classification और original exam metadata
ALTER TABLE public.questions
  ADD COLUMN IF NOT EXISTS question_origin text,
  ADD COLUMN IF NOT EXISTS original_exam_name text,
  ADD COLUMN IF NOT EXISTS original_exam_year integer;

-- Tests में bilingual title, topic और optional PYQ metadata
ALTER TABLE public.tests
  ADD COLUMN IF NOT EXISTS title_hi text,
  ADD COLUMN IF NOT EXISTS title_en text,
  ADD COLUMN IF NOT EXISTS topic_id uuid REFERENCES public.topics(id) ON DELETE SET NULL,
  ADD COLUMN IF NOT EXISTS original_exam_name text,
  ADD COLUMN IF NOT EXISTS original_exam_year integer,
  ADD COLUMN IF NOT EXISTS exam_shift text;

-- test_type को text में बदलें ताकि topic_test / pyq जैसे सभी प्रकार स्वीकार हों।
-- पुराने enum/default के कारण ALTER TYPE fail न हो, इसलिए पहले default हटाएँ।
ALTER TABLE public.tests
  ALTER COLUMN test_type DROP DEFAULT;

ALTER TABLE public.tests
  ALTER COLUMN test_type TYPE text USING test_type::text;

-- test_type से जुड़े पुराने CHECK constraints हटाएँ।
DO $$
DECLARE
  constraint_row record;
BEGIN
  FOR constraint_row IN
    SELECT conname
    FROM pg_constraint
    WHERE conrelid = 'public.tests'::regclass
      AND contype = 'c'
      AND pg_get_constraintdef(oid) ILIKE '%test_type%'
  LOOP
    EXECUTE format('ALTER TABLE public.tests DROP CONSTRAINT %I', constraint_row.conname);
  END LOOP;
END $$;

-- नए Test Types की अनुमति
ALTER TABLE public.tests
  ADD CONSTRAINT tests_test_type_allowed_check
  CHECK (
    test_type IS NULL OR test_type IN (
      'pyq',
      'topic_test',
      'practice_test',
      'mock_test',
      'mixed_test',
      'daily_quiz'
    )
  );

-- पुराने Tests के लिए bilingual title fallback
UPDATE public.tests
SET
  title_en = COALESCE(NULLIF(title_en, ''), title),
  title_hi = COALESCE(NULLIF(title_hi, ''), title)
WHERE
  title_en IS NULL OR title_en = ''
  OR title_hi IS NULL OR title_hi = '';

-- Import / filtering के लिए indexes
CREATE INDEX IF NOT EXISTS idx_questions_origin_exam_year
  ON public.questions (question_origin, original_exam_year);

CREATE INDEX IF NOT EXISTS idx_tests_exam_year_shift
  ON public.tests (original_exam_name, original_exam_year, exam_shift);
