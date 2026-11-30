# Exercises — account lockout (`learn-by-doing`)

Stack: Java 21+, Spring Boot 4.1.1, Spring Security, MongoDB.  
Artefacts: `UserService.java`, `AppUserPrincipal.java`, `User.java`.

Attempt these without peeking at the folded solutions first.

---

### E1 — Recall the threshold
How many failed login attempts trigger a lock, and how long does the lock last?

---

### E2 — Trace a failed login
In your own words: after a wrong password for username `student`, which method updates which fields on the `User` document?

---

### E3 — Predict Spring’s question
Spring Security asks `isAccountNonLocked()`. For a user with `lockedUntil` 10 minutes in the future, what does that method return, and why does that block login?

---

### E4 — Debug (bug hunt)
A teammate says: “While locked, every failed try should keep extending the lock by another 15 minutes.” Does the current code do that? What does it do instead?

---

### E5 — Transfer
Design: should a **successful** login while still inside a lock window be allowed? What does this codebase do on success, and would you change it for a production classroom?

---

<details>
<summary>Solutions (fold — check after you attempt)</summary>

**E1.** 5 failures; 15 minutes.  
Evidence: `UserService.recordFailedLogin` — `>= 5` then `Instant.now().plus(15, ChronoUnit.MINUTES)`.

**E2.** `recordFailedLogin` increments `failedLoginAttempts` (only if not currently locked / lock expired), and may set `lockedUntil`.  
Evidence: `UserService.java` around the `recordFailedLogin` method.

**E3.** Returns `false` while `now` is still before `lockedUntil`, so the account is treated as locked.  
Evidence: `AppUserPrincipal.isAccountNonLocked()`.

**E4.** No — while locked, failed attempts are **not** incremented further (`if (lockedUntil == null || now.isAfter(lockedUntil))`). The original lock duration stands.  
Evidence: same guard in `recordFailedLogin`.

**E5.** Success clears counter and `lockedUntil` via `recordSuccessfulLogin`. Whether success can occur while locked depends on Spring rejecting locked accounts before authentication completes; discuss `isAccountNonLocked` as the gate. For production, keep clear UX (“try again in N minutes”) via `ApiExceptionHandler`’s locked message.

</details>
