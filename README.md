# PDM_Grupo2_AppPondera
Trabalho final da matéria Programação Para Dispositivos Móveis (PDM), semestre 2026/2. Integrantes do grupo (2): Ananda Carolliny de Sá e Silva, Eduardo Candido Guimarães, Murilo Moretto Simões e Willian de Souza Franco. 

Trabalho final da disciplina **Programação para Dispositivos Móveis (FACOM32503)** — Bacharelado em Sistemas de Informação, Universidade Federal de Uberlândia (UFU), semestre **2026/2**.

Aplicativo Android desenvolvido em **Kotlin**, **Jetpack Compose** e arquitetura **MVVM** para apoio à tomada de decisão multicritério. O usuário realiza comparações pareadas entre critérios (AHP, Escala Fundamental de Saaty 1–9), o sistema valida a coerência lógica em tempo real ($RC \le 0,10$) e ranqueia as alternativas pelo método **TOPSIS**.

* **Categorias disponíveis (dados demonstrativos / fictícios):** Notebooks Corporativos e Smartphones Premium.
* **Protótipo navegável (Figma):** [Acessar protótipo da Etapa 1](https://www.figma.com/proto/KOQ74lzP30SMXB6mEAtcle/Trabalho-PDM?node-id=81-122&t=1hdpaPECrDtLBqUG-0&scaling=scale-down&content-scaling=fixed&page-id=0%3A1)

---

## Equipe (Grupo 2)

| Integrante | Papel no Projeto | Responsabilidades Principais |
| :--- | :--- | :--- |
| **Murilo Moretto Simões** | Líder do Projeto e Dev Android | Coordenação geral, cronograma, revisão de PRs, telas e navegação |
| **Eduardo Candido Guimarães** | Desenvolvedor Android | Telas em Jetpack Compose, integração com ViewModel, motores AHP/TOPSIS e testes de UI |
| **Ananda Carolliny de Sá e Silva** | Engenheira de Dados | Modelagem de entidades, catálogo JSON remoto, Retrofit, cache em Room e testes de repositório |
| **Willian de Souza Franco** | Designer / UX | Prototipagem no Figma, identidade visual, validação de usabilidade e relatório de testes |

---

## Como Abrir, Compilar e Testar

1. **Ambiente:** Abra a pasta `Pondera/` no **Android Studio (Ladybug ou superior)** com **JDK 17+** (ou JBR embutido).
2. **Testes do núcleo matemático (`:core`) + cobertura JaCoCo (meta $\ge 90\%$):**
   ```bash
   ./gradlew :core:check
   ```
3. **Testes unitários do aplicativo (`:app`):**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. **Testes instrumentados de UI (emulador ou dispositivo conectado):**
   ```bash
   ./gradlew :app:connectedDebugAndroidTest
   ```
5. **Gerar APK de depuração:**
   ```bash
   ./gradlew :app:assembleDebug
   ```

---

## Instalação (APK)

O instalador compilado (**`app-debug.apk`**) está disponível na aba de **Releases** deste repositório:

**[Baixar Pondera v1.0.0 (APK)](https://github.com/morettosimoes/PDM_Grupo2_AppPondera/releases/latest)**

### Como instalar no Android:
1. Acesse o link acima pelo navegador do seu celular ou computador.
2. Em **Assets**, baixe o arquivo `app-debug.apk`.
3. Abra o arquivo baixado no dispositivo Android e autorize a opção **"Instalar apps desconhecidos"** (caso solicitado pelo sistema).

## Fonte de Dados Remota (HTTPS / JSON)

O catálogo de categorias, critérios e produtos é servido via JSON estático hospedado no GitHub Pages (esquema documentado em `docs/DATA_MODEL.md` e arquivo publicado a partir de `docs/catalog.json`):

* **Endpoint ativo:** `https://morettosimoes.github.io/PDM_Grupo2_AppPondera/catalog.json`
* **Configuração no build:** Definida em `gradle.properties` pela propriedade:
  ```properties
  pondera.catalogUrl=https://morettosimoes.github.io/PDM_Grupo2_AppPondera/catalog.json
  ```
* **Estratégia de resiliência (Offline-First):** O aplicativo consulta a URL remota via Retrofit/OkHttp (timeout de 10 s); em caso de indisponibilidade de rede, utiliza o cache persistido localmente via **Room** e, na ausência de cache, recorre ao fallback embutido em `app/src/main/assets/catalog.json` (identificado como demonstrativo).
* **Imagens:** Carregadas remotamente via `imageUrl` utilizando **Coil** com cache em disco e fallback offline para `ic_product_placeholder`.

---

## Arquitetura e Estrutura do Repositório

* **`:core`** — Módulo Kotlin puro (sem dependências do framework Android): modelos de domínio, `AhpEngine`, `TopsisEngine`, `EvaluationRunner`, `SensitivityAnalyzer` e `EvaluationExporter`.
* **`:app`** — Camada Android com **Jetpack Compose** (Material 3, tipografia Inter), navegação com rotas tipadas (`navigation-compose`), `ViewModels` reativos (`StateFlow`), `Retrofit`/`OkHttp`, `Room` (cache e histórico de avaliações) e `Coil`.
* **`docs/`** — Documentação técnica complementar:
  * `docs/ARCHITECTURE.md` — Visão das camadas MVVM e injeção de dependências (`AppContainer`).
  * `docs/DATA_MODEL.md` — Estrutura das entidades e esquema do catálogo JSON.
  * `docs/MATHEMATICAL_METHODS.md` — Formulação do AHP e TOPSIS.
  * `docs/TEST_PLAN.md` — Plano de verificação e casos de teste (`T01` a `T15`).
  * `docs/USER_GUIDE.md` — Guia rápido de uso do aplicativo.

---

## Decisões Técnicas e Alinhamentos com a Etapa 1

* **Cálculo de pesos no AHP:** Obtido pela média geométrica das linhas normalizadas, reproduzindo integralmente os valores de referência do roteiro da disciplina (`T01`, `T02` e `T03`).
* **Correção na paleta de cores:** O código `#2124D8E` especificado no documento da Etapa 1 possuía 7 dígitos hexadecimais e foi ajustado para `#2124D8` em `Color.kt`, mantendo contraste acessível com o âmbar (`#FFBF00`).
* **Tipografia e navegação:** Família de fontes **Inter** embutida em `app/src/main/res/font/` e rotas tipadas via `@Serializable` em `PonderaNavHost.kt`.
* **Injeção de dependências:** Centralizada manualmente em `AppContainer.kt`.
* **Status final:** Motor matemático (`97%` de cobertura de linhas no `:core`), integração remota (`HTTP 200`), persistência local e testes automatizados concluídos; resta apenas registrar as evidências do teste de usabilidade (`T13`) no relatório final.
