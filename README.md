<p align="center">
  <img src="docs/banner.jpg" width="100%" alt="Animega, a manga reader and anime player for Android, with its Anime library, Home and manga reader">
</p>

<p align="center">
  <b>Manga and anime in one Android app.</b><br>
  One library for each, a Home page that knows where you stopped, and a calendar of what airs next.<br>
  Free and open source, with a clean Material look in black, white and red.
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-5B8DEF?style=flat-square&labelColor=1f1f1f">
  <img alt="Kotlin and Jetpack Compose" src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-FF5A4F?style=flat-square&labelColor=1f1f1f">
  <a href="../../releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/Abhi-DBZ/Animega?style=flat-square&labelColor=1f1f1f&color=00ABA9&label=version"></a>
  <a href="../../releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/Abhi-DBZ/Animega/total?style=flat-square&labelColor=1f1f1f&color=8A5BD6&label=downloads"></a>
</p>

<p align="center">
  <a href="../../releases/latest"><b>Download the latest APK</b></a>
</p>

---

## What it is

Animega reads manga and plays anime from the sources you add to it. Anime and Manga each have their own tab,
library and categories, and Home brings both together: carry on where you stopped, see what is new and what
airs this week.

The app comes without any content or extensions; you choose what to add.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screens/home.jpg" width="200" alt="Home with a large resume button, titles to keep going with and new episodes"><br><sub>Home: carry on where you stopped</sub></td>
    <td align="center"><img src="docs/screens/anime.jpg" width="200" alt="Anime library as a cover grid with category tabs and floating search and filter buttons"><br><sub>Anime library, with categories</sub></td>
    <td align="center"><img src="docs/screens/anime-page.jpg" width="200" alt="Anime page with score, resume button and numbered episodes"><br><sub>Anime page</sub></td>
    <td align="center"><img src="docs/screens/manga-page.jpg" width="200" alt="Manga page with score, resume button and numbered chapters"><br><sub>Manga page</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/screens/player.jpg" width="410" alt="Anime player with round buttons, a brightness bar and a skip opening button"><br><sub>Anime player</sub></td>
    <td align="center" colspan="2"><img src="docs/screens/filters.jpg" width="410" alt="Video filters in the player with sliders that fill from the middle"><br><sub>Video filters in the player</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/reader.jpg" width="200" alt="Manga reader with floating bars and a page slider"><br><sub>Manga reader</sub></td>
    <td align="center"><img src="docs/screens/browse.jpg" width="200" alt="Browse with pinned sources, all sources, and Extensions, Migrate and Downloads"><br><sub>Browse: sources and extensions</sub></td>
    <td align="center"><img src="docs/screens/downloads.jpg" width="200" alt="Downloads with the storage used, the running download and the downloaded titles as covers"><br><sub>Downloads, as covers or a list</sub></td>
    <td align="center"><img src="docs/screens/appearance.jpg" width="200" alt="Appearance settings with the Animega theme and the layouts of the pages"><br><sub>Themes and page layouts</sub></td>
  </tr>
</table>

<sub>Illustrations of the app's screens, with made-up titles and covers. Details can look slightly different on your phone.</sub>

## Features

| | |
|---|---|
| **Home** | Resume button, upcoming episodes for the next 7 days, new episodes and chapters, trending titles from AniList |
| **Anime player** | Built-in mpv player with gestures, subtitle and audio settings, video filters, intro skipping, sleep timer, picture-in-picture and Cast |
| **Manga reader** | Paged and long-strip (webtoon) reading in either direction |
| **Library** | Categories, filters, statistics, and separate tabs for anime and manga |
| **Offline** | Download episodes and chapters, or open files already on your device |
| **Tracking** | AniList and MyAnimeList |
| **Look** | Material design with the Animega theme in black, white and red, more themes to choose from, light and dark mode, colours taken from the cover, New or Classic page layout |
| **Private** | Incognito mode and app lock |
| **Backup** | Back up your whole library and restore it on another phone |

## Install

1. Open the [latest release](../../releases/latest) and download the APK for your phone. Most phones need **`arm64-v8a`**.
2. Open the file and allow the installation if Android asks.
3. In the app, add the extension repositories you want to use under **Settings > Browse**, then install
   extensions from the **Browse** tab. For anime, repositories of Cloudstream extensions work too.

| File | For |
|---|---|
| `arm64-v8a` | Almost every phone from recent years |
| `armeabi-v7a` | Older 32-bit phones |
| `x86`, `x86_64` | Emulators and a few tablets |
| `universal` | Works everywhere, but is much larger |

Newer versions install over the old one, and the app can check for updates under **More > About**.

**New phone?** Create a backup on the old one under **More > Data and storage**, then restore it on the new one.

## Common questions

<details>
<summary><b>I see no anime or manga after installing</b></summary><br>

That is expected: the app has no content of its own. Add an extension repository
under **Settings > Browse**, then install an extension from the **Browse** tab.
</details>

<details>
<summary><b>A source asks for a Cloudflare check</b></summary><br>

Some websites check visitors before they answer. Animega tries to pass the check by itself. If a source still shows an
error, open it once with the web button, wait for the page to load and go back. The list then loads by itself, through
the same web page if the website or your internet provider refuses the app.

If it says that your network can't open the website, your internet provider may be blocking it. No setting in the app can
pass a check on a page that doesn't load, so try another network.
</details>

<details>
<summary><b>How do I add my own files?</b></summary><br>

Put them into the storage folder you chose for Animega, one folder for each title:

- Manga: `local/Title/Chapter 1/`, with the pictures inside, or `local/Title/Chapter 1.cbz`
- Anime: `localanime/Title/Episode 1.mkv`

Then open the **Local source** in the **Browse** tab.
</details>

<details>
<summary><b>Why am I warned about large updates and downloads?</b></summary><br>

Many requests at once are a burden for the websites, and some then block you for a while. Update only what you still
watch or read, and download in smaller parts.
</details>

<details>
<summary><b>I liked the old anime and manga page more</b></summary><br>

Go to **Settings > Appearance > Entry Info Theme > Page layout** and choose **Classic**.
</details>

Something not working? [Open an issue](../../issues) here, with your app version and the name of the source.

<details>
<summary>For developers: release signing</summary><br>

Releases are made by GitHub Actions when `versionName` in `app/build.gradle.kts` is new. Their notes come from `app/src/main/res/raw/changelog.md`. These repository secrets are needed:

- `ANDROID_KEYSTORE_BASE64`: the PKCS12 keystore, base64 encoded
- `ANDROID_KEY_PROPERTIES`: lines with `storePassword=`, `keyAlias=` and `keyPassword=`

Without them the build is signed with a throwaway key and no release is made.
</details>

## Disclaimer

The developers of this app have no affiliation with the content providers. The app contains no content or extensions.

## Credits

Animega is based on [Aniyomi](https://github.com/aniyomiorg/aniyomi) and [Animetail](https://github.com/Animetailapp/Animetail).
Support for Cloudstream extensions uses the library of [Cloudstream](https://github.com/recloudstream/cloudstream).
Thanks to everyone who worked on them.

## License

Animega is free software under the [GNU General Public License 3.0](LICENSE).

The parts that come from the projects it is based on were published under the
[Apache License 2.0](licenses/Apache-2.0.txt), which still applies to them.
