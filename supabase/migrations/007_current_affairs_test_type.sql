-- TestKosh: Current Affairs Test Type
-- Supabase SQL Editor में एक बार चलाएँ। यह Migration दोबारा चलाने पर भी सुरक्षित है।

-- Existing Test Types को सुरक्षित रखते हुए Current Affairs जोड़ें।
ALTER TABLE public.tests
  DROP CONSTRAINT IF EXISTS tests_test_type_allowed_check;

ALTER TABLE public.tests
  ADD CONSTRAINT tests_test_type_allowed_check
  CHECK (
    test_type IS NULL OR test_type IN (
      'pyq',
      'topic_test',
      'practice_test',
      'mock_test',
      'mixed_test',
      'daily_quiz',
      'current_affairs'
    )
  );

-- Category-wise Published Tests को तेज़ी से लोड करने के लिए।
CREATE INDEX IF NOT EXISTS idx_tests_published_type_created
  ON public.tests (test_type, created_at DESC)
  WHERE is_published = true;
