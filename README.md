# PsiClin

Aplicação multiplataforma para gerenciamento de uma clínica de psicologia, desenvolvida pela equipe PsiClin, da turma de Desenvolvimento de Software Multiplataforma (DSM) da Fatec Itaquera.

## Repositório

https://github.com/eduardajs3/TesteForm

## Integrantes e responsabilidades

| Usuário GitHub | Integrante | Entidades/CRUDs |
| --- | --- | --- |
| `agostinho58` | Agostinho Benigno Monteiro Gutierrez | Agenda e Bloqueio de Agenda |
| `Dalvinha75` | Lindalva Carlos da Silva | Prontuário e Sala de Atendimento |
| `Eduardajs3` | Eduarda Josileide da Silva | Paciente, Horário Disponível e Pagamento |
| `Hush9K` | Afonso Rocha Sprocatti | Funcionário, Convênio e Evolução Clínica |
| `westes.mso` | Westes Mesquita da Silva Oliveira | Psicólogo, Recepcionista e Tipo de Atendimento; contribuições gerais em autenticação, configuração e documentação |

## Sobre a aplicação

O PsiClin reúne em uma única aplicação recursos para organizar a rotina de uma clínica de psicologia: cadastro de pacientes e profissionais, agenda e disponibilidade, salas, convênios, pagamentos, prontuários e evoluções clínicas. A solução centraliza esses dados e oferece operações de criação, consulta, edição e exclusão, além de navegação entre os módulos e controle de acesso por perfil.

O cliente autentica o usuário por uma API REST e utiliza um token JWT nas chamadas protegidas. O projeto contém os aplicativos cliente; o código do servidor/backend não faz parte deste repositório e precisa estar disponível separadamente.

## Tecnologias

- Kotlin Multiplatform e Kotlin
- Compose Multiplatform e Material 3
- Ktor Client para comunicação HTTP/REST
- Kotlin Serialization e kotlinx-datetime
- Navigation 3
- Gradle
- Alvos do cliente: Android, desktop/JVM, JavaScript para navegador e WebAssembly

## Arquitetura e organização

O código de interface e regras do cliente é compartilhado pelo módulo `shared`. As camadas estão organizadas por responsabilidade dentro do código Kotlin:

| Camada/responsabilidade | Pasta |
| --- | --- |
| Modelos de domínio e enums | `shared/src/commonMain/kotlin/edu/front/psi/clin/model/` |
| Acesso a dados e integração com API REST (inclui autenticação e sessão) | `shared/src/commonMain/kotlin/edu/front/psi/clin/api/` |
| Estado e lógica de apresentação dos módulos | `shared/src/commonMain/kotlin/edu/front/psi/clin/viewModel/` |
| Telas de formulário, listagem e autenticação | `shared/src/commonMain/kotlin/edu/front/psi/clin/ui/screens/` |
| Componentes reutilizáveis da interface | `shared/src/commonMain/kotlin/edu/front/psi/clin/ui/componentes/` |
| Rotas e navegação | `shared/src/commonMain/kotlin/edu/front/psi/clin/navigation/` |
| Regras de autorização por perfil | `shared/src/commonMain/kotlin/edu/front/psi/clin/security/` |
| Tema e estilos | `shared/src/commonMain/kotlin/edu/front/psi/clin/ui/theme/` |

O projeto não possui uma camada de backend implementada neste repositório. Os módulos de entrada por plataforma são:

| Plataforma | Pasta |
| --- | --- |
| Android | `androidApp/src/main/` |
| Desktop | `desktopApp/src/main/` |
| Web (JavaScript/WebAssembly) | `webApp/src/webMain/` |

A configuração da URL da API é lida de `.env` ou, se esse arquivo não existir, de `.env.example`. O Gradle gera a configuração Kotlin durante o build por meio do código em `buildSrc/`.

## Entidades e CRUDs

O cliente contém 13 modelos: `Agenda`, `BloqueioAgenda`, `Convenio`, `EvolucaoClinica`, `Funcionario`, `HorarioDisponivel`, `Paciente`, `Pagamento`, `Prontuario`, `Psicologo`, `Recepcionista`, `SalaAtendimento` e `TipoAtendimento`. Cada modelo possui pelo menos cinco campos incluindo o identificador, com tipos como `String`, `Boolean`, `Int` e `Double`.

Para cada entidade há uma classe de integração com a API REST no módulo `api/` (por exemplo, `PacienteAPI`) e um ViewModel no módulo `viewModel/`. Essas classes cumprem o papel de repositório remoto: implementam leitura, criação, atualização e exclusão com `GET`, `POST`, `PUT` e `DELETE`. Os nomes não usam literalmente `RepositorioRemoto`.

Cada CRUD possui telas próprias de listagem e formulário em `ui/screens/<entidade>/`. As listagens apresentam os dados e ações de editar/excluir; o formulário permite gravar e limpar os campos ao criar. O layout visual não precisa ser um card para oferecer essas funcionalidades.

## Instalação, configuração, execução e acesso

### Pré-requisitos

- Git
- JDK 21 (o Gradle Wrapper está configurado para usar essa versão)
- Android Studio e Android SDK, caso deseje executar no Android
- Uma instância acessível do backend REST compatível com os endpoints utilizados pelo cliente

### Obter o projeto e configurar a API

No PowerShell:

```powershell
git clone https://github.com/eduardajs3/TesteForm.git
cd TesteForm
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Edite `.env` e ajuste `API_BASE_URL` para a URL base do backend, sem acrescentar o caminho de um endpoint. O valor versionado em `.env.example` é `http://localhost:8080`. Não coloque senhas, chaves privadas ou outros segredos nesse arquivo. A URL é incorporada ao aplicativo durante a compilação; depois de alterá-la, execute novamente o build.

O backend precisa estar em execução e aceitar as rotas e os formatos esperados pelo cliente. Para o login, o cliente envia `POST /auth/signin` com `email` e `senha`, e espera receber `token` e `role` na resposta. Emuladores Android normalmente precisam acessar o host da máquina por `http://10.0.2.2:8080` em vez de `localhost`; em um dispositivo físico, use um endereço alcançável na rede local. Para o cliente web, configure também o CORS no backend.

### Executar no desktop

```powershell
.\gradlew.bat :desktopApp:run
```

O aplicativo abre em uma janela desktop.

### Executar no navegador

Para o alvo JavaScript:

```powershell
.\gradlew.bat :webApp:jsBrowserDevelopmentRun
```

O Gradle inicia o servidor de desenvolvimento e informa no terminal o endereço local para abrir no navegador. O projeto também configura um alvo WebAssembly.

### Executar no Android

Abra a raiz do projeto no Android Studio, aguarde a sincronização do Gradle e execute a configuração `androidApp` em um emulador ou dispositivo conectado. Para apenas gerar o APK debug pela linha de comando:

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

### Testes

```powershell
.\gradlew.bat :shared:allTests
```
