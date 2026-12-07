# Sinal de Apoio · protótipo Android 0.1

O **Sinal de Apoio** é um aplicativo de acessibilidade para pedir ajuda durante uma sobrecarga sensorial, quando falar ou navegar pelo celular pode ser difícil.

Um toque em **Preciso de ajuda** abre o cartão de comunicação. O app também abre direto no cartão pelo ícone **Sinal de Apoio**.

- Cartão com três instruções, leitura com voz local pt-BR, guia de respiração de 4 s e 6 s, vibração opcional e ruído marrom incluído no app.
- Som e vibração começam desativados. A tela oferece a opção de iniciar o som automaticamente em aberturas futuras. O som pausa durante a leitura e para quando se sai da tela.
- Este protótipo funciona com dados locais. O escopo desta versão é o cartão, os recursos de regulação e o acionamento pelo widget.

**Status:** protótipo Android compilado. A abertura do cartão pelo widget antes do PIN está em validação em aparelho real.

[Baixar o APK de teste no GitHub Actions](https://github.com/rafaelrmayer/sinal-de-apoio/actions/runs/47901200539)

## Compilar

Abra a pasta no Android Studio, com JDK 17, SDK Android 35 e Gradle 8.11.1. Se for usar o terminal, com essas ferramentas instaladas, execute `gradle :app:assembleDebug`. O APK de desenvolvimento será gerado em `app/build/outputs/apk/debug/`. Android 8.1 ou superior para instalar. Para a leitura, configure uma voz portuguesa do Brasil disponível offline no mecanismo de síntese do aparelho.

## Testar em aparelho real

1. Abra o app e confira o cartão, a leitura, o som, a vibração e o botão de pausa. Adicione **Preciso de ajuda** nos widgets da tela inicial.
2. Se o aparelho oferecer widgets na tela de bloqueio, adicione o mesmo widget lá. Ative o modo avião e bloqueie o aparelho com PIN ativo.
3. Toque uma vez no widget. Verifique se o cartão aparece antes de qualquer pedido de desbloqueio. Se o aparelho exigir PIN, anote o modelo e a versão do Android.
4. Ainda em modo avião, teste **Ler em voz alta**. Se o aparelho estiver sem uma voz local em pt-BR, confirme que a mensagem de indisponibilidade aparece e que o cartão continua visível.

## Compilar pelo navegador

Na aba **Actions**, abra **Gerar APK de teste** e execute **Run workflow**.
Ao concluir, baixe **sinal-de-apoio-apk** na seção **Artifacts** e extraia
o arquivo `app-debug.apk` para instalar no Android.
