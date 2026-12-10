# Daystride

Aplicativo Android para organizar tarefas do dia a dia. A tela inicial mostra o progresso e permite filtrar tarefas pendentes e concluídas. Cada tarefa tem um título, uma prioridade (Baixa, Normal ou Alta) e pode incluir notas e tempo estimado em minutos. Na tela de detalhes, é possível editar, concluir, reabrir ou excluir a tarefa. Tarefas salvas sem prioridade aparecem como Normal.

## Pré-requisitos

- Android Studio compatível com Android Gradle Plugin 9.3. Use o JDK incluído no Android Studio. O projeto foi validado com o JBR 25.
- Android SDK Platform 37 e SDK Build-Tools 36.0.0. Instale-os no SDK Manager.
- Emulador ou aparelho Android 8.0 (API 26) ou superior.
- Conexão à internet no primeiro build para baixar o Gradle e as dependências.

## Como executar

1. Abra esta pasta no Android Studio e aguarde a sincronização do Gradle.
2. Inicie um emulador ou conecte um aparelho com depuração USB.
3. Selecione a configuração `app` e clique em **Run**. O aplicativo **Daystride** abre no aparelho ou no painel **Running Devices** do Android Studio.

Para compilar e instalar pelo terminal no Windows, execute na raiz do projeto:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

No macOS ou Linux, use `sh ./gradlew` nos mesmos comandos. No terminal, configure `JAVA_HOME` e `ANDROID_HOME` se o JDK ou o SDK ainda não estiver disponível para o Gradle.

O APK de depuração é gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Bibliotecas

- **AndroidX Activity Compose, Compose Foundation e Material 3** integram a Activity à interface declarativa e fornecem listas, campos, botões e tema.
- **AndroidX Lifecycle** gerencia o ViewModel e a observação de estado conforme o ciclo de vida.
- **Navigation 3** administra as rotas, a pilha e a restauração do estado de navegação.
- **Kotlin Coroutines** executa a leitura e a gravação assíncronas.
- **kotlinx.serialization** converte tarefas em JSON e reconstrói os objetos a partir do arquivo.
- **JUnit e Compose UI Test** executam os testes de validação, navegação e persistência.

## Testes

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

O segundo comando exige um emulador ou aparelho conectado. Os testes exercitam cadastro, edição, conclusão, reabertura, exclusão, restauração do formulário, persistência da prioridade e recuperação de falhas de leitura e gravação.
