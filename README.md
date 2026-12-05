<<<<<<< HEAD
# PDM_Grupo2_AppPondera
Trabalho final da matéria Programação Para Dispositivos Móveis (PDM), semestre 2026/2. Integrantes do grupo (2): Ananda Carolliny de Sá e Silva, Eduardo Candido Guimaraes, Murilo Moretto Simões e Willian de Souza Franco. 
=======
# Pondera — Avaliação comparativa multicritério (AHP-TOPSIS)

App Android (Kotlin, Jetpack Compose, MVVM) da disciplina FACOM32503 (UFU). O usuário compara critérios dois a dois (AHP, escala de Saaty), o app valida a consistência (`RC ≤ 0,10`) e ranqueia as alternativas com TOPSIS.
Categorias: **Notebooks corporativos** e **Smartphones premium** (dados **demonstrativos**, fictícios).

## Como abrir e rodar
1. Android Studio (Ladybug ou mais novo), JDK 17+ (configurado em `gradle.properties` para JBR 21). Abra a pasta `Pondera/`.
2. Testes do núcleo (JVM) + verificação JaCoCo (mínimo de 90% no pacote `engine`):
   ```bash
   ./gradlew :core:check
   ```
3. Testes unitários do app (JVM):
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Testes instrumentados de UI (emulador/dispositivo conectado):
   ```bash
   ./gradlew :app:connectedDebugAndroidTest
   ```
5. Build do APK debug:
   ```bash
   ./gradlew :app:assembleDebug
   ```

## Fonte remota (HTTPS/JSON)
O catálogo é um JSON estático (formato em [docs/DATA_MODEL.md](docs/DATA_MODEL.md); arquivo pronto para publicação em [docs/catalog.json](docs/catalog.json)).

1. Ao subir o projeto no GitHub (branch `main`), o workflow `.github/workflows/pages.yml` publica `docs/catalog.json` no GitHub Pages (ative em **Settings → Pages → Source: GitHub Actions**).
2. Informe a URL HTTPS gerada em `gradle.properties`:
   ```properties
   pondera.catalogUrl=https://SEU-USUARIO.github.io/NOME-DO-REPO/catalog.json
   ```
3. Sem URL configurada, o app tenta cache Room e depois usa `app/src/main/assets/catalog.json` (demonstrativo).
4. Os produtos trazem `imageUrl` HTTPS para carregamento remoto via Coil com cache em disco e fallback offline para `ic_product_placeholder`.

## Estrutura
- `:core` — Kotlin puro (sem dependências Android): modelos, `AhpEngine`, `TopsisEngine`, `EvaluationRunner`, `SensitivityAnalyzer`, `EvaluationExporter`.
- `:app` — Jetpack Compose (Material 3, fonte `Inter`), rotas tipadas (`navigation-compose`), ViewModels (`StateFlow`), Retrofit/OkHttp (timeout 10 s), Room (cache e histórico), Coil.
- `docs/` — Arquitetura ([ARCHITECTURE.md](docs/ARCHITECTURE.md)), modelo de dados ([DATA_MODEL.md](docs/DATA_MODEL.md)), matemática ([MATHEMATICAL_METHODS.md](docs/MATHEMATICAL_METHODS.md)), plano de testes ([TEST_PLAN.md](docs/TEST_PLAN.md)) e guia do usuário ([USER_GUIDE.md](docs/USER_GUIDE.md)).

## Decisões e alinhamentos com a Entrega 1
- Pesos por **média geométrica** das linhas normalizada (decisão documentada na Entrega 1; reproduz os valores do roteiro em T01/T02/T03).
- Azul `#2124D8E` do relatório tinha 7 dígitos hex; corrigido para `#2124D8` em `Color.kt`.
- Tipografia **Inter** embutida em `app/src/main/res/font/`.
- Rotas tipadas via `@Serializable` em `PonderaNavHost.kt`.
- Injeção de dependência manual centralizada em `AppContainer`.
- **Pendente fora do código:** configurar `pondera.catalogUrl` após publicar no GitHub Pages, concluir o fluxo de branches/PRs no GitHub e realizar o teste de usabilidade T13 com 3 pessoas fora do grupo.
>>>>>>> df9f6e6 (Envio)
