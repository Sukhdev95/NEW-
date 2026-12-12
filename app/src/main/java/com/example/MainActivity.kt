package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.prefs.AppLanguage
import com.example.di.AppContainer
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.AuthViewModel
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.catalog.DailyQuizScreen
import com.example.ui.screens.catalog.TestCategoryScreen
import com.example.ui.screens.catalog.TopicSelectionScreen
import com.example.ui.screens.catalog.TopicTestsScreen
import com.example.ui.screens.home.AnalyticsScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.home.MainShellScreen
import com.example.ui.screens.profile.NotificationsScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.profile.SupportFeedbackScreen
import com.example.ui.screens.result.AnswerReviewScreen
import com.example.ui.screens.result.ResultScreen
import com.example.ui.screens.revision.RevisionScreen
import com.example.ui.screens.revision.SavedQuestionsScreen
import com.example.ui.screens.test.TestInstructionsScreen
import com.example.ui.screens.test.TestPlayerScreen
import com.example.ui.screens.test.TestPlayerViewModel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.TestKoshTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = AppContainer(applicationContext)

        setContent {
            val language by container.prefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.HINDI)
            val themeMode by container.prefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val windowSizeClass = calculateWindowSizeClass(this)

            TestKoshTheme(themeMode = themeMode) {
                TestKoshNavHost(
                    container = container,
                    language = language,
                    themeMode = themeMode,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                )
            }
        }
    }
}

@Composable
private fun TestKoshNavHost(
    container: AppContainer,
    language: AppLanguage,
    themeMode: AppThemeMode,
    widthSizeClass: androidx.compose.material3.windowsizeclass.WindowWidthSizeClass,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = AppRoute.Splash,
    ) {
        composable<AppRoute.Splash> {
            SplashScreen(
                checkSession = { container.authRepository.restoreSession() != null },
                onNavigateHome = {
                    navController.navigate(AppRoute.Home) {
                        popUpTo<AppRoute.Splash> { inclusive = true }
                    }
                },
                onNavigateAuth = {
                    navController.navigate(AppRoute.Auth) {
                        popUpTo<AppRoute.Splash> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Auth> {
            val vm: AuthViewModel = viewModel(
                factory = simpleFactory { AuthViewModel(container.authRepository, container.prefs) },
            )
            AuthScreen(
                viewModel = vm,
                language = language,
                onAuthSuccess = {
                    navController.navigate(AppRoute.Home) {
                        popUpTo<AppRoute.Auth> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Home> {
            val vm: HomeViewModel = viewModel(
                factory = simpleFactory {
                    HomeViewModel(
                        dashboardRepository = container.dashboardRepository,
                        catalogRepository = container.catalogRepository,
                        analyticsRepository = container.analyticsRevisionRepository,
                        leaderboardRepository = container.leaderboardRepository,
                    )
                },
            )
            MainShellScreen(
                viewModel = vm,
                language = language,
                widthSizeClass = widthSizeClass,
                onOpenNotifications = { navController.navigate(AppRoute.Notifications) },
                onOpenProfile = { navController.navigate(AppRoute.Profile) },
                onOpenCategory = { testType, titleHi, titleEn, descHi, descEn ->
                    navController.navigate(
                        AppRoute.TestCategory(testType, titleHi, titleEn, descHi, descEn),
                    )
                },
                onOpenCurrentAffairs = { navController.navigate(AppRoute.CurrentAffairs) },
                onOpenDailyQuiz = { navController.navigate(AppRoute.DailyQuiz) },
                onOpenRevision = { navController.navigate(AppRoute.Revision) },
                onOpenSavedQuestions = { navController.navigate(AppRoute.SavedQuestions) },
                onOpenSubject = { subj ->
                    navController.navigate(
                        AppRoute.Topics(subj.name, subj.description, subj.subjectIds),
                    )
                },
                onOpenTestInstructions = { test ->
                    navController.navigate(
                        AppRoute.TestInstructions(
                            testId = test.id,
                            testTitle = test.displayTitle(language.isHindi),
                            examName = "",
                            description = test.description,
                            durationMinutes = test.durationMinutes,
                            totalQuestions = test.totalQuestions,
                            totalMarks = test.totalMarks,
                            negativeMarking = test.negativeMarking,
                            negativeMarks = test.negativeMarks,
                            testType = test.testType,
                            originalExamLabels = test.originalExamLabels,
                        ),
                    )
                },
                onOpenResult = { attemptId, title ->
                    navController.navigate(AppRoute.Result(attemptId, title))
                },
                onOpenAnswerReview = { attemptId, title ->
                    navController.navigate(AppRoute.AnswerReview(attemptId, title))
                },
                onOpenAnalytics = { navController.navigate(AppRoute.Analytics) },
                onOpenSupport = { navController.navigate(AppRoute.Support) },
            )
        }

        composable<AppRoute.Analytics> {
            AnalyticsScreen(
                repository = container.analyticsRevisionRepository,
                language = language,
                onBack = { navController.popBackStack() },
            )
        }

        composable<AppRoute.Support> {
            SupportFeedbackScreen(
                repository = container.supportRepository,
                language = language,
                onBack = { navController.popBackStack() },
            )
        }

        composable<AppRoute.Notifications> {
            NotificationsScreen(
                repository = container.analyticsRevisionRepository,
                language = language,
                onBack = { navController.popBackStack() },
            )
        }

        composable<AppRoute.Profile> {
            ProfileScreen(
                repository = container.analyticsRevisionRepository,
                authRepository = container.authRepository,
                prefs = container.prefs,
                language = language,
                themeMode = themeMode,
                onBack = { navController.popBackStack() },
                onOpenSavedQuestions = { navController.navigate(AppRoute.SavedQuestions) },
                onOpenSupport = { navController.navigate(AppRoute.Support) },
                onLoggedOut = {
                    navController.navigate(AppRoute.Auth) {
                        popUpTo(0) { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Topics> { entry ->
            val route = entry.toRoute<AppRoute.Topics>()
            TopicSelectionScreen(
                subjectName = route.subjectName,
                subjectDescription = route.subjectDescription,
                subjectIds = route.subjectIds,
                catalogRepository = container.catalogRepository,
                language = language,
                onBack = { navController.popBackStack() },
                onSelectTopic = { topic ->
                    navController.navigate(
                        AppRoute.TopicTests(
                            subjectName = route.subjectName,
                            topicName = topic.name,
                            subjectIds = route.subjectIds,
                            topicIds = topic.topicIds,
                        ),
                    )
                },
            )
        }

        composable<AppRoute.TopicTests> { entry ->
            val route = entry.toRoute<AppRoute.TopicTests>()
            TopicTestsScreen(
                subjectName = route.subjectName,
                topicName = route.topicName,
                subjectIds = route.subjectIds,
                topicIds = route.topicIds,
                catalogRepository = container.catalogRepository,
                language = language,
                onBack = { navController.popBackStack() },
                onOpenTest = { test ->
                    navController.navigate(
                        AppRoute.TestInstructions(
                            testId = test.id,
                            testTitle = test.displayTitle(language.isHindi),
                            examName = route.subjectName,
                            description = test.description,
                            durationMinutes = test.durationMinutes,
                            totalQuestions = test.totalQuestions,
                            totalMarks = test.totalMarks,
                            negativeMarking = test.negativeMarking,
                            negativeMarks = test.negativeMarks,
                            testType = test.testType,
                            originalExamLabels = test.originalExamLabels,
                        ),
                    )
                },
            )
        }

        composable<AppRoute.TestCategory> { entry ->
            val route = entry.toRoute<AppRoute.TestCategory>()
            TestCategoryScreen(
                testType = route.testType,
                titleHi = route.titleHi,
                titleEn = route.titleEn,
                descriptionHi = route.descriptionHi,
                descriptionEn = route.descriptionEn,
                catalogRepository = container.catalogRepository,
                language = language,
                onBack = { navController.popBackStack() },
                onOpenTest = { test ->
                    navController.navigate(
                        AppRoute.TestInstructions(
                            testId = test.id,
                            testTitle = test.displayTitle(language.isHindi),
                            examName = language.text(route.titleHi, route.titleEn),
                            description = test.description,
                            durationMinutes = test.durationMinutes,
                            totalQuestions = test.totalQuestions,
                            totalMarks = test.totalMarks,
                            negativeMarking = test.negativeMarking,
                            negativeMarks = test.negativeMarks,
                            testType = test.testType,
                            originalExamLabels = test.originalExamLabels,
                        ),
                    )
                },
            )
        }

        composable<AppRoute.CurrentAffairs> {
            TestCategoryScreen(
                testType = "current_affairs",
                titleHi = "करेंट अफेयर्स",
                titleEn = "Current Affairs",
                descriptionHi = "राजस्थान व भारत की समसामयिक घटनाओं के टेस्ट हल करें।",
                descriptionEn = "Practice Rajasthan and India current affairs tests.",
                catalogRepository = container.catalogRepository,
                language = language,
                onBack = { navController.popBackStack() },
                onOpenTest = { test ->
                    navController.navigate(
                        AppRoute.TestInstructions(
                            testId = test.id,
                            testTitle = test.displayTitle(language.isHindi),
                            examName = language.text("करेंट अफेयर्स", "Current Affairs"),
                            description = test.description,
                            durationMinutes = test.durationMinutes,
                            totalQuestions = test.totalQuestions,
                            totalMarks = test.totalMarks,
                            negativeMarking = test.negativeMarking,
                            negativeMarks = test.negativeMarks,
                            testType = test.testType,
                            originalExamLabels = test.originalExamLabels,
                        ),
                    )
                },
            )
        }

        composable<AppRoute.DailyQuiz> {
            DailyQuizScreen(
                catalogRepository = container.catalogRepository,
                language = language,
                onBack = { navController.popBackStack() },
                onOpenTest = { test ->
                    navController.navigate(
                        AppRoute.TestInstructions(
                            testId = test.id,
                            testTitle = test.displayTitle(language.isHindi),
                            examName = language.text("डेली क्विज", "Daily Quiz"),
                            description = test.description,
                            durationMinutes = test.durationMinutes,
                            totalQuestions = test.totalQuestions,
                            totalMarks = test.totalMarks,
                            negativeMarking = test.negativeMarking,
                            negativeMarks = test.negativeMarks,
                            testType = test.testType,
                            originalExamLabels = test.originalExamLabels,
                        ),
                    )
                },
            )
        }

        composable<AppRoute.Revision> {
            RevisionScreen(
                repository = container.analyticsRevisionRepository,
                onBack = { navController.popBackStack() },
                onOpenSavedQuestions = { navController.navigate(AppRoute.SavedQuestions) },
            )
        }

        composable<AppRoute.SavedQuestions> {
            SavedQuestionsScreen(
                catalogRepository = container.catalogRepository,
                revisionRepository = container.analyticsRevisionRepository,
                onBack = { navController.popBackStack() },
            )
        }

        composable<AppRoute.TestInstructions> { entry ->
            val route = entry.toRoute<AppRoute.TestInstructions>()
            TestInstructionsScreen(
                testTitle = route.testTitle,
                examName = route.examName,
                description = route.description,
                durationMinutes = route.durationMinutes,
                totalQuestions = route.totalQuestions,
                totalMarks = route.totalMarks,
                negativeMarking = route.negativeMarking,
                negativeMarks = route.negativeMarks,
                testType = route.testType,
                originalExamLabels = route.originalExamLabels,
                language = language,
                onBack = { navController.popBackStack() },
                onStartTest = {
                    navController.navigate(
                        AppRoute.TestPlayer(
                            testId = route.testId,
                            testTitle = route.testTitle,
                            durationMinutes = route.durationMinutes.coerceAtLeast(1),
                            totalMarks = route.totalMarks.toInt().coerceAtLeast(1),
                        ),
                    )
                },
            )
        }

        composable<AppRoute.TestPlayer> { entry ->
            val route = entry.toRoute<AppRoute.TestPlayer>()
            val vm: TestPlayerViewModel = viewModel(
                factory = simpleFactory {
                    TestPlayerViewModel(
                        testId = route.testId,
                        durationMinutes = route.durationMinutes,
                        testRepository = container.testRepository,
                        catalogRepository = container.catalogRepository,
                        prefs = container.prefs,
                    )
                },
            )
            TestPlayerScreen(
                testTitle = route.testTitle,
                totalMarks = route.totalMarks,
                viewModel = vm,
                onExitDirectly = { navController.popBackStack() },
                onTestSubmitted = { attemptId ->
                    navController.navigate(AppRoute.Result(attemptId, route.testTitle)) {
                        popUpTo<AppRoute.TestPlayer> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.Result> { entry ->
            val route = entry.toRoute<AppRoute.Result>()
            ResultScreen(
                attemptId = route.attemptId,
                testTitle = route.testTitle,
                testRepository = container.testRepository,
                language = language,
                onBack = { navController.popBackStack() },
                onReviewAnswers = { aId, title ->
                    navController.navigate(AppRoute.AnswerReview(aId, title))
                },
                onReattemptTest = { testId, title, duration, marks ->
                    navController.navigate(AppRoute.TestPlayer(testId, title, duration, marks))
                },
                onOpenRevision = { navController.navigate(AppRoute.Revision) },
                onBackToHome = {
                    navController.navigate(AppRoute.Home) {
                        popUpTo<AppRoute.Home> { inclusive = true }
                    }
                },
            )
        }

        composable<AppRoute.AnswerReview> { entry ->
            val route = entry.toRoute<AppRoute.AnswerReview>()
            AnswerReviewScreen(
                attemptId = route.attemptId,
                testTitle = route.testTitle,
                testRepository = container.testRepository,
                catalogRepository = container.catalogRepository,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Suppress("UNCHECKED_CAST")
private fun <T : ViewModel> simpleFactory(creator: () -> T): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = creator() as VM
    }
}
