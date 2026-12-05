# Arquitetura

Quatro responsabilidades, dois módulos Gradle.

| Camada | Onde | Conteúdo |
|---|---|---|
| UI | `:app` `ui/` | Compose + Material 3. Telas sem estado (`*Content`) recebem estado e eventos; **nenhuma fórmula**. |
| Apresentação | `:app` `presentation/` | `CatalogViewModel` (escopo da Activity), `EvaluationViewModel` (escopo do grafo `evaluation`), `HistoryViewModel`, `HistoryDetailViewModel`. `StateFlow`, cálculos em `Dispatchers.Default`. |
| Domínio | `:core` | Modelos, validações, `AhpEngine`, `TopsisEngine`, `SensitivityAnalyzer`, `EvaluationRunner`, `EvaluationExporter`. Sem `android.*`, Compose, Room ou Retrofit (RNF02). |
| Dados | `:app` `data/` | `CatalogRepository` (rede → cache Room → assets), `HistoryRepository`, DTOs, Room, Retrofit. |

## Fluxo de estado
`UI → evento → ViewModel → (Default) Engine → StateFlow → UI`. `EvaluationViewModel` guarda julgamentos e valores, sobrevive a rotação e a avanço/retorno. Resultado de processamento chega à navegação por `Channel` (evento de uma vez só).

## Navegação
`Splash → Categories → [EvaluationGraph: Products(categoryId) → Ahp → Values → Summary → Ranking → Analysis]`; `ProductDetail(categoryId, productId)` (detalhes), `History`, `HistoryDetail(id)`. Rotas tipadas via `@Serializable` (`navigation-compose`). "Nova avaliação" faz `popUpTo<Categories>`, destruindo o grafo e o `EvaluationViewModel`.

## Dados e cache
1. Remoto (Retrofit, timeout 10 s, `@Url` = `BuildConfig.CATALOG_URL`) → valida → grava texto no Room.
2. Falha → cache Room (revalidado; cache corrompido é ignorado).
3. Sem cache → `assets/catalog.json` (demonstrativo).
4. Nada válido → `ErrorState` com "Tentar novamente".
A UI não conhece a origem. Trocar por Firebase = nova implementação de `CatalogRepository`.

## Concorrência
`process()` ignora toque repetido (`processing`) e desabilita o botão. Jobs de AHP/sensibilidade são cancelados ao chegar novo valor.
