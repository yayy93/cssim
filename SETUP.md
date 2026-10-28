# 🚀 How to Run This Project on Your Computer

Hi! This guide gets the **Cybersecurity Training Simulator** running on your own computer.

You do **not** need to know how to code. You just need to copy some commands, paste them,
and press Enter. If you can follow a recipe, you can do this.

⏱️ **Time needed:** about 20–30 minutes the first time.

---

## 🎯 What you are building

A website that teaches people how to spot hackers, scam emails, and fake links. It runs on
*your* computer, so only you can see it.

```mermaid
flowchart LR
    A["🧑 You<br/>(web browser)"] --> B["⚙️ The App<br/>(runs on Java)"]
    B --> C["🗄️ The Database<br/>(MongoDB)"]
    C --> B
    B --> A
```

Three pieces have to be working:

| Piece | What it does | Think of it like… |
| --- | --- | --- |
| **Java** | Runs the app's code | The **engine** in a car |
| **MongoDB** | Remembers users and scores | A **notebook** that saves everything |
| **Git** | Copies the code to your computer | A **delivery truck** |

If any one is missing, the app will not start. That's normal — just install the missing one.

---

## 🧰 Step 1 — Check what you already have

Open your terminal first:

- **Mac** → press `Cmd + Space`, type **Terminal**, press Enter
- **Windows** → press the Start button, type **PowerShell**, press Enter

Now copy and paste each line below, pressing Enter after each one.

```bash
java -version
git --version
```

**What you're looking for:**

| Command | Good answer ✅ | Needs installing ❌ |
| --- | --- | --- |
| `java -version` | `openjdk version "21"` or **higher** (22, 25, 26…) | `command not found`, or a number **below 21** |
| `git --version` | `git version 2.39` or anything similar | `command not found` |

> ⚠️ **The Java number matters.** It has to be **21 or higher**. If you see
> `openjdk version "17"` or lower, you need a newer one. Anything from 21 up is fine.

Write down which ones said "command not found". Those are the ones you'll install next.

---

## 📥 Step 2 — Install the missing pieces

Skip anything you already have from Step 1.

### ☕ Installing Java (if you need it)

1. Go to **[adoptium.net](https://adoptium.net)**
2. Download **Temurin 21** (or any higher number — 25 works too) for your computer
3. Open the file you downloaded and click **Next** until it finishes
4. **Close your terminal and open a new one** ← important, or it won't notice Java
5. Type `java -version` again to check it worked

### 🗄️ Installing MongoDB (the database)

<details>
<summary><b>🍎 On a Mac — click to open</b></summary>

First check if you have Homebrew (a tool that installs things):

```bash
brew --version
```

If that says "command not found", install Homebrew by pasting this one line:

```bash
/bin/bash -c "$(curl -fsSL https://raw.githubusercontent.com/Homebrew/install/HEAD/install.sh)"
```

It will ask for your computer password. Typing it shows nothing on screen — that's normal,
keep typing and press Enter.

Then install and start MongoDB:

```bash
brew tap mongodb/brew
brew install mongodb-community
brew services start mongodb-community
```

</details>

<details>
<summary><b>🪟 On Windows — click to open</b></summary>

1. Go to **[mongodb.com/try/download/community](https://www.mongodb.com/try/download/community)**
2. Download the **MSI** installer and open it
3. Click **Next** through the steps. When you see **"Install MongoDB as a Service"**,
   make sure that box is **checked** ✅ — this makes it start automatically
4. Click **Install** and wait for it to finish

</details>

### ✅ Check the database is actually running

Installing MongoDB is not the same as **starting** it. This trips up most people, so check
now rather than finding out later:

**On a Mac:**
```bash
brew services list
```
Look for `mongodb-community` with the word **`started`** next to it.

**On Windows:**
```powershell
Get-Service MongoDB
```
Look for **`Running`** in the Status column.

| What you see | What to do |
| --- | --- |
| `started` / `Running` | 🎉 Perfect, move on |
| `stopped` / `Stopped` | Start it: `brew services start mongodb-community` (Mac) or `net start MongoDB` in **Administrator** PowerShell (Windows) |
| `Cannot find any service` | It isn't installed yet — go back and install it above |

> 💡 If you skip this check, the app will freeze for 30 seconds and then fail. It isn't
> broken — it's waiting for a database that was never switched on.

### ☁️ Can't install MongoDB? Use a free cloud one instead

If you're on a school or work laptop that won't let you install programs, you can borrow a
database on the internet instead. It's free and takes about 5 minutes.

1. Sign up at **[mongodb.com/cloud/atlas](https://www.mongodb.com/cloud/atlas)**
2. Create a **free M0 cluster** (the $0 one)
3. Make a database user — write down the username and password
4. Under **Network Access**, click **Allow access from anywhere**
5. Click **Connect → Drivers** and copy the connection link. It looks like this:
   `mongodb+srv://USERNAME:PASSWORD@cluster0.abcde.mongodb.net/`

Then start the app using that link instead of a local database:

**Windows:**
```powershell
$env:MONGODB_URI="mongodb+srv://USERNAME:PASSWORD@cluster0.abcde.mongodb.net/cssim"
.\mvnw.cmd spring-boot:run
```

**Mac:**
```bash
MONGODB_URI="mongodb+srv://USERNAME:PASSWORD@cluster0.abcde.mongodb.net/cssim" ./mvnw spring-boot:run
```

Replace `USERNAME` and `PASSWORD` with the ones you made in step 3, and keep `/cssim` on
the end — that's the name of the database.

> ⚠️ You have to set `MONGODB_URI` again every time you open a new terminal, or the app
> will look for a local database and fail.

### 🚚 Installing Git (if you need it)

Go to **[git-scm.com/downloads](https://git-scm.com/downloads)**, download it for your
computer, and click Next until it's done.

---

## 📂 Step 3 — Get the code

Copy and paste these two lines:

```bash
git clone https://github.com/yayy93/cssim.git
cd cssim
```

**What just happened?** The first line copied all the project files to your computer. The
second line moved you *inside* that new folder, the way you'd open a folder by clicking it.

> 🔒 This project is **private**. If you see "Repository not found", ask the owner to
> invite you on GitHub, then accept the invite from your email.

---

## ▶️ Step 4 — Start the app

First make sure you are **inside the project folder**. Your terminal should end with
`cssim` before the `>` or `$`, like `PS C:\Users\Keith\cssim>`.

If it doesn't, type this:

```bash
cd cssim
```

Now run:

**On Mac:**
```bash
./mvnw spring-boot:run
```

**On Windows:**
```powershell
.\mvnw.cmd spring-boot:run
```

> ☕ **The first time takes 3–5 minutes.** You'll see hundreds of lines about "Downloading".
> That's the app collecting the extra files it needs. It only happens once — after that it
> starts in about one second. Don't close the window!

### 👀 How to tell it worked

Keep watching until you see a line like this:

```
Tomcat started on port 8001 (http) with context path '/'
Started CssimApplication in 0.861 seconds
```

🎉 **That means it's running!**

⚠️ **Leave this window open.** The app runs *inside* it. If you close the window or press
`Ctrl + C`, the app stops.

---

## 🌐 Step 5 — Open it in your browser

Go to:

### 👉 **http://localhost:8001**

`localhost` just means "this computer". Nobody else on the internet can see it.

**Log in with one of these:**

| Who | Username | Password |
| --- | --- | --- |
| 🎓 Student | `student` | `Student123!` |
| 🛠️ Admin (can add and edit labs) | `admin` | see below |

**Admin password:** there isn't a built-in one anymore (so nobody can guess it if the site goes
online). The first time the app starts, it prints one in the terminal. Look for the line with
`one-time password` and copy the password after the colon. Want to pick your own? Set
`CSSIM_ADMIN_PASSWORD` before the first start. If your database already had an admin account
from before, its old password still works.

You can also click **Create account** and make your own account.

---

## ✅ Did it work?

Tick these off:

- [ ] The terminal says **"Started CssimApplication"**
- [ ] http://localhost:8001 shows a login page
- [ ] You can log in as `student`
- [ ] You see **6 training labs**
- [ ] Clicking **Start lab** shows a question

If all six are ticked — you're done! 🎉

---

## 🔧 If something goes wrong

Find your error message below. These are the common ones.

### ❌ A wall of red text saying `Connection refused` or `MongoSocketOpenException`

**What it means:** The database isn't running. The app can't start without it.

**Fix it:**

```bash
# Mac
brew services start mongodb-community

# Windows (PowerShell as Administrator)
net start MongoDB
```

Then try Step 4 again.

---

### ❌ `release version 21 not supported` or `invalid target release`

**What it means:** Your Java is too old. The number in the message is the version this
project needs, not the one you have.

**Fix it:**

1. Install **Temurin 21 or higher** from [adoptium.net](https://adoptium.net) (see Step 2)
2. **Close the terminal completely and open a new one** ← it will keep using the old Java
   otherwise, and you will see the same error again
3. Run `java -version` to confirm it now says 21 or higher
4. Try the start command again

---

### ❌ `Web server failed to start. Port 8001 was already in use`

**What it means:** Something else is already using that door number. Usually it's this same
app still running in another window.

**Fix it:** Either close the other window, or run it on a different door:

```bash
# Mac
PORT=8002 ./mvnw spring-boot:run

# Windows
$env:PORT=8002; .\mvnw.cmd spring-boot:run
```

Then use **http://localhost:8002** instead.

---

### ❌ `./mvnw: Permission denied` (Mac only)

**Fix it:**

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

---

### ❌ `.\mvnw.cmd is not recognized as the name of a cmdlet` (Windows)
### ❌ `command not found: ./mvnw` (Mac)

**What it means:** You're in the wrong folder. This is the most common mistake, and it is
an easy fix.

Look at what your terminal shows before the `>` or `$`:

| What you see | Meaning |
| --- | --- |
| `PS C:\Users\Keith>` | ❌ Your home folder — the project is not here |
| `PS C:\Users\Keith\cssim>` | ✅ Inside the project — commands will work |

**Fix it:**

```powershell
cd cssim
```

Then run the start command again.

Still stuck? Check you're in the right place by listing the files:

```powershell
dir      # Windows
ls       # Mac
```

You should see **`pom.xml`**, **`mvnw.cmd`**, and **`README.md`**. If you don't, you're in
the wrong folder. If `cd cssim` says the folder doesn't exist, you haven't downloaded the
project yet — go back to [Step 3](#-step-3--get-the-code).

---

### ❌ The page won't load at all

- Is the terminal window still open and showing "Started CssimApplication"?
- Did you type `http://localhost:8001` — **not** `https`?

---

## 🎮 Adding the 3D escape game

The website works on its own, but this project also has a **first-person maze game**. You
find a key, break through a firewall, and answer a security question at every barrier.

It is not included when you clone the project, because it is a 34 MB file that would make
every download slow. You get it separately — **you do not need Unity**.

### The easy way (browser)

1. Open **[the releases page](https://github.com/yayy93/cssim/releases/tag/v0.1.0)**
2. Download **`cssim-sim.zip`** (about 9 MB)
3. Unzip it into the `src/main/resources/static` folder inside your project
4. Check that this file now exists: `src/main/resources/static/sim/index.html`
5. Stop the app (`Ctrl + C`) and start it again

> 🔑 You must be signed in to GitHub, and be a member of this project, or the download
> link will not work.

### The one-command way

If you have the GitHub CLI installed (`gh --version` to check):

```bash
./get-sim.sh        # Mac
.\get-sim.ps1       # Windows
```

### 🕹️ How to play

Refresh the Labs page and a **Play the escape run** button appears at the top.

| Key | What it does |
| --- | --- |
| **Click the screen** | Take control |
| **W A S D** | Walk |
| **Mouse** | Look around |
| **Esc** | Free the mouse pointer again |

Walk into a glowing red barrier to get a question. Right answers give **+100 points** and
open the barrier. Wrong answers cost **20 HP** and give you a different question. You have
**3 lives** to cross three mazes and beat the boss.

```mermaid
flowchart LR
    A["🚪 Start"] --> B["🧱 Barrier<br/>answer a question"]
    B --> C["🔑 Find the key"]
    C --> D["🔥 Firewall<br/>next level"]
    D --> E["👾 Boss floor"]
```

> 💡 Only want to see the boss fight? Open
> `http://localhost:8001/sim/index.html?level=4`

## 🛑 How to stop everything

| To stop… | Do this |
| --- | --- |
| **The app** | Click the terminal window, press `Ctrl + C` |
| **The database** (Mac) | `brew services stop mongodb-community` |
| **The database** (Windows) | `net stop MongoDB` |

You can leave MongoDB running. It's small and uses almost nothing.

---

## 🔁 Coming back tomorrow

You only do the installing **once**. After that, starting up is two lines:

```bash
cd cssim
./mvnw spring-boot:run
```

Then open http://localhost:8001 again. That's it!

---

## 🆘 Still stuck?

Ask for help, and include these three things so people can actually help you:

1. **Which step** you were on
2. **The last 10 lines** the terminal printed
3. What `java -version` says

---

## 📚 Want more detail?

The [README](README.md) has the full technical picture — the API, the database design, how
scoring works, and how the Unity game is built.
