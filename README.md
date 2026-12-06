# larpannihilator (QuizWeb)

A website that recommends games you would **not** usually play, based on your Steam library (or, later, a short quiz). It works out which kinds of games you like, then shows the games furthest from your taste first.

Built with Java, Javalin (web server), Thymeleaf (HTML pages), SQLite (database) and Maven (build tool). One offline step uses Python.

---

## How it fits together

Getting the site running takes three stages, **in this order**:

| Stage | What runs | What it does | How often |
|---|---|---|---|
| 1. Collect | `TagCollector` (Java) | Downloads game names and Steam community tags, saves the games into `data/la.db` | Once (hours the first time); again only to add games |
| 2. Cluster | `tools/cluster_tags.py` (Python) | Groups the tags into clusters and gives every game a cluster profile | After every collection run |
| 3. Run | `App` (Java) | Starts the website at http://localhost:7070 | Every time you work on the site |

The website only **reads** the database. If stage 1 or 2 hasn't been done, the site starts but can't give recommendations.

```
Steam store + SteamSpy ──► TagCollector ──► data/la.db (games, tags, game_tags)
                                                 │
                              cluster_tags.py ◄──┘
                                                 │
                                                 ▼
                         data/la.db (clusters, cluster_tags, game_clusters)
                                                 │
                                       App ◄─────┘  ──►  http://localhost:7070
```

---

## What you need

- **IntelliJ IDEA** (the free Community edition is enough)
- **A JDK, version 21 or newer** (IntelliJ can download one for you, see step 3)
- **Python 3.10 or newer** from https://www.python.org (only for stage 2)
- **Git**
- **A Steam Web API key** (free): https://steamcommunity.com/dev/apikey. Use `localhost` as the domain.
- Optional: **DB Browser for SQLite** (https://sqlitebrowser.org) to look inside the database.

You do **not** need to install Maven. The project includes the Maven wrapper (`mvnw`), which downloads the right version automatically.

---

## First-time setup (once per computer)

### 1. Clone the repo

```
git clone https://github.com/moletuli1-bit/LarpAnnnihilator1.0.git
```

### 2. Open it in IntelliJ

**File → Open**, choose the cloned folder, and click **Trust Project** if asked.

If a popup says **"Maven build scripts found"** or **"Load Maven Project"**, click it. If no popup appears, right-click `../../Downloads/pom.xml` in the Project panel and choose **Add as Maven Project**.

### 3. Choose a JDK

1. **File → Project Structure** (`Ctrl+Alt+Shift+S`, Mac: `⌘ ;`)
2. **Project → SDK**: pick a JDK that is version 21 or newer.
   - No JDK listed? Choose **Download JDK...**, then **Version 21** (or 25) and **Vendor: Eclipse Temurin**, and click **Download**.
3. Click **OK**.

Then make Maven use the same JDK:
**File → Settings** (Mac: **IntelliJ IDEA → Settings**) → **Build, Execution, Deployment → Build Tools → Maven → Runner** → set **JRE** to **Use Project JDK**.

### 4. Create your `.env` file

The `.env` file holds your own settings and your Steam key. It is **not** committed to git, so everyone makes their own. Both `TagCollector` and `App` read it, so create it before running either one.

1. Copy `.env.example` and name the copy `.env` (same folder, the project root, next to `../../Downloads/pom.xml`).
2. Open `.env` and paste your Steam key after `STEAM_API_KEY=`.
3. Leave `PORT=7070` and `DB_PATH=data/la.db` as they are unless you have a reason to change them.

**Never commit `.env` or share your key.** `.gitignore` already excludes it.

### 5. Load the Java libraries

Open the **Maven** panel (**View → Tool Windows → Maven**) and click **Reload** (the circular arrows). The first time, this downloads all the libraries, which can take a minute. It should finish without red errors.

### 6. Install the Python library

Stage 2 needs one library, `networkx`. Open a terminal **in the project root** (in IntelliJ: the **Terminal** tab at the bottom) and run:

Windows:
```
py -m pip install -r tools/requirements.txt
```

Mac / Linux:
```
python3 -m pip install -r tools/requirements.txt
```

**Windows note:** if you also have MSYS2 or another Python installed, `python` may point to the wrong one. `py` always uses the python.org install. Check with `py --version`.

---

## Stage 1: Collect the catalog (`TagCollector`)

`TagCollector` builds the game catalog from two free sources that need no key: the SteamSpy list of the most-owned games, and per-game details from the Steam store (name, type) and SteamSpy (community tags).

**Shortcut:** collecting takes hours. If a teammate already has a `data/raw/` folder, copy it into your own `data/` folder first. `TagCollector` skips every file that already exists, so it then only does the quick "save to database" part. (You can't copy over git: `data/` is ignored.)

### Run it

In IntelliJ: open `src/main/java/com/larpannihilator/TagCollector.java` and click the green **Run** arrow next to `main`.

Or from a terminal in the project root:

Windows:
```
.\mvnw.cmd compile exec:java -Dmain.class=com.larpannihilator.TagCollector
```

Mac / Linux:
```
./mvnw compile exec:java -Dmain.class=com.larpannihilator.TagCollector
```

### What happens

1. **Bulk pages:** downloads up to 10 SteamSpy list pages (1,000 games each) into `data/raw/bulk/`. It waits 60 seconds before each page, because SteamSpy only allows about one per minute. A page that comes back broken ("Too many connections") is **not** saved, so the next run tries it again.
2. **Per-game downloads:** for every game ID, it saves the Steam store reply and the SteamSpy reply into `data/raw/store/` and `data/raw/spy/`, about 1.5 seconds apart. Files that already exist are skipped, and a game that fails is retried on the next run.
3. **Save to database:** reads every saved file, keeps only real games (not software, DLC, demos or games without tags), and writes them into `games`, `tags` and `game_tags` in `data/la.db`.
4. At the end, it prints a summary: `saved ..., not a game ..., software ..., no tags ..., noData ..., missingFiles ...`.

### How long it takes

Roughly **30 games per minute** for the per-game downloads: about 2.5 hours per 5,000 games, plus 10 minutes for the bulk pages. **It is safe to stop and restart.** Every finished download stays on disk, so the next run picks up where it left off. Keep your PC from going to sleep during long runs.

### When to run it again

- Some bulk pages failed (check the `id amt:` lines and the files in `data/raw/bulk/`, which should be `page0.json` to `page9.json`). Just run it again.
- The filter rules changed (for example the software list). Delete `data/la.db` and run it again. Only the quick "save to database" part does real work, because the downloads are already on disk.

After **every** run of stage 1, do stage 2 again.

---

## Stage 2: Cluster the tags (`tools/cluster_tags.py`)

This script reads the catalog from stage 1, groups related tags into clusters (for example "Horror & Mystery" or "Cozy & Wholesome"), and works out how much of each cluster every game belongs to. It writes three tables into the same database: `clusters`, `cluster_tags` and `game_clusters`. The website's recommendations are built from `game_clusters`.

### Run it

From a terminal in the **project root** (IntelliJ's Run button on a `.py` file doesn't work without a Python plugin; use the Terminal tab):

Windows:
```
py tools/cluster_tags.py
```

Mac / Linux:
```
python3 tools/cluster_tags.py
```

To use a different database file, add its path at the end: `py tools/cluster_tags.py path/to/other.db`.

### What you should see

A line with the number of games, candidate tags and links, then one line per cluster with its size and its top three tags. It takes a few seconds. The script rebuilds its three tables every time, so running it again is always safe.

### Settings

The settings sit at the top of the script. The team's chosen value is **`RESOLUTION = 2.5`** (16 clusters on the current catalog). Higher numbers give more, smaller clusters; don't go above 2.5. `NOT_FOR_CLUSTERING` lists tags that are stored but don't shape the clusters (Singleplayer, Indie, quality and content tags, and so on).

**Don't run the script while `TagCollector` is saving, or while DB Browser has unsaved changes.** SQLite allows only one writer at a time, and you'd get `database is locked`.

---

## Stage 3: Run the website (`App`)

### In IntelliJ (normal way)

1. Open `src/main/java/com/larpannihilator/App.java`.
2. Click the green **Run** arrow next to the `main` method.
3. Open **http://localhost:7070** in your browser.

To stop the server, click the red **Stop** square in the Run panel. After the first run, you can start it with the **Run** button at the top of the window (or `Shift+F10`, Mac: `⌃R`).

### From a terminal (without IntelliJ)

Windows:
```
.\mvnw.cmd compile exec:java
```

Mac / Linux:
```
./mvnw compile exec:java
```

Then open **http://localhost:7070**. Press `Ctrl+C` in the terminal to stop.

### Try it

1. On the start page, choose **Log in with Steam**.
2. Enter a 17-digit **SteamID64** (it starts with `7656119`). You can find yours on your Steam profile page or at https://steamid.io.
3. In your Steam privacy settings, **Game details** must be set to **Public**, or Steam returns no games.
4. The results page lists the catalog's games you don't own, **least likely to match your taste first**.

---

## Running the tests

In IntelliJ, right-click the `src/test/java` folder and choose **Run 'All Tests'**. From a terminal, use `.\mvnw.cmd test` (Windows) or `./mvnw test` (Mac/Linux). The tests use small hand-made data, so they don't need the database.

---

## Troubleshooting

| Problem | Fix |
|---|---|
| Error about a missing `.env` or Steam key | Do step 4. `.env` must be in the project root, next to `../../Downloads/pom.xml`. Both `TagCollector` and `App` need it. |
| `no such table: game_clusters` (or `clusters`) | Stage 2 hasn't been run on this database. Run `tools/cluster_tags.py`. |
| Login says it can't load recommendations / take the quiz | None of your owned games are in the catalog, or the catalog is empty. Check stages 1 and 2 ran, and that `DB_PATH` points to the right file. |
| "No games found" at login | Your Steam **Game details** privacy setting isn't Public, or the account has no games. |
| The site acts as if the database is empty, and a new small `la.db` appeared somewhere | The program ran from the wrong folder, so it made a new empty database. **Run → Edit Configurations... → App** (and **TagCollector**): **Working directory** must be the project root folder. |
| `database is locked` | Another program is writing to `data/la.db`: `TagCollector`, the Python script, or DB Browser with unsaved changes (**Write Changes** or **Revert Changes** there, then try again). |
| `ModuleNotFoundError: No module named 'networkx'` | Do step 6, using the same Python you use to run the script (`py` on Windows). |
| `Connection failed: Too many connections` or `page N: saved with only ... entries` from `TagCollector` | SteamSpy is overloaded. Nothing broken was saved; run `TagCollector` again later. |
| Yellow `WARNING: A restricted method ... has been called` in the console | Harmless. It appears on JDK 24 or newer when the SQLite driver loads. To hide it: **Run → Edit Configurations... → App → Modify options → Add VM options**, then enter `--enable-native-access=ALL-UNNAMED`. |
| `release version 21 not supported` or similar | Your JDK is older than 21. Redo step 3. |
| Red imports like `io.javalin` cannot be found | The Maven project isn't loaded. Do step 5 (Reload), or right-click `../../Downloads/pom.xml` → **Add as Maven Project**. |
| Code looks right but the program runs old behaviour | **Build → Rebuild Project**, then run again. |
| `Address already in use` / port 7070 busy | The app is already running (check the Run panel and stop it), or change `PORT` in your `.env`. |
| `./mvnw: Permission denied` (Mac/Linux) | Run `chmod +x mvnw` once. |

---

## Project layout

```
pom.xml                  Maven project file (libraries and build settings)
mvnw, mvnw.cmd, .mvn/    Maven wrapper (no Maven install needed)
.env.example             Template for your local .env
data/                    Local files, not in git:
    la.db                    SQLite database (stages 1 and 2 write it, App reads it)
    raw/bulk, raw/store, raw/spy   Saved Steam/SteamSpy replies from TagCollector
tools/
    cluster_tags.py      Stage 2: tag clustering (Python)
    requirements.txt     Python library list (networkx)
src/main/java/com/larpannihilator/
    App.java             Stage 3: starts the website
    TagCollector.java    Stage 1: builds the catalog
    contracts/           Interfaces (IGameCatalog)
    server/              ServiceDispatcher, GenreAnalyzer, Recommender
    model/               Data classes (Game, GameProfile, GameScore)
    dataaccess/          Database, GameCatalogDAO, SteamHandler, SteamStoreClient, SteamSpyClient
src/main/resources/
    templates/           HTML pages (Thymeleaf)
    public/css/          Stylesheet
src/test/java/           Tests (JUnit)
```

**Don't commit:** `.env`, `.idea/`, `target/`, `data/` (database and raw files) or `__pycache__/`. `.gitignore` handles these.
