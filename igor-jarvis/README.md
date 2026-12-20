# Igor Jarvis

Assistente de voz estilo Jarvis para Android, em português.

Versão atual: **2.9**

## O que ele faz

- Conversa por voz e texto em português
- Mostra hora e data
- Faz cálculos
- Cronômetro e temporizador
- Lembretes
- Toca música escolhida no próprio celular ao falar **“iniciar”**
- Imagem flutuante que abre grande ao falar **“iniciar”**
- Botões e comandos para abrir Instagram, Reels e Direct
- Modo Natal, modo combate e status da armadura
- Vozes selecionáveis dentro do app

## Baixar o app

Baixe o arquivo APK na página de **Releases** deste repositório e instale no Android.

Ao instalar por cima de uma versão anterior, as músicas, a imagem e as vozes já escolhidas continuam salvas.

## Privacidade

- A chave do Fish Audio, quando usada, fica salva somente no celular de quem usa o app.
- Músicas e imagem são escolhidas no próprio aparelho e não ficam neste repositório.
- A chave de assinatura do app também não fica neste repositório.

## Código-fonte

Este repositório guarda o código-fonte Android do Igor Jarvis.

Para compilar, é preciso ter o Android SDK e o JDK 17. A assinatura usa uma chave própria, fora do repositório:

```bash
export JARVIS_KEYSTORE=/caminho/para/sua-chave.keystore
export JARVIS_KEYSTORE_PASSWORD='sua-senha'
export JARVIS_KEY_ALIAS='jarvis'
./build.sh
```
