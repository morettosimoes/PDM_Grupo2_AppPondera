package br.ufu.facom.pondera.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import br.ufu.facom.pondera.di.AppContainer
import br.ufu.facom.pondera.domain.Catalog
import br.ufu.facom.pondera.presentation.catalog.CatalogUiState
import br.ufu.facom.pondera.presentation.catalog.CatalogViewModel
import br.ufu.facom.pondera.presentation.evaluation.EvaluationEvent
import br.ufu.facom.pondera.presentation.evaluation.EvaluationViewModel
import br.ufu.facom.pondera.presentation.history.HistoryDetailViewModel
import br.ufu.facom.pondera.presentation.history.HistoryViewModel
import br.ufu.facom.pondera.ui.components.ErrorState
import br.ufu.facom.pondera.ui.components.LoadingState
import br.ufu.facom.pondera.ui.screens.AhpContent
import br.ufu.facom.pondera.ui.screens.AnalysisContent
import br.ufu.facom.pondera.ui.screens.CategoriesScreen
import br.ufu.facom.pondera.ui.screens.HistoryDetailScreen
import br.ufu.facom.pondera.ui.screens.HistoryScreen
import br.ufu.facom.pondera.ui.screens.ProductDetailScreen
import br.ufu.facom.pondera.ui.screens.ProductsScreen
import br.ufu.facom.pondera.ui.screens.RankingContent
import br.ufu.facom.pondera.ui.screens.SplashScreen
import br.ufu.facom.pondera.ui.screens.SummaryContent
import br.ufu.facom.pondera.ui.screens.ValuesContent
import kotlinx.serialization.Serializable

/** Rotas tipadas (Navigation Compose). Apenas IDs trafegam nas rotas; o estado fica nos ViewModels. */
object Routes {
    @Serializable data object Splash
    @Serializable data object Categories
    @Serializable data object History
    @Serializable data class HistoryDetail(val id: Long)

    /** Grafo da avaliação: o EvaluationViewModel vive no escopo deste grafo. */
    @Serializable data object EvaluationGraph
    @Serializable data class Products(val categoryId: String = "")
    @Serializable data class ProductDetail(val categoryId: String, val productId: String)
    @Serializable data object Ahp
    @Serializable data object Values
    @Serializable data object Summary
    @Serializable data object Ranking
    @Serializable data object Analysis
}

@Composable
private fun evalViewModel(nav: NavHostController, entry: NavBackStackEntry, container: AppContainer): EvaluationViewModel {
    val parent = remember(entry) { nav.getBackStackEntry<Routes.EvaluationGraph>() }
    return viewModel(viewModelStoreOwner = parent, factory = container.evaluationViewModelFactory)
}

@Composable
private fun CatalogGate(state: CatalogUiState, onRetry: () -> Unit, content: @Composable (CatalogUiState.Success) -> Unit) {
    when (state) {
        is CatalogUiState.Success -> content(state)
        is CatalogUiState.Error -> ErrorState(state.message, onRetry)
        else -> LoadingState("Carregando catálogo…")
    }
}

@Composable
fun PonderaNavHost(container: AppContainer) {
    val nav = rememberNavController()
    val catalogVm: CatalogViewModel = viewModel(factory = container.catalogViewModelFactory)
    val catalogState by catalogVm.state.collectAsStateWithLifecycle()
    val catalog = (catalogState as? CatalogUiState.Success)?.catalog

    fun goCategories() = nav.navigate(Routes.Categories) {
        popUpTo<Routes.Categories> { inclusive = true }
    }

    NavHost(nav, startDestination = Routes.Splash) {
        composable<Routes.Splash> {
            SplashScreen(
                state = catalogState,
                onReady = {
                    nav.navigate(Routes.Categories) {
                        popUpTo<Routes.Splash> { inclusive = true }
                    }
                },
                onRetry = catalogVm::load
            )
        }
        composable<Routes.Categories> {
            CatalogGate(catalogState, catalogVm::load) { success ->
                CategoriesScreen(
                    catalog = success.catalog,
                    source = success.source,
                    onCategory = { nav.navigate(Routes.Products(it)) },
                    onHistory = { nav.navigate(Routes.History) { launchSingleTop = true } }
                )
            }
        }
        composable<Routes.History> {
            val vm: HistoryViewModel = viewModel(factory = container.historyViewModelFactory)
            val items by vm.items.collectAsStateWithLifecycle()
            HistoryScreen(
                items = items,
                onOpen = { nav.navigate(Routes.HistoryDetail(it)) },
                onDelete = vm::delete,
                onCategories = { goCategories() }
            )
        }
        composable<Routes.HistoryDetail> { entry ->
            val route = entry.toRoute<Routes.HistoryDetail>()
            val vm: HistoryDetailViewModel = viewModel(key = "history-${route.id}", factory = container.historyDetailFactory(route.id))
            val state by vm.state.collectAsStateWithLifecycle()
            HistoryDetailScreen(state, onCriterion = vm::selectCriterion, onWeight = vm::updateSensitivity, onBack = { nav.popBackStack() })
        }

        navigation<Routes.EvaluationGraph>(startDestination = Routes.Products::class) {
            composable<Routes.Products> { entry ->
                val vm = evalViewModel(nav, entry, container)
                val route = entry.toRoute<Routes.Products>()
                val data = catalog?.find(route.categoryId)
                ProductsScreen(
                    data = data,
                    onBack = { nav.popBackStack() },
                    onDetails = { productId -> nav.navigate(Routes.ProductDetail(route.categoryId, productId)) },
                    onStart = { data?.let { d -> vm.start(d); nav.navigate(Routes.Ahp) } }
                )
            }
            composable<Routes.ProductDetail> { entry ->
                val route = entry.toRoute<Routes.ProductDetail>()
                val categoryData = catalog?.find(route.categoryId)
                    ?: catalog?.categories?.firstOrNull { c -> c.products.any { it.id == route.productId } }
                ProductDetailScreen(categoryData, route.productId, onBack = { nav.popBackStack() })
            }
            composable<Routes.Ahp> { entry ->
                val vm = evalViewModel(nav, entry, container)
                val st by vm.state.collectAsStateWithLifecycle()
                AhpContent(
                    state = st,
                    onJudgment = vm::setJudgment,
                    onNext = { vm.setStep(0); nav.navigate(Routes.Values) },
                    onBack = { nav.popBackStack() }
                )
            }
            composable<Routes.Values> { entry ->
                val vm = evalViewModel(nav, entry, container)
                val st by vm.state.collectAsStateWithLifecycle()
                val previous = { if (st.valuesStep == 0) nav.popBackStack() else vm.previousStep() }
                BackHandler(enabled = st.valuesStep > 0) { vm.previousStep() }
                ValuesContent(
                    state = st,
                    onChange = vm::setValue,
                    onPrevious = { previous() },
                    onNext = vm::nextStep,
                    onFinish = { nav.navigate(Routes.Summary) },
                    onBack = { previous() }
                )
            }
            composable<Routes.Summary> { entry ->
                val vm = evalViewModel(nav, entry, container)
                val st by vm.state.collectAsStateWithLifecycle()
                LaunchedEffect(vm) { vm.events.collect { if (it is EvaluationEvent.GoToRanking) nav.navigate(Routes.Ranking) } }
                SummaryContent(st, onProcess = vm::process, onBack = { nav.popBackStack() })
            }
            composable<Routes.Ranking> { entry ->
                val vm = evalViewModel(nav, entry, container)
                val st by vm.state.collectAsStateWithLifecycle()
                RankingContent(st.result, onAnalysis = { nav.navigate(Routes.Analysis) }, onBack = { nav.popBackStack() })
            }
            composable<Routes.Analysis> { entry ->
                val vm = evalViewModel(nav, entry, container)
                val st by vm.state.collectAsStateWithLifecycle()
                AnalysisContent(
                    result = st.result,
                    onCriterion = vm::selectSensitivityCriterion,
                    onWeight = vm::updateSensitivity,
                    onHistory = { nav.navigate(Routes.History) { launchSingleTop = true } },
                    onNewEvaluation = { goCategories() },
                    onBack = { nav.popBackStack() }
                )
            }
        }
    }
}
