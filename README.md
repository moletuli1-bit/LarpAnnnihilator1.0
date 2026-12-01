# QuizWeb

A website that recommends games you would not usually play, based on your Steam library or a short quiz.

Built with Java, Javalin (web server), Thymeleaf (HTML pages), SQLite (database) and Maven (build tool).

---

## What you need

- **IntelliJ IDEA** (the free Community edition is enough)
- **A JDK, version 21 or newer** (IntelliJ can download one for you, see step 3)
- **Git**
- **A Steam Web API key** (free): https://steamcommunity.com/dev/apikey

You do **not** need to install Maven. The project includes the Maven wrapper (`mvnw`), which downloads the right version automatically.

---

## First-time setup (once per computer)

### 1. Clone the repo

```
git clone <repo URL>
```

### 2. Open it in IntelliJ

**File → Open**, choose the cloned folder, and click **Trust Project** if asked.

If a popup says **"Maven build scripts found"** or **"Load Maven Project"**, click it. If no popup appears, right-click `pom.xml` in the Project panel and choose **Add as Maven Project**.

### 3. Choose a JDK

1. **File → Project Structure** (`Ctrl+Alt+Shift+S`, Mac: `⌘ ;`)
2. **Project → SDK**: pick a JDK that is version 21 or newer.
   - No JDK listed? Choose **Download JDK...**, then **Version 21** (or 25) and **Vendor: Eclipse Temurin**, and click **Download**.
3. Click **OK**.

Then make Maven use the same JDK:
**File → Settings** (Mac: **IntelliJ IDEA → Settings**) → **Build, Execution, Deployment → Build Tools → Maven → Runner** → set **JRE** to **Use Project JDK**.

### 4. Create your `.env` file

The `.env` file holds your own settings and your Steam key. It is **not** committed to git, so everyone makes their own.

1. Copy `.env.example` and name the copy `.env` (same folder, the project root).
2. Open `.env` and paste your Steam key after `STEAM_API_KEY=`.

**Never commit `.env` or share your key.** `.gitignore` already excludes it.

### 5. Load the libraries

Open the **Maven** panel (**View → Tool Windows → Maven**) and click **Reload** (the circular arrows). The first time, this downloads all the libraries, which can take a minute. It should finish without red errors.

---

## Running the app

### In IntelliJ (normal way)

1. Open `src/main/java/com/quizweb/App.java`.
2. Click the green **Run** arrow next to the `main` method.
3. Open **http://localhost:7070** in your browser.

To stop the server, click the red **Stop** square in the Run panel.

After the first run, you can start it with the **Run** button at the top of the window (or `Shift+F10`, Mac: `⌃R`).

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

### Running the tests

In IntelliJ, right-click the `src/test/java` folder and choose **Run 'All Tests'**. From a terminal, use `.\mvnw.cmd test` (Windows) or `./mvnw test` (Mac/Linux).

---

## Troubleshooting

| Problem | Fix |
|---|---|
| Yellow `WARNING: A restricted method ... has been called` in the console | Harmless. It appears on JDK 24 or newer when the SQLite driver loads. To hide it: **Run → Edit Configurations... → App → Modify options → Add VM options**, then enter `--enable-native-access=ALL-UNNAMED`. |
| `release version 21 not supported` or similar | Your JDK is older than 21. Redo step 3. |
| Red imports like `io.javalin` cannot be found | The Maven project isn't loaded. Do step 5 (Reload), or right-click `pom.xml` → **Add as Maven Project**. |
| Error about a missing `.env` or Steam key | Do step 4. `.env` must be in the project root, next to `pom.xml`. |
| `Address already in use` / port 7070 busy | The app is already running (check the Run panel and stop it), or change `PORT` in your `.env`. |
| `./mvnw: Permission denied` (Mac/Linux) | Run `chmod +x mvnw` once. |
| Files can't be found when running from IntelliJ | **Run → Edit Configurations... → App**: **Working directory** must be the project root folder. |

---

## Project layout

```
pom.xml                  Maven project file (libraries and build settings)
mvnw, mvnw.cmd, .mvn/    Maven wrapper (no Maven install needed)
.env.example             Template for your local .env
data/                    Local SQLite database (not in git)
src/main/java/com/quizweb/
    App.java             Starts the server
    client/              Page classes
    contracts/           Interfaces
    server/              ServiceDispatcher and the managers
    model/               Data classes (Game, Profile, ...)
    dataaccess/          DAOs and the Steam handler
src/main/resources/
    templates/           HTML pages (Thymeleaf)
    public/              CSS, JavaScript and images
src/test/java/           Tests
```

**Don't commit:** `.env`, `.idea/`, `target/` or database files. `.gitignore` handles these.
