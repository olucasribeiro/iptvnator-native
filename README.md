# Iptvnator for android

Player IPTV nativo para **Android** e **Android TV** (foco em desempenho e fluidez na Mi Box 3 e celulares), construído com **Kotlin**, **Jetpack Compose** e **Media3 (ExoPlayer)** em uma arquitetura Gradle multi-módulo.

## 🚀 Arquitetura de Módulos

O projeto separa completamente a interface de **celular** e **TV**, compartilhando 100% da lógica de negócio, rede, banco de dados e reprodução nos módulos `:core`:

| Módulo | Responsabilidade |
| :--- | :--- |
| `:app-mobile` | Interface Android para celular (Material 3, toque, player 16:9). Pacote: `com.lucas.iptvnator.mobile`. |
| `:app-tv` | Interface Android TV / Mi Box 3 (Compose for TV, foco D-Pad nativo, `LEANBACK_LAUNCHER`). Pacote: `com.lucas.iptvnator.tv`. |
| `:core:model` | Data classes compartilhadas (`XtreamCredentials`, `Channel`, `XtreamCategory`, `XtreamLiveStream`). |
| `:core:network` | Cliente Retrofit + OkHttp para API Xtream Codes (`player_api.php`) e parser M3U/M3U8. |
| `:core:database` | Banco local Room + KSP (`PlaylistEntity`, `FavoriteEntity`, DAOs e singleton `IptvDatabase`). |
| `:core:player` | Controlador Media3 ExoPlayer (`IptvPlayerController`) com suporte a HLS, MPEG-TS e User-Agent customizado. |

## ✨ Recursos Implementados

- Separação nativa entre build de **Celular** e **Android TV** (zero WebView).
- Suporte a **Xtream Codes** (`get_live_categories`, `get_live_streams`) e parser **M3U**.
- Persistência local de playlists e favoritos com **Room**.
- Telas de login dedicadas: `XtreamLoginScreen` (Material 3) e `TvXtreamLoginScreen` (D-Pad).
- Carregamento automático da playlist ativa salva ao abrir o app.
- Suporte a streams `http://` (`usesCleartextTraffic="true"`).

## 🛠️ Stack Principal

- **Kotlin** 2.1.0 + **KSP** 2.1.0-1.0.29
- **Jetpack Compose** (BOM 2025.01.00) & **Compose for TV** (`tv-material` 1.0.0)
- **AndroidX Media3** (ExoPlayer + HLS + UI) 1.5.1
- **Retrofit** 2.11.0 + **OkHttp** 4.12.0
- **Room** 2.6.1

## 📦 Build (GitHub Actions)

A cada `push` na branch `main` (ou via `workflow_dispatch`), o workflow `.github/workflows/android-build.yml` compila e publica os dois APKs separadamente na aba **Actions**:

- `iptvnator-mobile-debug` (`app-mobile/build/outputs/apk/debug/*.apk`)
- `iptvnator-tv-debug` (`app-tv/build/outputs/apk/debug/*.apk`)

### Build local (opcional)
```bash
gradle :app-mobile:assembleDebug :app-tv:assembleDebug --no-daemon

