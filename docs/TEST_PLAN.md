# Plano de testes e estado de execução

Legenda: ✅ executado e aprovado · ⏳ pendente de execução manual/externa.

| ID | Alvo | Onde | Estado |
|---|---|---|---|
| T01 | AhpEngine, matriz 8×8 do roteiro | `AhpEngineTest.t01_roteiro8x8` | ✅ |
| T02 | TopsisEngine, dados do roteiro | `TopsisEngineTest.t02_roteiroRanking` | ✅ |
| T03 | Exemplo Pondera (AHP, V, ranking) | `AhpEngineTest.t03_ponderaAhp`, `TopsisEngineTest.t03_ponderaFullPipeline` | ✅ |
| T04 | Matriz inconsistente (RC≈0,445) | `AhpEngineTest.t04_inconsistentMatrix` | ✅ |
| T05 | Não recíproca ⇒ erro | `AhpEngineTest.t05_nonReciprocalMatrixFails` | ✅ |
| T06 | 2 critérios | `AhpEngineTest.t06_twoCriteriaAlwaysConsistent` | ✅ |
| T07 | Coluna zerada | `TopsisEngineTest.t07_zeroColumnNoNaN` | ✅ |
| T08 | Alternativas idênticas | `TopsisEngineTest.t08_identicalAlternativesGiveZeroAndWarning` | ✅ |
| T09 | 11 critérios ⇒ erro | `AhpEngineTest.t09_elevenCriteriaFails` | ✅ |
| T10 | UI: RC>0,10 desabilita "Próximo" e destaca par | `UiTests.t10_inconsistentBlocksNextAndHighlightsPair` | ✅ (emulador API 37) |
| T11 | Rede ⇒ cache ⇒ assets ⇒ erro (inclui Retrofit+OkHttp loopback) | `CatalogRepositoryTest` | ✅ (automatizado); ⏳ validar com URL pública em `pondera.catalogUrl` + modo avião |
| T12 | Sensibilidade, peso do Preço 0,3795 ⇒ B≈C≈0,604 | `TopsisEngineTest.t12_sensitivityTieBetweenBAndC` | ✅ |
| T13 | Usabilidade, 3 pessoas fora do grupo, ≤ 5 min | — | ⏳ exige execução manual com usuários |
| T14 | Detalhes do produto, imagem substituta offline | `UiTests.t14_productDetailShowsFieldsAndFallbackImage` | ✅ (emulador API 37) |
| T15 | Ranking: vencedor destacado + pesos AHP | `UiTests.t15_rankingShowsWinnerAndWeights` | ✅ (emulador API 37) |

Extras verificados:
- Desempenho RNF05 (10 critérios × 20 alternativas < 100 ms): `TopsisEngineTest.rnf05_tenCriteriaTwentyAlternativesUnder100ms` (✅).
- Validações do catálogo JSON (incluindo `imageUrl` HTTPS nos assets), snapshot do histórico (`AppUnitTest`) e exportador (`EvaluationExporter`).
- Cobertura JaCoCo em `:core:check`: 100% de linhas no pacote `br.ufu.facom.pondera.core.engine` (meta mínima: 90%).
- **Cenário de referência separado do catálogo:** `core/src/test/.../ReferenceScenarios.kt`. Para reproduzir T03 no app, edite os valores de Notebooks na tela de valores e informe os 10 julgamentos do relatório.
