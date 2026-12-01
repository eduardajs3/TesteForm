# PsiClin Frontend

Cliente multiplataforma do PsiClin desenvolvido em Kotlin Multiplatform e Compose Multiplatform.

## Stack

- Kotlin 2.4.20
- Compose Multiplatform 1.12.1
- Material 3 1.12.0-alpha03
- Android Gradle Plugin 9.1.1
- Kotlin Wrappers 2026.9.3
- Ktor 3.0.3
- Kotlin Serialization 1.7.3/1.9.0
- Kotlinx Coroutines 1.11.0
- Kotlinx DateTime 0.7.1
- Navigation 3 1.1.1
- Gradle 9.5.1

## Plataformas

- Android: API 24+
- Desktop: JVM
- Web: JavaScript
- Web: WebAssembly

## Funcionalidades

- login com JWT;
- telas de cadastro e consulta;
- dashboard;
- agenda e bloqueios;
- pacientes;
- psicólogos;
- recepcionistas;
- funcionários;
- convênios;
- horários disponíveis;
- salas de atendimento;
- tipos de atendimento;
- prontuários;
- evoluções clínicas;
- pagamentos;
- navegação entre módulos;
- comunicação com o backend via Ktor.

## Estrutura

```text
TesteForm/
├── shared/        código Compose, modelos, view models e APIs compartilhadas
├── androidApp/    aplicação Android
├── desktopApp/   aplicação Desktop
├── webApp/       aplicação Web JS/Wasm
├── buildSrc/     geração da configuração da URL da API
└── docs/         documentação adicional
```

O código compartilhado fica em:

```text
shared/src/commonMain/kotlin/edu/front/psi/clin/
├── api/           clientes REST e gerenciamento de sessão
├── model/         modelos serializáveis
├── view/          telas Compose
├── viewModel/     estado e regras da interface
└── navigation/    rotas
```

## Pré-requisitos

- JDK 21 recomendado;
- Android Studio, quando usar Android;
- Android SDK 37;
- navegador moderno para a versão Web;
- backend do PsiClin em execução ou URL publicada;

## Configuração da API

O frontend gera a constante `ApiConfig.BASE_URL` durante o build.

```powershell
Copy-Item .env.example .env
```

Conteúdo recomendado:

```properties
API_BASE_URL=http://localhost:8080
```

Para usar o backend publicado:

```properties
API_BASE_URL=https://<host-da-api>
```

Precedência:

1. `.env`;
2. `.env.example`, caso `.env` não exista.

Uma URL válida deve usar `http://` ou `https://`. Barras finais são removidas automaticamente.

Os clientes REST usam o token JWT armazenado em `SessionManager` no header `Authorization: Bearer <token>`.

## Executar no Desktop

```powershell
.\gradlew.bat :desktopApp:run
```

## Executar na Web

JavaScript:

```powershell
.\gradlew.bat :webApp:jsBrowserDevelopmentRun
```

WebAssembly:

```powershell
.\gradlew.bat :webApp:wasmJsBrowserDevelopmentRun
```

Abra o endereço informado pelo Gradle no navegador.

## Executar no Android

Conecte um dispositivo ou abra um emulador no Android Studio:

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

O arquivo final é copiado para:

```text
androidApp/build/outputs/PsiClin/PsiClin.apk
```

Você também pode abrir o projeto no Android Studio e executar o módulo `androidApp`.

## Build Desktop distribuível

Com Compose Desktop, pacotes nativos podem ser gerados por tarefas do Gradle. Consulte as tarefas disponíveis com:

```powershell
.\gradlew.bat tasks --all
```

O nome do pacote configurado é `PsiClin`, versão `1.0.0`.

## APIs consumidas

| Classe | Recursos REST |
|---|---|
| `AgendaAPI` | `/agendas` |
| `BloqueioAgendaAPI` | `/bloqueios-agenda` |
| `ConvenioAPI` | `/convenios` |
| `EvolucaoClinicaAPI` | `/evolucoes-clinicas` |
| `FuncionarioAPI` | `/funcionarios` |
| `HorarioDisponivelAPI` | `/horarios-disponiveis` |
| `PacienteAPI` | `/pacientes` |
| `PagamentoAPI` | `/pagamentos` |
| `ProntuarioAPI` | `/prontuarios` |
| `PsicologoAPI` | `/psicologos` |
| `RecepcionistaAPI` | `/recepcionistas` |
| `SalaAtendimentoAPI` | `/salas-atendimento` |
| `TipoAtendimentoAPI` | `/tipos-atendimento` |

## Autenticação no cliente

`AuthAPI.login` chama `POST /auth/signin`. A resposta fornece token e perfil, armazenados em `SessionManager`.

O cliente salva apenas o estado da sessão necessário para os requests autenticados. Erros HTTP são convertidos em mensagens pelas classes de API antes de serem exibidos na interface.

## Documentação complementar

- [Explicação do login JWT e da URL da API](./docs/explicacao-login-jwt-e-url-api.md)
- [Backend](../PsiClin-Backend/README.md)
