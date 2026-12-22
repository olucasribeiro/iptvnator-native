# Iptvnator for android

Player IPTV nativo para **Android** e **Android TV** (com foco em desempenho na Mi Box 3 e em celulares), construído com **Kotlin**, **Jetpack Compose** e **Media3 (ExoPlayer)** em uma arquitetura Gradle multi-módulo.

## Por que mudamos para uma arquitetura nativa?

O projeto começou como uma adaptação do IPTVnator original utilizando **Angular + Nx + Capacitor**. Embora tenha sido possível gerar o APK e instalar em dispositivos de teste, a abordagem baseada em **WebView** trouxe limitações práticas difíceis de contornar:

- **Baixa responsividade na Android TV (Mi Box 3):** a camada WebView consumia muita memória e deixava a navegação com o controle remoto (D-Pad) lenta e travada.
- **Problemas de renderização no celular:** erros gráficos de contexto (`EGL_BAD_ATTRIBUTE`) impediam a interface de carregar corretamente em alguns aparelhos.
- **Foco e player:** gerenciar foco D-Pad no DOM e contornar limitações de reprodução em vídeo via browser exigia workarounds constantes.

A migração para **Kotlin + Jetpack Compose + Media3 (ExoPlayer)** resolve esses pontos na raiz:
- **Zero WebView:** interface 100% nativa, leve e fluida tanto no toque (celular) quanto no controle remoto (TV).
- **Foco D-Pad nativo:** o módulo `:app-tv` usa **Compose for TV** (`androidx.tv.material3`), feito especificamente para Android TV.
- **Player robusto:** o **Media3 (ExoPlayer)** oferece suporte nativo a HLS, MPEG-TS, redirecionamentos entre protocolos e `User-Agent` customizado.

## Arquitetura de Módulos

O projeto separa as interfaces de **celular** e **TV**, compartilhando a lógica de negócio, rede, banco de dados e player nos módulos `:core`:

| Módulo | Responsabilidade |
| :--- | :--- |
| `:app-mobile` | App Android para celular (Material 3, toque, player 16:9). Pacote: `com.lucas.iptvnator.mobile`. |
| `:app-tv` | App Android TV / Mi Box 3 (Compose for TV, foco D-Pad nativo, `LEANBACK_LAUNCHER`). Pacote: `com.lucas.iptvnator.tv`. |
| `:core:model` | Data classes compartilhadas (`XtreamCredentials`, `Channel`, `XtreamCategory`, `XtreamLiveStream`). |
| `:core:network` | Cliente Retrofit + OkHttp para API Xtream Codes (`player_api.php`) e parser M3U/M3U8. |
| `:core:database` | Persistência local com Room + KSP (`IptvDatabase`, `PlaylistEntity`, `FavoriteEntity`, DAOs). |
| `:core:player` | Controlador Media3 ExoPlayer (`IptvPlayerController`) com HLS, MPEG-TS e User-Agent customizado. |

## Recursos Implementados

- Builds separados e independentes para **Celular** (`:app-mobile`) e **Android TV** (`:app-tv`).
- Suporte a **Xtream Codes** (`get_live_categories`, `get_live_streams`) e parser **M3U**.
- Persistência local de playlists e favoritos via **Room + KSP**.
- Telas de login dedicadas: `XtreamLoginScreen` (Material 3 no celular) e `TvXtreamLoginScreen` (foco D-Pad na TV).
- Carregamento automático da playlist ativa salva ao abrir o app.
- Botão **Trocar Lista / Sair** para desativar a playlist atual no Room e retornar ao login sem perder os dados salvos.
- Suporte a streams `http://` (`usesCleartextTraffic="true"`).

## Stack Principal

- **Kotlin** 2.1.0 + **KSP** 2.1.0-1.0.29
- **Jetpack Compose** (BOM 2025.01.00) & **Compose for TV** (`tv-material` 1.0.0)
- **AndroidX Media3** (ExoPlayer + HLS + UI) 1.5.1
- **Retrofit** 2.11.0 + **OkHttp** 4.12.0
- **Room** 2.6.1

## Build (GitHub Actions)

A cada `push` na branch `main` (ou via `workflow_dispatch`), o workflow `.github/workflows/android-build.yml` compila e publica os dois APKs separadamente na aba **Actions**:

- `iptvnator-mobile-debug` (`app-mobile/build/outputs/apk/debug/*.apk`)
- `iptvnator-tv-debug` (`app-tv/build/outputs/apk/debug/*.apk`)

### Build local (opcional)
```bash
gradle :app-mobile:assembleDebug :app-tv:assembleDebug --no-daemon

```
## Créditos e Aviso Legal

Este projeto foi originalmente inspirado no **[IPTVnator](https://github.com/4gray/iptvnator)**, criado por **4gray** (sob licença MIT).

- **Reescrita independente:** O **Iptvnator for android** é uma implementação 100% nativa e independente em Kotlin, Jetpack Compose e Media3 (ExoPlayer). Nenhum código-fonte do projeto original em Angular/Nx é reutilizado neste repositório.
- **Não oficial:** Este aplicativo não possui afiliação oficial, endosso ou patrocínio do projeto IPTVnator original ou de seu mantenedor.
- **Sem conteúdo incluso:** O aplicativo é apenas um player. Ele não fornece, hospeda ou distribui listas IPTV, canais, filmes ou séries. O usuário é responsável pelo conteúdo que adiciona.

## Licença

Distribuído sob a licença **MIT**. Veja o arquivo [LICENSE](LICENSE) para mais detalhes.