# Changelog

## 0.21.38.0

### New

- Choose the server and quality before an episode downloads. Turn on "Ask for quality before downloading" in Settings > Downloads, then tap download. Holding the button starts right away
- Use your choice for every episode of an anime: its next downloads start right away with the same server and quality, or the closest one. That goes for several episodes at once and automatic downloads too

### Better

- The list that opens when you hold download shows all servers and qualities at once. Copy link, other players and cast are in its menu

## 0.21.37.0

### Fixed

- Browse and Updates: the last cards no longer touch the line above the tabs. Settings, Statistics, Storage, Migrate, the download queue and the pages of extensions and their stores have the same space at the end

## 0.21.36.0

### New

- Extensions: show only the ones from the stores you pick

### Better

- Extensions: search and filter float at the bottom, like in the library. Stores and languages are in one sheet, and the stores have a button at the top
- The list of extensions says how many more there are in languages that are off, also while you search, and turns them on from there

## 0.21.35.0

### New

- Movies and series from Cloudstream extensions: add the link of a Cloudstream repository where you add the other anime extension repositories, then install what you want. Their sources are in Browse like any other. Languages other than yours have to be turned on in the filter of the extension list
- Before the first one, the app says what these extensions can do

### Good to know

- Not every Cloudstream extension works: protected (DRM) videos and a few that need more of the Cloudstream app don't
- Animega is now under the GNU General Public License 3.0

## 0.21.34.0

### Better

- Player look has a page of its own, with a picture of every look instead of a list with names

### Fixed

- Clear glass: the usual bar no longer has a thin line at the sides and at the bottom, only at the top

## 0.21.33.0

### Better

- Browse: Choose sources is a card under Manage, next to Extensions, Migrate and Downloads. The menu that repeated two of them is gone
- Pages of titles: one Filter button instead of two. It moves to the top bar when you scroll past the heading of the list
- Reader: the menu leaves out the web page and Share if they have a button at the bottom
- Download queue: Retry is only the button on the row, no longer in its menu too
- Downloads: the menu leaves out the queue while the running download is on the page
- Extensions with a single source no longer offer to enable or disable all
- Updates, the log viewer and sources without settings: a button instead of a menu with one option

## 0.21.32.0

### Better

- Selecting episodes or chapters: at most five buttons, each with a word. The rest is behind More
- The menu of a title is a sheet with groups instead of one long list
- Manga downloads say what is happening, show which pages failed and can be tried again one by one
- Search in all sources says why nothing is shown: no source picked, still to search, or really nothing found. A source behind a Cloudflare check can be opened from there
- The filter button of a source shows how many filters are on
- A list that is empty because of your filters says so, with a button to clear them: Library, Updates and the pages of titles
- No server works: the player says so and offers to load them again or to show the hidden ones
- Buttons that can't be used yet stay readable and say what is missing. Restoring a backup shows that the file is being checked
- Extension stores have one name everywhere, and the first setup has a row for anime and one for manga
- Player settings: subtitle and audio languages are picked from a list instead of typed as codes, and times are in seconds
- Actors on the page of a title look like the rest of the app
- Screenshots: a preview, clear names, and a question that fits what you picked
- Long episode names get a second line

### Fixed

- "Skip Opening" shows by itself for ten seconds, without a tap on the screen first
- Sync: choices that did nothing are gone, and what you pick is kept
- "0 MB" next to downloaded episodes
- Tapping a genre did nothing in some places
- Updates: a single update was taller than the screen in landscape

## 0.21.31.0

### Better

- Home: the calendar shows two episodes, with a button for the rest of the day
- Player settings: Servers and Casting have shorter texts and the smaller options on pages of their own
- The settings of Reader, Downloads, Library and Advanced are shorter. What is used most is on the first page, the rest is on small pages behind it. Nothing is removed, and the search in the settings finds everything
- Navigation style: Middle search is gone. If you used it, the usual bar is back
- Navigation style: the small pictures are plain drawings instead of tiny copies of your library

### Fixed

- Picking categories: screen readers said "Disabled" for every category, even for picked ones

## 0.21.30.0

### New

- Seven new looks for the bar with the main tabs: Folding, One panel, One row, Slim, Pill, Middle search and Side buttons. They are in Settings > Appearance > Navigation style, each with a small picture. The usual bar stays until you pick another one
- The tabs in the bar are switched on and off one by one. The others are on the More page, Home too
- The bar can be clear glass (Android 12 and newer) and can hide while you scroll
- Sleep timer: times to tap instead of typing, and "After this episode", which lets the episode play to its end and doesn't start the next one
- Search of titles: your last searches are there to tap. Remove one with the cross or clear them all
- Statistics: tap one of your most watched or read titles to open it

### Better

- Appearance is shorter: what belongs together is in one group, and the smaller options for title pages have a page of their own
- "Cancel all" in the download queue asks first and says how many would go
- Storage only lists titles that take space, and leaves out titles in secret categories. It says how much is in hidden ones, without names
- Holding a source opens a menu from the bottom, like in the other places. The menu in History shows the cover
- The calendar on Home has a Retry button when AniList can't be reached

### Fixed

- The bar disappeared when Manga or Browse was moved to More and then opened from a shortcut or another page, and the arrow of Manga did nothing there
- The app closed when a search or filter found nothing in a library that is grouped by source, status or tag
- The bell of a reminder stayed on although notifications were not allowed
- Storage missed titles that are in more than one category when you picked one of them
- Updating one group of a library grouped by source or tag checked no title
- The last day of the calendar stayed empty when the app was open past midnight
- Subtitle speeds above 1 did nothing
- Three texts of the player were always in English

## 0.21.29.0

### Better

- Episode downloads go on where they stopped instead of from the start, as long as the server and the quality stay the same
- All downloaded episodes of an anime are in one folder now, without a folder for each episode. The ones you already have are moved there
- Picking a storage location makes an Animega folder in it for everything the app saves
- Migrating a title no longer opens the keyboard over the results
- The local sources only show up in Browse once you put something in their folder, or if they are pinned. Their empty page says where that is

### Fixed

- Episode downloads that stood still for a minute after the connection was lost

## 0.21.28.0

### Better

- Episode downloads: every part gets a connection of its own, and one that slows down is replaced after 3 seconds instead of 10

## 0.21.27.0

### Better

- The search of Downloads, Extensions and History is at the top now and opens in place of the title. Going back closes it first
- The search of titles and of the settings has its text field at the top too
- Migrating a title searches all your sources from the start, not only the pinned ones

### Fixed

- Episode downloads that slowed to a crawl or got stuck: a connection that gets very slow is replaced by a new one, and a server that asks to wait is asked again a little later

## 0.21.26.0

### Better

- Player: the bar at the bottom only has the times and the progress now. Lock, rotate, speed and chapter are above it on the left, skip, picture in picture and screen fit on the right. It's the same in all four player looks

### Fixed

- A chapter without a name no longer shows a lone dot after its time

## 0.21.25.0

### Better

- Episode list in the player: it opens next to the video, marks what plays now and what you have seen, and shows how far you got. Hold an episode to mark it as filler
- Playback speed: plus and minus buttons and your speeds one tap away. "Use this speed for every episode" keeps it. Hold a speed to remove it
- Subtitle look: one panel with the tabs Style, Colors and Position, and four ready styles to pick from
- Reader settings: the tap zones are shown as pictures, and options are switches with simpler names
- Delete questions say what goes: how many downloads, how much space that frees, and what your settings keep. Every one of them has a clear Delete or Remove button

### Fixed

- The shadow of subtitles could not be seen, as it had no color

## 0.21.24.0

### New

- Bookmark a manga page: hold a page and tap "Bookmark page". The manga lists its bookmarked pages, a tap opens one, and backups keep them
- Next episode countdown: with autoplay on, a card at the end shows the next episode for five seconds, with Cancel and Play now
- Statistics: episodes and chapters of each day this week, and the titles you watched and read most

### Better

- The end of a chapter shows the next one with its cover and a button to read on
- Searching all sources shows cover outlines instead of a small circle, and a source that didn't answer can be tried again on its own
- Opening a source shows cover outlines while it loads
- The app language page shows your choice at the top and marks languages that are still partly English
- Removing a title from the library names it, and the button says Remove
- The first start, covers and player settings are now translated into every language of the app

### Fixed

- The second button of the anime database page said "Select all" instead of "Select inverse"
- Indonesian had no tick on the language page

## 0.21.23.0

### Better

- Previous, play and next are back in the middle of the video

## 0.21.22.0

### New

- One slim bar at the bottom of the player, so the middle of the video stays free. All four player looks have it
- More, Qualities, subtitles and audio open as a small menu next to the video in landscape

### Better

- Autoplay is a round button: red when it is on
- More is a short list that shows what is set, with the options one tap behind it
- Smaller rows for qualities and tracks, so more of them fit
- Manga reader: in landscape the pages and the buttons share one line
- Manga reader: reading mode and rotation are set with one tap
- Manga reader: the settings leave more of the page visible

### Fixed

- Videos start as soon as the subtitles you use are there, instead of waiting for all of them
- The loading circle could stay although the video was loaded, for example after a short look at another app

## 0.21.21.0

### New

- Sharper video with Anime4K: cleaner lines for anime in 480p and 720p. Choose Light or Strong in the player under More, or in the decoder settings. It is off at first, as it needs a strong phone and more battery
- Chapters button for the reader, which opens a list to jump to any chapter. Turn it on in the reader settings

### Better

- The buttons of the reader all fit, even with every one of them turned on
- Screen readers say the names of the smaller player buttons too
- The new texts of the last version are translated

### Fixed

- The Share button of the reader turned the screen instead of sharing

## 0.21.20.0

### New

- After an update a screen tells you that the app is getting ready, instead of seeming to hang

### Better

- Player sheets and panels match the rest of the app: neutral colours, round buttons and rows in cards
- New sliders for filters, subtitles and speed, without the line through them. Filters fill from the middle
- The bars of the reader float over the page, with a cleaner page slider
- The app opens faster when it starts on Home
- Smoother pages, as Android prepares the current ones ahead of time instead of old ones
- Statistics open faster with a large library
- Screen readers say the names of the player buttons

### Fixed

- The auto brightness button in the player was hidden behind other buttons
- Double episodes and chapters, like "Episode 1-2", showed only the second number
- A long press vibrated twice in Browse, Updates, the library and lists of episodes and chapters

## 0.21.19.0

### New

- Animega theme in the colours of the app icon: black, white and red, for dark and light mode. A fresh install starts with it

### Better

- The Auto button for the brightness in the player is a round icon

## 0.21.18.0

### New

- Auto button next to the brightness bar in the player, which gives the brightness back to the phone
- Covers page in the appearance settings: corners, items per row and text size in one place, with a preview
- New start pages for a fresh install
- More languages: Italian, Japanese, Korean, Russian, Chinese, Arabic, Turkish, Vietnamese and Portuguese

### Better

- Short player settings, with casting, servers and the rest on their own pages
- Anime, manga and Browse share the look of their covers
- The player follows the brightness of the phone until you swipe
- Removed what was hardly used: Feed, data saver, FlareSolverr, and all accounts except AniList and MyAnimeList

### Fixed

- The player remembers its volume when you turn that on
- The number of pages that load ahead in the reader can be set
- AniSkip works when a title is linked with more than one account

## 0.21.17.0

### New

- Display settings for sources in Browse: covers only, items per row, text size, and hiding titles of your library

### Better

- The search opens and closes faster and more smoothly, together with the keyboard
- The title of a page stays in place while searching
- Covers in grids have less round corners

## 0.21.16.0

### Better

- Update page with short notes, the size of the download and both buttons in one row
- The search of all sources is at the top of Browse again

### Fixed

- Going back once closes an empty search together with the keyboard

## 0.21.15.0

### New

- Title pages with a cover card or big artwork, and a Resume button with the time left
- Search that grows from a round button into a floating bar above the keyboard
- Profile page with your picture as background

### Better

- Numbers in front of episodes and chapters
- Score and next update next to the cover
- Only the accounts you use on the profile page
- Lower profile bar in More

## 0.21.14.0

- The player has four looks: floating bars, one panel, clean with a wave, and classic. You find them in the player settings
- Search all settings with the round button next to your profile in More
- "Library updates" shows new episodes and chapters, and "App update" checks for a new version
- The library has its search, menu and filter floating at the bottom, where your thumb reaches them
- New filter, sort, display and group page for the library, with a size for the text of titles
- New look for editing Home: drag its parts to change their order
- Library updates and History can be shown on Home. They are off until you turn them on
- New look for Network stream
- The buttons at the top of a title page stay readable on bright covers

## 0.21.13.0

- The covers of a source fill the whole page, with the name, Popular and Latest floating at the top
- Popular and Latest slide away while you scroll down and come back when you scroll up
- Search, layout, more and Filter float at the bottom, where your thumb reaches them
- New look for the filters, with a search in long lists like genres
- AnimePahe and other sources behind a check answer faster and stay ready for five minutes
- Lists and episodes no longer wait for covers on these sources
- A video server that is down is given up sooner
- A source goes back to the faster way by itself after a short network problem

## 0.21.12.0

- A source opens its full list right away, without the page with two rows before it
- Popular and Latest are tabs in anime and manga sources, and you can swipe between them
- The lists stay where you left them when you change between Popular and Latest
- Filter floats at the bottom of the list

## 0.21.11.0

- Spanish, Portuguese (Brazil), French, German, Indonesian and Hindi are complete
- Home opens on what you used last and can be edited: hide its parts or move them up and down
- Home has a calendar for the week and suggestions based on what you watched or read last
- On tablets Home has two columns
- A widget for your home screen to go on with the last episode or chapter, in two sizes
- Covers move into the page they open
- Tap a genre on a title page to see the most popular titles of it
- One Downloads entry in More, with what is left in the queue
- The same bold title on every page
- The message after an update is gone
- Bigger covers with rounder corners and names you can read in every theme
- New pages to edit a title and its tracking, with buttons to add one episode or chapter
- New statistics and storage pages
- Drag categories, feeds and extension stores into the order you like
- Search shows how many titles each source found
- Pick the sources for a migration and drag them into the order they are searched
- New look for the details of an extension, download issues, migration, filters and every list to pick from
- The updates widgets show their text again when they are empty or the app is locked

## 0.21.10.0

- Browse, Extensions, Migrate and Downloads have two cards to change between anime and manga
- Browse has a search icon at the top, and Extensions, Migrate and Downloads side by side below the sources
- Extensions and Migrate have a tidier list, with one button to install and one to sort
- Hold an extension that isn't installed to open its website
- Downloads shows covers or a list, what is downloading now and how full the phone is
- Airing this week and other AniList pages wait and try again when AniList is busy, instead of failing

## 0.21.9.0

- The top of Home has a page for anime and one for manga, swipe or tap the small icons to change
- Manga on Home shows the page you are on and how many there are
- A page for titles that are not in your library, with story, trailer, related titles and a reminder
- Airing this week: what comes out each day, with a bell to be reminded of an episode
- Browse has one search, an anime and manga switch and your pinned sources as cards
- Extensions and Migrate have their own pages, opened from the end of the Browse lists
- New empty pages that offer what to do next
- What's new shows the last four versions, and the update page also lists the ones you skipped

## 0.21.8.0

- Sites like AnimePahe load through their own web page when your network or Cloudflare refuses the app
- Cards stay visible in every theme with pure black dark mode
- Nine new themes: Graphite, Mocha, Ocean, Teal, Olive, Honey, Coral, Plum and Indigo
- The scroll bar on anime pages starts below the title bar and moves evenly
- Choose the square part of your profile picture
- Home shows where you left the episode, tap it to go on from there
- The changelog opens in the app, and the update page has a new look

## 0.21.7.0

- Search titles on AniList from Home and open them from your library or extensions
- Trending and coming soon titles open directly when an extension has them
- Calm themes, stronger colors in the bottom bar, sliding tabs and less blur on Home
- Your own profile picture and a tidier profile page
- A shorter list of open source licenses

## 0.21.6.0

- Profile page with AniList statistics, activity and lists
- Link the whole library with AniList at once
- Airing times without a login, guesses are marked as expected
- Upcoming episodes on Home, below the trending titles
- Compact settings for themes and the page layout
- A passed Cloudflare check is kept, and the app tells when the network blocks a site
- Centered app icon and a smaller app

## 0.21.5.0

- Home shows the episodes expected in the next seven days
- Sources load again reliably after a passed Cloudflare check
- Anime pages show the refresh indicator until loading is done
- The anime and manga pages and the top of Home take less room

## 0.21.4.0

- New layout for anime and manga pages; the classic one stays available in Settings, Appearance
- New app icon and splash screen
- Menus, messages and tabs share one look
- More and About are tidied up

## 0.21.3.0

- Home shows what you watched or read last with its artwork, and trending and upcoming titles from AniList
- Bottom bar with five tabs; Updates and History open from More
- A source that needs a Cloudflare check opens its web page by itself and loads again once it's passed
- New opening screen
