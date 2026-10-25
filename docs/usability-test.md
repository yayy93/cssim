# Usability test: finding your way around CSSIM

A script for running a short test with someone who has never seen the site. Takes about
15 minutes per person. You need five people at most — problems repeat quickly, and by the
fifth person you will mostly be watching the same things go wrong.

## Before they arrive

- A machine with the app running and the browser **already signed in** as a test account,
  sitting on the home screen. Do not make them register; that is a different test.
- Decide who is **facilitator** (talks to the participant) and who is **note-taker**. One
  person can do both, but it is harder.
- Have a second account ready with **no attempts at all**, so you can run at least one
  participant through a genuinely empty home screen.
- Open a copy of the recording sheet at the bottom of this page, one per participant.

## How to brief them

Read this out, more or less as written:

> This is a training tool for spotting online scams. I want to find out whether it is easy
> to use, so I am testing the website, not you. Nothing you do can be wrong, and if you get
> stuck that is useful information for me.
>
> Please think out loud as you go — say what you are looking at, what you expect to happen,
> and what you are trying to do. If you go quiet I will probably nudge you to keep talking.
>
> I am going to give you a few things to do. I cannot help you while you are doing them,
> even if you ask. If you get properly stuck, say so and we will move on.

## The rules that make this work

**Do not help.** The instinct to rescue someone is strong and it destroys the result. If
they ask "do I click here?", say "what do you think?" or "try it and see".

**Do not explain the design.** If they misread something, that is the finding. Write it
down; do not correct it.

**Ask, don't lead.** "What are you expecting?" is fine. "Did you see the Home button?" is
not — you have just told them the answer.

**Silence is data.** Count how long they hesitate before their first click on each task.

## The tasks

Give them one at a time. Do not read ahead.

### Task 1 — Start learning

> You want to start learning about spotting scam emails. Do that.

*Success:* they reach the Phishing Email Identification lab and answer the first question.

Watch for: do they use **Start a lab**, or go hunting in the top bar? Do they understand
that "lab" means a set of practice questions? That word is jargon — if two people hesitate
at it, it is the wrong word.

### Task 2 — Come back later

Have them answer two questions, then say:

> Imagine you have to stop here and come back tomorrow. Leave the page, then get back to
> where you were.

*Success:* they use **Continue** and land back in the same lab.

Watch for: do they notice Continue at all? Do they instead start the lab again from the
beginning? Starting over is a failure even though they end up in the right lab — it means
their progress looked lost to them.

### Task 3 — Find the game

> There is a 3D game in here somewhere. Find it and start it.

*Success:* they reach Firewall Escape.

Watch for: does **Practice maze** read as a game? "Maze" and "practice" may both undersell
it. If they say "where's the game?" while looking straight at that tile, the label is wrong.

### Task 4 — Find your weak spot

> Which security topic are you weakest at, according to this site?

*Success:* they open **Progress** and read the Strengths and weak spots table, naming a
topic from the top of the list.

Watch for: do they understand that the list is sorted weakest first? Do they confuse
"Not started" with "scored zero"? Those mean very different things and the table may not
make that clear enough.

### Task 5 — Open question

> If you came back to this site next week, what would you do first?

No success criterion. You are listening for whether the home screen gave them a sense of
what this tool is *for*.

## Recording sheet

One per participant. Fill it in as you go, not afterwards.

| | Task 1 | Task 2 | Task 3 | Task 4 |
|---|---|---|---|---|
| Finished without help? (Y/N) | | | | |
| Seconds before first click | | | | |
| Wrong turns taken | | | | |
| Exact words when confused | | | | |

Afterwards, write down:

- The single worst moment of the session.
- Anything they tried to click that was not clickable.
- Any word they read aloud with a question in their voice.

## What to do with the results

Count how many of the five people hit each problem. Fix anything that **three or more**
people hit — that is a real problem with the design. Something one person hit may just be
that person.

Resist fixing things by adding explanation. If people cannot find Continue, the answer is
rarely a tooltip saying where Continue is; it is usually to make Continue more obvious or
to put it where they already looked.

Raise each confirmed problem as a GitHub issue with the `enhancement` label, quoting the
participants' own words. "Three of five people called the labs 'quizzes'" is a far more
useful issue than "rename labs".
