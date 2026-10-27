package com.cssim.config;

import java.util.List;

import com.cssim.model.AnswerOption;
import com.cssim.model.Difficulty;
import com.cssim.model.EvidenceItem;
import com.cssim.model.Lab;
import com.cssim.model.Scenario;
import com.cssim.model.ScenarioType;

/**
 * The starter lab catalogue (SRS section 4), written out as plain Java objects.
 *
 * <p>Everything here is simulated: fictional companies, fictional domains, and log lines
 * that were typed by hand. Nothing in this file touches a real system (NFR-7).
 */
final class LabContent {

    /** A lab together with the scenarios that belong to it. */
    record SeedLab(Lab lab, List<Scenario> scenarios) {
    }

    private LabContent() {
    }

    static List<SeedLab> all() {
        return List.of(
                phishingLab(),
                urlLab(),
                passwordLab(),
                mfaLab(),
                socialEngineeringLab(),
                logAnalysisLab());
    }

    // ------------------------------------------------------------------ lab 1

    private static SeedLab phishingLab() {
        Lab lab = new Lab(
                "Phishing Email Identification",
                "Inspect simulated emails and decide whether each one is a phishing attempt or genuine "
                        + "correspondence. Not every message is an attack, so read carefully.",
                Difficulty.BEGINNER, "Email Security", "Phishing", 1);

        return new SeedLab(lab, List.of(
                scenario(1, Difficulty.BEGINNER, ScenarioType.PHISHING_EMAIL,
                        "Account suspension warning",
                        "This message arrived in a staff inbox this morning. Decide whether it is phishing "
                                + "or legitimate.",
                        List.of(
                                ev("From", "PayPal Security <it-support@paypa1-secure.com>"),
                                ev("Subject", "URGENT: Your account will be suspended in 24 hours"),
                                ev("Body", "We detected unusual activity. You must confirm your identity "
                                        + "immediately or your account will be permanently closed."),
                                ev("Link target", "http://paypa1-secure.com/verify?id=8823")),
                        "Phishing. The sending domain is paypa1-secure.com, spelling PayPal with the digit 1 "
                                + "in place of the letter l. That single character makes it an entirely different "
                                + "domain that the attacker controls. It is reinforced by two more classic markers: "
                                + "a manufactured 24-hour deadline, and a plain HTTP link. Real providers ask you to "
                                + "sign in through the address you already know, not through a link in a warning email.",
                        right("phishing", "Phishing"),
                        wrong("legitimate", "Legitimate")),

                scenario(2, Difficulty.INTERMEDIATE, ScenarioType.PHISHING_EMAIL,
                        "Message from the help desk",
                        "A colleague forwards you this message and asks whether it is safe.",
                        List.of(
                                ev("From", "IT Help Desk <helpdesk@northvale.edu>"),
                                ev("Subject", "Scheduled maintenance: campus VPN, Saturday 06:00-08:00"),
                                ev("Body", "The VPN will be unavailable during this window. No action is needed. "
                                        + "If you have questions, call the help desk at the number on your staff card "
                                        + "or open a ticket from the IT page on the intranet."),
                                ev("Link target", "(no links in the message)")),
                        "Legitimate. It comes from the organisation's own domain, it asks for nothing, it contains "
                                + "no links or attachments, and it points you back to contact routes you already have "
                                + "rather than supplying new ones. Phishing needs you to act; this message exists only "
                                + "to inform. Treating every email as hostile is its own failure mode, because staff "
                                + "who cannot tell the difference stop reading security notices at all.",
                        wrong("phishing", "Phishing"),
                        right("legitimate", "Legitimate")),

                scenario(3, Difficulty.ADVANCED, ScenarioType.PHISHING_EMAIL,
                        "A quiet request from the CEO",
                        "You work in finance. This lands just before the end of the day.",
                        List.of(
                                ev("From", "Dana Whitfield <dana.whitfield.ceo@gmail.com>"),
                                ev("Reply-To", "dana.w.office@mailproxy.net"),
                                ev("Subject", "Quick favour - are you at your desk?"),
                                ev("Body", "I'm going into back-to-back meetings and can't take calls. I need "
                                        + "eight $500 gift cards for a client thank-you today. Buy them and send me "
                                        + "the codes - I'll approve the expense tonight. Keep this between us until "
                                        + "the announcement.")),
                        "Phishing, specifically business email compromise. The executive's name is real but the "
                                + "mailbox is a free consumer account, and the Reply-To points somewhere different "
                                + "again, so your answer never reaches the real person. The tell is the combination "
                                + "of authority, urgency, secrecy, and an irreversible payment method. Gift card codes "
                                + "cannot be recalled once sent. Verify through a channel you already trust, such as "
                                + "the number in the company directory, never a contact detail supplied by the message.",
                        right("phishing", "Phishing"),
                        wrong("legitimate", "Legitimate")),

                scenario(4, Difficulty.INTERMEDIATE, ScenarioType.PHISHING_EMAIL,
                        "Sign-in notification",
                        "You signed in to your account from a new laptop about a minute ago, then this arrived.",
                        List.of(
                                ev("From", "GitHub <noreply@github.com>"),
                                ev("Subject", "New sign-in to your account"),
                                ev("Body", "A sign-in was recorded from Chrome on macOS. If this was you, no action "
                                        + "is needed. If you do not recognise it, review your security settings from "
                                        + "your account page."),
                                ev("Link target", "https://github.com/settings/security")),
                        "Legitimate. The domain is exact, the link goes to the provider's own settings page on the "
                                + "same domain, and the message matches something you just did. Notifications like "
                                + "this are worth reading rather than deleting, because the valuable case is the one "
                                + "you did not cause. If a sign-in alert ever does surprise you, go to the site by "
                                + "typing the address yourself and change your password from there.",
                        wrong("phishing", "Phishing"),
                        right("legitimate", "Legitimate")),

                scenario(5, Difficulty.BEGINNER, ScenarioType.PHISHING_EMAIL,
                        "Undeliverable parcel",
                        "You are expecting a delivery this week. Decide how to treat this message.",
                        List.of(
                                ev("From", "DHL Express <no-reply@dhl-delivery-update.top>"),
                                ev("Subject", "Your parcel is on hold - unpaid customs fee of $2.99"),
                                ev("Body", "Pay the outstanding fee within 12 hours to release your parcel, "
                                        + "otherwise it will be returned to the sender."),
                                ev("Link target", "https://bit.ly/4hQ2xRa")),
                        "Phishing. Expecting a parcel makes this feel plausible, which is exactly the point: "
                                + "attackers send these constantly because some fraction of recipients genuinely are "
                                + "waiting on something. The markers are the unrelated domain, the shortened link that "
                                + "hides its destination, and the trivially small fee, which is chosen to feel not "
                                + "worth arguing over while the real goal is your card details. Track parcels from the "
                                + "carrier's own site using the reference from your order confirmation.",
                        right("phishing", "Phishing"),
                        wrong("legitimate", "Legitimate"))));
    }

    // ------------------------------------------------------------------ lab 2

    private static SeedLab urlLab() {
        Lab lab = new Lab(
                "Suspicious URL Identification",
                "Read a web address the way a browser does, and work out where a link would actually take you.",
                Difficulty.BEGINNER, "Web Security", "URLs", 2);

        return new SeedLab(lab, List.of(
                scenario(1, Difficulty.BEGINNER, ScenarioType.URL_INSPECTION,
                        "Which site does this address belong to?",
                        "A link in an email points to the address below. Which domain does the browser actually "
                                + "connect to?",
                        List.of(ev("URL", "https://secure-chase.com.verify-account.ru/login")),
                        "The real host is verify-account.ru. Browsers read a hostname right to left: the "
                                + "registered domain is the last two labels before the first single slash, and "
                                + "everything to the left of it is a subdomain the owner chose freely. The attacker "
                                + "registered verify-account.ru and then created a subdomain literally named "
                                + "secure-chase.com so the familiar text appears early, where people stop reading.",
                        wrong("chase", "secure-chase.com"),
                        right("ru", "verify-account.ru"),
                        wrong("login", "login"),
                        wrong("cannot", "There is no way to tell")),

                scenario(2, Difficulty.ADVANCED, ScenarioType.URL_INSPECTION,
                        "The @ sign in a URL",
                        "You hover a 'Sign in' button and the status bar shows this address. Where does it lead?",
                        List.of(ev("URL", "https://paypal.com@credential-drop.example/login")),
                        "It leads to credential-drop.example. Anything between the scheme and an @ sign is "
                                + "treated as user information, not as the destination, so the browser reads "
                                + "'paypal.com' as a username and connects to the host that follows the @. This is one "
                                + "of the oldest link-spoofing tricks and still works on anyone who reads only the "
                                + "first familiar word. Find the @, and read what comes after it.",
                        wrong("paypal", "paypal.com"),
                        right("drop", "credential-drop.example"),
                        wrong("both", "Both, it is a redirect"),
                        wrong("safe", "It is safe because it uses HTTPS")),

                scenario(3, Difficulty.INTERMEDIATE, ScenarioType.URL_INSPECTION,
                        "A padlock is not a promise",
                        "A site shows a valid HTTPS padlock in the address bar. What does that padlock guarantee?",
                        List.of(
                                ev("URL", "https://microsoft-account-verify.net/signin"),
                                ev("Certificate", "Valid, issued to microsoft-account-verify.net")),
                        "It guarantees only that traffic to that host is encrypted, and that the certificate "
                                + "matches the domain shown. It says nothing about who owns the domain or whether they "
                                + "are honest. Certificates are free and issued automatically, so the majority of "
                                + "phishing sites now serve HTTPS. Here the certificate is perfectly valid and the "
                                + "domain still is not Microsoft's. The padlock protects the connection, not you.",
                        wrong("identity", "That the site is operated by the company it names"),
                        right("encryption", "That the connection to that host is encrypted"),
                        wrong("scan", "That the site has been checked for malware"),
                        wrong("all", "All of the above")),

                scenario(4, Difficulty.INTERMEDIATE, ScenarioType.URL_INSPECTION,
                        "A shortened link",
                        "An email that appears to come from HR asks you to review the new leave policy at this link.",
                        List.of(
                                ev("From", "HR Team <hr-notices@northvale-hr.co>"),
                                ev("URL", "https://tinyurl.com/2p8vhx3k")),
                        "The problem is that the destination is hidden. A shortener is not malicious in itself, "
                                + "but it removes the one thing you use to judge a link before clicking, and the "
                                + "sender's domain is already a lookalike of your organisation's. An internal policy "
                                + "document does not need a public shortener. Reach the intranet the way you normally "
                                + "do, or ask HR through a known channel.",
                        wrong("safe", "It is safe, tinyurl.com is a well known service"),
                        right("hidden", "The real destination cannot be seen before clicking"),
                        wrong("https", "It is unsafe only because it lacks HTTPS"),
                        wrong("nothing", "Nothing, shortened links are always fine")),

                scenario(5, Difficulty.BEGINNER, ScenarioType.URL_INSPECTION,
                        "Reading a legitimate address",
                        "Which of these addresses genuinely belongs to Google?",
                        List.of(
                                ev("Option A", "https://accounts.google.com.security-check.info/signin"),
                                ev("Option B", "https://accounts.google.com/signin"),
                                ev("Option C", "https://google-accounts.com/signin"),
                                ev("Option D", "https://accounts.g00gle.com/signin")),
                        "Option B. Its registered domain is google.com and accounts is a subdomain of it. "
                                + "A appends google.com as a subdomain of security-check.info, C is a separate domain "
                                + "that merely contains the word google, and D substitutes zeros for the letter o. "
                                + "The same reading rule settles all four: find the last two labels before the first "
                                + "slash, and ignore everything to their left.",
                        wrong("a", "https://accounts.google.com.security-check.info/signin"),
                        right("b", "https://accounts.google.com/signin"),
                        wrong("c", "https://google-accounts.com/signin"),
                        wrong("d", "https://accounts.g00gle.com/signin"))));
    }

    // ------------------------------------------------------------------ lab 3

    private static SeedLab passwordLab() {
        Lab lab = new Lab(
                "Password Security",
                "Choose, store, and protect credentials, and understand how systems should hold them.",
                Difficulty.BEGINNER, "Identity and Access", "Passwords", 3);

        return new SeedLab(lab, List.of(
                scenario(1, Difficulty.BEGINNER, ScenarioType.POLICY_DECISION,
                        "Which password is strongest?",
                        "All four satisfy a policy requiring at least twelve characters. Which resists guessing best?",
                        List.of(
                                ev("A", "P@ssw0rd2024!"),
                                ev("B", "correct-horse-battery-staple-77"),
                                ev("C", "Tr0ub4dor&3"),
                                ev("D", "NorthvaleUniv2024")),
                        "B. Length is what makes guessing expensive, and a long passphrase of unrelated words "
                                + "gives you length you can actually remember. A, C and D are all short strings built "
                                + "from a predictable base plus the substitutions cracking tools try first: a for @, "
                                + "o for 0, a year on the end. D adds the extra flaw of naming the organisation it "
                                + "protects, which is the first thing an attacker targeting that organisation tries.",
                        wrong("a", "P@ssw0rd2024!"),
                        right("b", "correct-horse-battery-staple-77"),
                        wrong("c", "Tr0ub4dor&3"),
                        wrong("d", "NorthvaleUniv2024")),

                scenario(2, Difficulty.BEGINNER, ScenarioType.POLICY_DECISION,
                        "One password, many sites",
                        "A user has one strong password and uses it everywhere. A small hobby forum they joined "
                                + "years ago is breached. What is the danger?",
                        List.of(
                                ev("Breached site", "retro-cycling-forum.example"),
                                ev("Exposed", "Email addresses and password hashes"),
                                ev("Reused on", "Work email, bank, cloud storage")),
                        "Credential stuffing. Attackers take the email and password pairs recovered from one "
                                + "breach and replay them automatically against hundreds of other services, because "
                                + "reuse is common enough to make it profitable. The strength of the password stops "
                                + "mattering the moment it is known: the forum's security became the bank's security. "
                                + "This is why uniqueness matters more than complexity, and why a password manager is "
                                + "the practical answer.",
                        wrong("crack", "Nothing, the password is too strong to crack"),
                        right("stuffing", "The stolen pair will be replayed against their other accounts"),
                        wrong("forum", "Only the forum account is at risk"),
                        wrong("email", "Only their email address is exposed")),

                scenario(3, Difficulty.INTERMEDIATE, ScenarioType.POLICY_DECISION,
                        "Where should passwords live?",
                        "A team needs unique passwords for around sixty services. What should they use?",
                        List.of(
                                ev("Constraint", "Unique password per service, none reused"),
                                ev("Constraint", "Several passwords are shared by two or three teammates")),
                        "A password manager. Once every account needs a distinct high-entropy secret, memory "
                                + "stops being an option, and the alternatives people fall back on are worse: a "
                                + "spreadsheet, a note on the monitor, or quiet reuse. A manager stores an encrypted "
                                + "vault behind one strong passphrase, fills credentials only on the matching domain "
                                + "(which blocks many phishing sites outright), and supports shared vaults so "
                                + "teammates stop sending secrets over chat.",
                        wrong("memory", "Memorise them all"),
                        right("manager", "A password manager with a strong master passphrase and MFA"),
                        wrong("spreadsheet", "A shared spreadsheet on the team drive"),
                        wrong("browser", "Plain text notes synced between phones")),

                scenario(4, Difficulty.ADVANCED, ScenarioType.POLICY_DECISION,
                        "Forced password expiry",
                        "A policy forces every user to change their password every 30 days. Users are complaining. "
                                + "What does current guidance say?",
                        List.of(
                                ev("Current policy", "Mandatory change every 30 days"),
                                ev("Observed", "Passwords now follow the pattern Spring2024!, Summer2024!, ..."),
                                ev("Reference", "NIST SP 800-63B")),
                        "Drop the routine expiry and require a change only on evidence of compromise. Frequent "
                                + "forced rotation drives users toward a predictable stem plus a counter, which is "
                                + "easier to guess than what they had before, and it trains people to treat password "
                                + "changes as a chore rather than a response to a problem. Modern guidance favours "
                                + "long unique passwords, screening against known-breached lists, and multi-factor "
                                + "authentication, with forced changes reserved for suspected exposure.",
                        wrong("shorter", "Shorten the cycle to 14 days"),
                        right("evidence", "Stop routine expiry; force a change when compromise is suspected"),
                        wrong("complexity", "Keep the cycle but add more complexity rules"),
                        wrong("history", "Keep the cycle and forbid reusing the last three passwords")),

                scenario(5, Difficulty.ADVANCED, ScenarioType.POLICY_DECISION,
                        "How should a system store passwords?",
                        "You are reviewing a web application before launch. How should it keep user passwords?",
                        List.of(
                                ev("Requirement", "Users authenticate with a username and password"),
                                ev("Question", "What is written to the database?")),
                        "A salted hash from a slow, purpose-built algorithm such as bcrypt, scrypt or Argon2. "
                                + "Hashing is one-way, so a stolen database yields no usable passwords; the salt makes "
                                + "each hash unique so one cracking run cannot cover many users at once; and the "
                                + "deliberate slowness caps how many guesses an attacker can test per second. "
                                + "Encryption is the wrong tool because it is reversible and the key sits nearby, and "
                                + "fast hashes like MD5 or SHA-1 fall to commodity hardware. This application stores "
                                + "BCrypt hashes for exactly this reason.",
                        wrong("plain", "In plain text, so support staff can help users who forget"),
                        wrong("encrypted", "Encrypted with a key stored in the application config"),
                        right("bcrypt", "As a salted hash using bcrypt, scrypt or Argon2"),
                        wrong("md5", "Hashed with MD5 for speed"))));
    }

    // ------------------------------------------------------------------ lab 4

    private static SeedLab mfaLab() {
        Lab lab = new Lab(
                "Multi-Factor Authentication Decisions",
                "Compare authentication factors and respond correctly when a second factor is used against you.",
                Difficulty.INTERMEDIATE, "Identity and Access", "MFA", 4);

        return new SeedLab(lab, List.of(
                scenario(1, Difficulty.BEGINNER, ScenarioType.POLICY_DECISION,
                        "A push at 3am",
                        "Your phone wakes you with an approval prompt. You are not signing in to anything.",
                        List.of(
                                ev("Prompt", "Approve sign-in to Corporate VPN?"),
                                ev("Location", "Lagos, Nigeria"),
                                ev("Time", "03:14 local"),
                                ev("Note", "This is the fourth prompt in ten minutes")),
                        "Deny it, then report it and change the password. Repeated prompts mean someone already "
                                + "has your password and is now hammering the second factor hoping you approve one "
                                + "just to stop the noise. That technique is called MFA fatigue, and it works often "
                                + "enough to have caused major breaches. Denying alone is not enough: the password is "
                                + "already compromised and will be used again, so it has to be changed and the "
                                + "security team told tonight, not in the morning.",
                        wrong("approve", "Approve it so the notifications stop"),
                        wrong("ignore", "Ignore it and go back to sleep"),
                        right("deny", "Deny it, change your password, and report it now"),
                        wrong("airplane", "Put the phone in airplane mode until morning")),

                scenario(2, Difficulty.INTERMEDIATE, ScenarioType.POLICY_DECISION,
                        "Which second factor is strongest?",
                        "You are choosing a second factor for staff who are frequently targeted by phishing.",
                        List.of(
                                ev("A", "Six-digit code by SMS"),
                                ev("B", "Six-digit code from an authenticator app"),
                                ev("C", "Hardware security key (FIDO2/WebAuthn)"),
                                ev("D", "Answers to security questions")),
                        "C, a hardware security key. It is the only option here that resists phishing by design: "
                                + "the key checks the site's actual domain before it responds, so a lookalike site "
                                + "gets nothing even if the user is fully fooled. Codes from an app are far better "
                                + "than SMS but a convincing proxy site can still relay one in real time. SMS is "
                                + "additionally exposed to SIM swapping. Security questions are not a second factor "
                                + "at all, since the answers are often public.",
                        wrong("a", "SMS code"),
                        wrong("b", "Authenticator app code"),
                        right("c", "Hardware security key (FIDO2/WebAuthn)"),
                        wrong("d", "Security questions")),

                scenario(3, Difficulty.BEGINNER, ScenarioType.POLICY_DECISION,
                        "The caller wants your code",
                        "Your phone rings while you are at your desk.",
                        List.of(
                                ev("Caller", "Claims to be from your bank's fraud team"),
                                ev("Says", "We have blocked a fraudulent charge. To confirm your identity, read me "
                                        + "the six-digit code we just texted you."),
                                ev("Observed", "A code did arrive, seconds before the call")),
                        "Hang up and call the bank on the number printed on your card. The code arrived because "
                                + "the caller is entering your password into the real bank site right now; the code is "
                                + "the only thing standing between them and your account, and they need you to hand it "
                                + "over. No legitimate institution ever asks for a one-time code, and the fact that a "
                                + "genuine code arrived proves an attack is in progress rather than proving the caller "
                                + "is real. Caller ID can be spoofed, so verification has to run in the direction you "
                                + "control.",
                        wrong("read", "Read the code, since it came from the bank's real number"),
                        right("hangup", "Hang up and call back on the number on your card"),
                        wrong("partial", "Give only the first three digits as a compromise"),
                        wrong("callerid", "Check the caller ID matches, then share it")),

                scenario(4, Difficulty.ADVANCED, ScenarioType.POLICY_DECISION,
                        "SIM swapping",
                        "An executive uses SMS codes as their second factor. Why is the security team worried?",
                        List.of(
                                ev("Factor in use", "One-time codes by SMS"),
                                ev("Role", "Chief Financial Officer"),
                                ev("Public exposure", "Phone number listed in a conference programme")),
                        "An attacker can persuade or bribe the mobile carrier to move the number to a SIM they "
                                + "control, after which every code goes to them. The victim's phone simply loses "
                                + "service, which is easy to mistake for an outage. Nothing about the phone needs to "
                                + "be hacked, because the weak point is the carrier's account-recovery process, which "
                                + "is outside the company's control. High-value targets should move to an "
                                + "authenticator app or, better, a security key.",
                        wrong("battery", "The phone could run out of battery"),
                        right("simswap", "The number can be transferred to an attacker's SIM by the carrier"),
                        wrong("slow", "SMS messages sometimes arrive late"),
                        wrong("cost", "International SMS charges add up")),

                scenario(5, Difficulty.INTERMEDIATE, ScenarioType.POLICY_DECISION,
                        "Backup codes",
                        "Enabling MFA gives you ten single-use recovery codes. What should you do with them?",
                        List.of(
                                ev("Given", "10 single-use recovery codes"),
                                ev("Purpose", "Sign in if the authenticator device is lost")),
                        "Store them somewhere secure and offline, such as a password manager vault or a locked "
                                + "drawer, and never beside the password itself. Each code bypasses the second factor "
                                + "entirely, so together they are as powerful as the authenticator they replace. "
                                + "Emailing them to yourself puts them in the same mailbox an attacker is trying to "
                                + "reach, and a screenshot in your phone's camera roll usually ends up synced to cloud "
                                + "storage. Discarding them is also a real risk: people who lose their phone with no "
                                + "recovery path often end up locked out for good.",
                        wrong("email", "Email them to yourself so they are always available"),
                        wrong("photo", "Photograph them and keep the picture on your phone"),
                        right("offline", "Keep them in a password manager or a locked physical place"),
                        wrong("discard", "Delete them; you will not lose your phone"))));
    }

    // ------------------------------------------------------------------ lab 5

    private static SeedLab socialEngineeringLab() {
        Lab lab = new Lab(
                "Social Engineering Awareness",
                "Recognise pressure, pretexting, and physical access tricks, and practise verifying before acting.",
                Difficulty.INTERMEDIATE, "Human Factors", "Social engineering", 5);

        return new SeedLab(lab, List.of(
                scenario(1, Difficulty.BEGINNER, ScenarioType.POLICY_DECISION,
                        "At the badge door",
                        "You badge into a secure floor. Someone follows close behind, carrying two coffees and a "
                                + "laptop bag, and says 'thanks, my badge is in my bag'.",
                        List.of(
                                ev("Location", "Badge-controlled entrance, secure floor"),
                                ev("Person", "Unfamiliar, no visible badge"),
                                ev("Policy", "Every person badges in individually")),
                        "Hold the door, and point them to reception to be signed in. This is tailgating, and it "
                                + "works because refusing feels rude, which is precisely the instinct being exploited. "
                                + "The full hands and the friendly line are props. Following the policy is not an "
                                + "accusation, and a genuine employee will not mind; the person who does mind is the "
                                + "one you needed to stop. If confronting them feels unsafe, let them through and "
                                + "call security immediately rather than arguing.",
                        wrong("hold", "Hold the door open, they clearly work here"),
                        right("reception", "Politely direct them to reception to sign in"),
                        wrong("ask", "Ask to see the badge and let them in if they describe it"),
                        wrong("ignore", "Say nothing and walk on")),

                scenario(2, Difficulty.BEGINNER, ScenarioType.POLICY_DECISION,
                        "IT support calls you",
                        "A caller says they are from IT and need to fix an urgent problem on your machine.",
                        List.of(
                                ev("Caller", "Says they are from internal IT"),
                                ev("Request", "Install a remote support tool from a link they will send"),
                                ev("Pressure", "Your machine is infected and spreading. I need access now."),
                                ev("Note", "You did not raise a ticket")),
                        "Hang up and call IT on the number you already have. An unsolicited call demanding "
                                + "immediate remote access is the classic vishing pretext: authority, urgency, and a "
                                + "tool that hands over the machine. Remote access software installed at an attacker's "
                                + "direction gives them everything you can reach. Real support staff work from tickets "
                                + "you raised and will have no objection to you calling back through the help desk "
                                + "number on the intranet.",
                        wrong("install", "Install the tool; the problem sounds serious"),
                        right("callback", "Hang up and call the help desk on the number you already have"),
                        wrong("verify", "Ask for their employee number and proceed if they give one"),
                        wrong("email", "Ask them to email the link from a company address first")),

                scenario(3, Difficulty.INTERMEDIATE, ScenarioType.POLICY_DECISION,
                        "A USB drive in the car park",
                        "You find a USB drive in the staff car park labelled 'Redundancies Q3 - CONFIDENTIAL'.",
                        List.of(
                                ev("Found", "Staff car park, near the entrance"),
                                ev("Label", "Redundancies Q3 - CONFIDENTIAL"),
                                ev("Condition", "New, no owner details")),
                        "Hand it to IT or security without plugging it in anywhere. Dropped drives are a "
                                + "deliberate technique, and the label is bait chosen to make curiosity beat caution. "
                                + "A malicious drive can auto-run payloads, or present itself as a keyboard and type "
                                + "commands the moment it is connected, so 'just looking' on your own machine is the "
                                + "compromise. Using a personal laptop instead only moves the damage; it does not "
                                + "avoid it.",
                        wrong("plug", "Plug it in to find the owner"),
                        wrong("home", "Check it on your personal laptop instead"),
                        right("handover", "Hand it to IT or security without connecting it"),
                        wrong("bin", "Throw it in the nearest bin")),

                scenario(4, Difficulty.ADVANCED, ScenarioType.POLICY_DECISION,
                        "The auditor on the phone",
                        "A confident caller asks for a list of staff names, titles, and direct email addresses.",
                        List.of(
                                ev("Claim", "External auditor engaged by your finance director"),
                                ev("Request", "Full staff list with titles and email addresses, by end of day"),
                                ev("Detail", "Names the finance director correctly and mentions a real project"),
                                ev("Route", "Called your desk directly; no prior email or introduction")),
                        "Verify with the finance director through a known internal contact before sending "
                                + "anything. The accurate names and project details are pretexting, not proof: that "
                                + "material is usually gathered from the company website and staff social media in an "
                                + "afternoon. A staff directory is exactly what an attacker needs to build convincing "
                                + "phishing for everyone in it, so it is a genuine target rather than a harmless list. "
                                + "Real auditors expect verification and are introduced through a manager first.",
                        wrong("send", "Send it; they clearly know the organisation"),
                        right("verify", "Verify with the finance director through a known internal contact"),
                        wrong("partial", "Send names and titles but withhold email addresses"),
                        wrong("public", "Send it because staff names are public anyway")),

                scenario(5, Difficulty.ADVANCED, ScenarioType.POLICY_DECISION,
                        "Reading the pressure",
                        "Looking back at these scenarios, what do the successful approaches have in common?",
                        List.of(
                                ev("Observed", "Urgency: act now or something bad happens"),
                                ev("Observed", "Authority: the request comes from someone senior or official"),
                                ev("Observed", "A supplied contact route: call this number, use this link")),
                        "They all work by rushing you past verification, and they all supply the channel you are "
                                + "meant to verify through. That is the single reliable defence: check through a route "
                                + "you already trust, one you looked up yourself, not one the message handed you. "
                                + "Urgency is the tell, because a manufactured deadline exists to stop you making that "
                                + "call. Slowing down costs a genuine request a few minutes and costs an attack "
                                + "everything.",
                        wrong("spelling", "They all contain spelling mistakes"),
                        wrong("foreign", "They all come from outside the country"),
                        right("verify", "They create urgency and supply the channel you would verify through"),
                        wrong("attachments", "They all carry attachments"))));
    }

    // ------------------------------------------------------------------ lab 6

    private static SeedLab logAnalysisLab() {
        Lab lab = new Lab(
                "Security Log Analysis",
                "Read simulated log extracts and identify what the activity indicates before deciding how to respond.",
                Difficulty.ADVANCED, "Detection and Response", "Log analysis", 6);

        return new SeedLab(lab, List.of(
                scenario(1, Difficulty.INTERMEDIATE, ScenarioType.LOG_ANALYSIS,
                        "Authentication log",
                        "Review this extract from a server's authentication log. What happened?",
                        List.of(
                                ev("22:14:02", "Failed password for admin from 203.0.113.45 port 51422"),
                                ev("22:14:03", "Failed password for admin from 203.0.113.45 port 51424"),
                                ev("22:14:04", "Failed password for admin from 203.0.113.45 port 51426"),
                                ev("...", "1,847 further failures from the same address"),
                                ev("22:41:57", "Accepted password for admin from 203.0.113.45 port 58890"),
                                ev("22:42:03", "New session opened for user admin")),
                        "A brute-force attack that succeeded. Roughly 1,850 failures from one address followed by "
                                + "an acceptance is a guessed password, not a user who finally remembered theirs, and "
                                + "the session that opens six seconds later means the attacker is already inside. This "
                                + "is now an incident rather than a blocked attempt: disable the account, terminate "
                                + "the session, and investigate what was done after 22:42. Blocking the address alone "
                                + "leaves the intruder logged in.",
                        wrong("forgot", "A user who forgot their password and eventually remembered it"),
                        wrong("blocked", "A brute-force attempt that was successfully blocked"),
                        right("compromise", "A successful brute-force attack; the account is compromised"),
                        wrong("misconfig", "A misconfigured backup script retrying its credentials")),

                scenario(2, Difficulty.INTERMEDIATE, ScenarioType.LOG_ANALYSIS,
                        "Web server access log",
                        "These entries appear in a web server log within a few seconds. What is being attempted?",
                        List.of(
                                ev("Request", "GET /products?id=1' OR '1'='1 HTTP/1.1"),
                                ev("Request", "GET /products?id=1 UNION SELECT null,username,password FROM users--"),
                                ev("User-Agent", "sqlmap/1.7.11#stable"),
                                ev("Response codes", "500, 500, 200")),
                        "SQL injection, run by an automated tool. The payloads are textbook: a tautology to test "
                                + "whether input reaches the query, then a UNION SELECT aimed straight at a credentials "
                                + "table. The user agent names the tool outright. What matters most is the response "
                                + "pattern: the 500 errors show the database parsing attacker input, and the closing "
                                + "200 suggests a payload that worked, so treat this as a probable data exposure and "
                                + "check what that request returned.",
                        wrong("xss", "Cross-site scripting"),
                        right("sqli", "SQL injection against the products endpoint"),
                        wrong("dos", "A denial-of-service attempt"),
                        wrong("crawler", "A search engine crawler with an unusual user agent")),

                scenario(3, Difficulty.ADVANCED, ScenarioType.LOG_ANALYSIS,
                        "Two sign-ins, one account",
                        "Your identity provider reports these two successful sign-ins for the same user.",
                        List.of(
                                ev("09:12 UTC", "Sign-in succeeded - Boston, US - Chrome on macOS - MFA satisfied"),
                                ev("09:41 UTC", "Sign-in succeeded - Kyiv, UA - Firefox on Windows - MFA satisfied"),
                                ev("Distance", "Approximately 7,300 km"),
                                ev("Elapsed", "29 minutes")),
                        "Impossible travel: the account is compromised despite MFA passing. Nobody covers 7,300 km "
                                + "in 29 minutes, so the two sessions cannot both be the real user. That MFA succeeded "
                                + "on the second sign-in does not clear it and is in fact the alarming part, since it "
                                + "points to a stolen session token, a registered attacker device, or a relayed code. "
                                + "Revoke active sessions, reset credentials, and review what the second session "
                                + "accessed. A VPN is worth ruling out, but it is the exception to confirm, not the "
                                + "assumption to start from.",
                        wrong("vpn", "The user connected through a VPN; no action needed"),
                        wrong("clock", "A clock synchronisation error between log sources"),
                        right("impossible", "Impossible travel indicating a compromised account"),
                        wrong("safe", "Normal activity, because MFA succeeded both times")),

                scenario(4, Difficulty.ADVANCED, ScenarioType.LOG_ANALYSIS,
                        "Outbound firewall log",
                        "A workstation shows this outbound pattern overnight, long after the user went home.",
                        List.of(
                                ev("Pattern", "Connection to 198.51.100.77:8443 every 60 seconds, +/- 2 seconds"),
                                ev("Duration", "Continuous from 19:02 to 06:00"),
                                ev("Bytes per connection", "Consistently 512-640 bytes"),
                                ev("Destination reputation", "Newly registered, no business relationship")),
                        "Command-and-control beaconing from malware on the workstation. The signature is the "
                                + "regularity: human and normal application traffic varies, while a fixed 60-second "
                                + "interval with a near-constant payload size is a program checking in for "
                                + "instructions. That it continues all night with the user gone rules out ordinary "
                                + "activity, and a newly registered destination with no business relationship "
                                + "completes the picture. Isolate the host from the network and investigate rather "
                                + "than just blocking the address, since the malware is still resident.",
                        wrong("update", "A software update service checking for patches"),
                        wrong("backup", "A scheduled overnight backup"),
                        right("beacon", "Malware beaconing to a command-and-control server"),
                        wrong("ntp", "Routine time synchronisation")),

                scenario(5, Difficulty.INTERMEDIATE, ScenarioType.LOG_ANALYSIS,
                        "A wave of 404s",
                        "One address generates this traffic over about two minutes.",
                        List.of(
                                ev("Requests", "GET /admin, /wp-admin, /phpmyadmin, /.git/config, /.env, /backup.zip"),
                                ev("Volume", "412 requests in 118 seconds from 198.51.100.23"),
                                ev("Responses", "411 x 404, 1 x 200 for /.env")),
                        "Automated reconnaissance, and one probe found something. The request list is a scanner "
                                + "walking a wordlist of common administrative paths and careless files. The 404s are "
                                + "noise; the single 200 is the finding, because a reachable .env file typically holds "
                                + "database credentials and API keys in plain text. Treat those secrets as exposed and "
                                + "rotate them, then remove the file from the web root. Rate-limiting the scanner is "
                                + "worth doing but does not undo what it already retrieved.",
                        wrong("dos", "A denial-of-service attack"),
                        wrong("crawler", "A misconfigured search engine crawler"),
                        right("recon", "Automated scanning that found an exposed .env file"),
                        wrong("harmless", "Harmless noise, since almost everything returned 404"))));
    }

    // ------------------------------------------------------------------ helpers

    private static Scenario scenario(int order, Difficulty difficulty, ScenarioType type, String title,
            String text, List<EvidenceItem> evidence, String explanation, AnswerOption... options) {
        Scenario scenario = new Scenario();
        scenario.setOrderIndex(order);
        scenario.setDifficulty(difficulty);
        scenario.setType(type);
        scenario.setTitle(title);
        scenario.setScenarioText(text);
        scenario.setEvidence(List.copyOf(evidence));
        scenario.setExplanation(explanation);
        scenario.setPoints(10);
        scenario.setOptions(List.of(options));
        return scenario;
    }

    private static EvidenceItem ev(String label, String value) {
        return new EvidenceItem(label, value);
    }

    private static AnswerOption right(String id, String text) {
        return new AnswerOption(id, text, true);
    }

    private static AnswerOption wrong(String id, String text) {
        return new AnswerOption(id, text, false);
    }
}
