# Putting the site online (free)

The site runs on **Render** (the app) with **MongoDB Atlas** (the database). Both have free
plans and need no credit card. You make the two accounts; everything else is already set up
in this repo (`Dockerfile` and `render.yaml`).

Takes about 15 minutes.

---

## 1. The database: MongoDB Atlas

1. Go to <https://www.mongodb.com/cloud/atlas/register> and sign up.
2. Create a cluster and pick the **Free** (M0) option. Any region close to you is fine.
3. **Database user:** when it asks, make a username and password. Use letters and numbers
   only in the password (symbols need escaping in the link later). Write them down.
4. **Network access:** add the IP address `0.0.0.0/0` ("allow access from anywhere").
   Render's free plan doesn't have a fixed address, so this is needed. The username and
   password still protect the database.
5. Click **Connect**, then **Drivers**, and copy the connection string. It looks like:

   ```
   mongodb+srv://USERNAME:<db_password>@cluster0.abcde.mongodb.net/?retryWrites=true&w=majority
   ```

6. Put your password in place of `<db_password>`, and add **`cssim`** right after the `/`
   before the `?`, so it ends up like:

   ```
   mongodb+srv://USERNAME:PASSWORD@cluster0.abcde.mongodb.net/cssim?retryWrites=true&w=majority
   ```

   Keep this somewhere private. It is a password.

## 2. The app: Render

1. Go to <https://render.com> and sign up **with GitHub**.
2. Let Render see the `yayy93/cssim` repository when GitHub asks (you can allow only this one).
3. In Render, click **New**, then **Blueprint**, and pick the `cssim` repo. Render reads
   `render.yaml` and sets up one free web service called `cssim`.
4. It asks for two values:
   - **`MONGODB_URI`**: the connection string from step 1.6.
   - **`CSSIM_ADMIN_PASSWORD`**: a strong password for the `admin` account on the live site.
5. Click **Apply**. The first build takes a few minutes. When it says **Live**, the link is at
   the top, like `https://cssim.onrender.com`.

The first time it starts, the site creates the six labs and the `student` and `admin` accounts
in the new database.

## Good to know

- **It naps.** On the free plan the app sleeps after 15 minutes without visitors. The next
  visit wakes it up, which takes about a minute. After that it's quick.
- **Updates are automatic.** Every push to the branch Render watches (`main` by default)
  rebuilds and redeploys the site.
- **The demo student account is public.** `student` / `Student123!` is shown on the sign-in
  page on purpose. Anyone can use it, so treat its progress as shared. To change it, set
  `CSSIM_STUDENT_PASSWORD` in Render before the first start.
- **Secrets stay out of GitHub.** The database link and admin password live only in Render's
  settings, never in the code.
