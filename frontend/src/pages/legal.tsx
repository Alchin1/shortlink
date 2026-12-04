import type { ReactNode } from 'react';
import { Link } from 'react-router';
import { useDocumentTitle } from '../hooks/useDocumentTitle';

const LAST_UPDATED = 'December 3, 2026';
const REPO = 'https://github.com/Alchin1/shortlink';

function Prose({ eyebrow, title, intro, children }: { eyebrow: string; title: string; intro?: ReactNode; children: ReactNode }) {
  return (
    <article className="mx-auto max-w-3xl px-4 py-14 sm:px-6 sm:py-20">
      <p className="text-sm font-semibold text-emerald-700 dark:text-emerald-400">{eyebrow}</p>
      <h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900 sm:text-4xl dark:text-white">{title}</h1>
      {intro && <div className="mt-4 text-lg text-slate-600 dark:text-slate-300">{intro}</div>}
      <div className="mt-10 space-y-8 text-[15px] leading-7 text-slate-700 dark:text-slate-300 [&_a]:font-medium [&_a]:text-emerald-700 [&_a:hover]:underline dark:[&_a]:text-emerald-400 [&_h2]:mb-3 [&_h2]:text-xl [&_h2]:font-semibold [&_h2]:tracking-tight [&_h2]:text-slate-900 dark:[&_h2]:text-white [&_li]:ml-5 [&_li]:list-disc [&_li]:pl-1 [&_ul]:space-y-1.5 [&_code]:rounded [&_code]:bg-slate-100 [&_code]:px-1.5 [&_code]:py-0.5 [&_code]:font-mono [&_code]:text-[13px] dark:[&_code]:bg-slate-800">
        {children}
      </div>
    </article>
  );
}

export function About() {
  useDocumentTitle('About');
  return (
    <Prose
      eyebrow="About"
      title="Built to make sharing links simpler and more measurable"
      intro="Shortlink is a URL shortener with accounts, custom aliases, QR codes and privacy-friendly click analytics."
    >
      <section>
        <h2>What Shortlink does</h2>
        <p>
          Paste a long address and Shortlink gives you a short one that redirects to it. Anyone can shorten a link without signing up. With a free account you can choose custom
          aliases, edit or pause links after sharing them, set expiration dates, download QR codes, and see how each link performs: clicks and unique visitors per day, top
          referrers, devices, browsers and operating systems.
        </p>
      </section>
      <section>
        <h2>Principles</h2>
        <ul>
          <li>
            <strong>Honest numbers.</strong> Every figure in the dashboard comes from real redirects. Bots and link-preview crawlers are filtered out.
          </li>
          <li>
            <strong>Privacy by design.</strong> No visitor IP addresses or tracking cookies are stored. Unique visitors are estimated with an anonymous hash that changes every day.
          </li>
          <li>
            <strong>Safe redirects.</strong> Destinations are validated, and links to private networks, other shorteners or blocked domains are refused.
          </li>
        </ul>
      </section>
      <section>
        <h2>How it’s built</h2>
        <p>
          The backend is a Java 21 / Spring Boot 4 application with Spring Security, PostgreSQL and Flyway migrations. Redirects are served from an in-memory cache, and clicks
          are recorded asynchronously so visitors are never kept waiting. The frontend is a React and TypeScript single-page app styled with Tailwind CSS. The project ships with
          unit and integration tests, Docker images and a documented REST API (see the <a href="/api/docs">API reference</a>).
        </p>
      </section>
      <section>
        <h2>Who made it</h2>
        <p>
          Shortlink was created by Alchin Daryabarijavad. The source code is available on <a href={REPO}>GitHub</a>, where you can also report bugs or abuse.
        </p>
      </section>
    </Prose>
  );
}

export function Privacy() {
  useDocumentTitle('Privacy Policy');
  return (
    <Prose eyebrow={`Last updated ${LAST_UPDATED}`} title="Privacy Policy" intro="This policy explains what information Shortlink processes, why, and the choices you have.">
      <section>
        <h2>1. Information you give us</h2>
        <ul>
          <li>
            <strong>Account details:</strong> your name, email address and password. Passwords are stored only as a salted bcrypt hash and are never visible to anyone.
          </li>
          <li>
            <strong>Links:</strong> the destination URLs you shorten, plus any alias, title and expiration date you set, with creation and update times.
          </li>
        </ul>
        <p className="mt-3">Links created without an account are not associated with any person.</p>
      </section>
      <section>
        <h2>2. Information recorded when someone opens a short link</h2>
        <p>For each redirect made by a person (not a bot), Shortlink records:</p>
        <ul className="mt-2">
          <li>the date and time of the click;</li>
          <li>the domain of the referring website, if the browser sends one (never the full referrer URL);</li>
          <li>the browser family, operating system and device type, derived from the User-Agent header;</li>
          <li>
            a visitor hash: a keyed, one-way hash of the IP address, User-Agent and the current date, used only to count unique visitors per day. The key is secret and the
            input includes the date, so the hash cannot be reversed and cannot link visits across days.
          </li>
        </ul>
        <p className="mt-3">
          Shortlink does <strong>not</strong> store visitors’ IP addresses, does not set cookies on visitors’ devices when they follow a link, and does not build profiles. These
          statistics are visible only to the owner of the link.
        </p>
      </section>
      <section>
        <h2>3. Cookies and local storage</h2>
        <ul>
          <li>
            <code>sl_session</code>: keeps you signed in (HttpOnly, expires after 7 days or when you sign out).
          </li>
          <li>
            <code>XSRF-TOKEN</code>: a security token that protects your account against cross-site request forgery.
          </li>
          <li>
            <code>shortlink-theme</code> (local storage): remembers your light/dark mode preference.
          </li>
        </ul>
        <p className="mt-3">There are no advertising, analytics or third-party tracking cookies, and the website loads no third-party scripts or fonts.</p>
      </section>
      <section>
        <h2>4. How information is used</h2>
        <ul>
          <li>to provide the service: redirecting links, showing your dashboard and analytics, and signing you in;</li>
          <li>
            to keep the service safe: rate limiting uses the requesting IP address in memory only, for at most a few hours, to slow down abuse; destination URLs are checked against
            safety rules;
          </li>
          <li>to diagnose problems through short-lived server logs kept by our hosting provider.</li>
        </ul>
        <p className="mt-3">Your information is never sold or used for advertising.</p>
      </section>
      <section>
        <h2>5. Service providers</h2>
        <p>
          Shortlink runs on third-party infrastructure: an application hosting provider and a managed PostgreSQL database provider, which process data on our behalf. If the
          operator enables Google Safe Browsing checks, destination URLs submitted for shortening are sent to Google to be checked for malware and phishing, under Google’s
          privacy policy.
        </p>
      </section>
      <section>
        <h2>6. Retention and deletion</h2>
        <p>
          Your account, links and click records are kept until you delete them. Deleting a link permanently deletes its click history. Deleting your account from{' '}
          <Link to="/settings">Settings</Link> immediately and permanently deletes your account, all of your links and all of their analytics. Anonymous links are kept
          indefinitely unless they expire or are removed for abuse.
        </p>
      </section>
      <section>
        <h2>7. Your rights</h2>
        <p>
          You can view your data in the dashboard and delete it at any time. Depending on where you live, you may have additional rights, such as access, correction or
          portability. To exercise them, or to ask any privacy question, open an issue on <a href={`${REPO}/issues`}>GitHub</a> without including personal data, and we will
          arrange a private channel.
        </p>
      </section>
      <section>
        <h2>8. Security</h2>
        <p>
          Connections are encrypted in transit when the service is accessed over HTTPS. Passwords are hashed with bcrypt, sessions use signed tokens in HttpOnly cookies, and
          access to every link and its analytics is restricted to its owner. No system is perfectly secure, but we work to protect your information.
        </p>
      </section>
      <section>
        <h2>9. Children</h2>
        <p>Shortlink is not directed at children under 16, and we do not knowingly create accounts for them.</p>
      </section>
      <section>
        <h2>10. Changes</h2>
        <p>If this policy changes, the updated version will be posted on this page with a new “last updated” date.</p>
      </section>
    </Prose>
  );
}

export function Terms() {
  useDocumentTitle('Terms of Service');
  return (
    <Prose eyebrow={`Last updated ${LAST_UPDATED}`} title="Terms of Service" intro="By using Shortlink you agree to these terms. Please read them carefully.">
      <section>
        <h2>1. The service</h2>
        <p>
          Shortlink lets you create short URLs that redirect to destinations you choose, generate QR codes, and, with an account, manage links and view click statistics. The
          service is provided free of charge.
        </p>
      </section>
      <section>
        <h2>2. Your account</h2>
        <p>
          You must provide accurate information and keep your password secure. You are responsible for activity under your account. You can delete your account at any time from{' '}
          <Link to="/settings">Settings</Link>.
        </p>
      </section>
      <section>
        <h2>3. Acceptable use</h2>
        <p>You may not use Shortlink to create, share or disguise links that:</p>
        <ul className="mt-2">
          <li>lead to phishing, malware, scams or other deceptive or harmful content;</li>
          <li>distribute spam or unsolicited bulk messages;</li>
          <li>point to illegal content, or content that infringes the rights of others;</li>
          <li>harass, threaten or exploit any person, including minors;</li>
          <li>evade the safety checks, rate limits or blocklists of Shortlink or any other service.</li>
        </ul>
        <p className="mt-3">
          You also may not interfere with the service, attempt to access other users’ data, or send automated traffic that degrades it. Use of the API must respect the
          published rate limits.
        </p>
      </section>
      <section>
        <h2>4. Enforcement</h2>
        <p>
          We may refuse to shorten a URL, disable or delete links, block domains, and suspend or delete accounts that violate these terms or put users at risk, with or without
          notice. To report an abusive link, open an issue on <a href="https://github.com/Alchin1/shortlink/issues">GitHub</a> with the short URL.
        </p>
      </section>
      <section>
        <h2>5. Your content</h2>
        <p>
          You keep all rights to the URLs and titles you submit. You grant Shortlink the permission needed to store them and operate the redirects and statistics. You are
          responsible for the destinations you link to.
        </p>
      </section>
      <section>
        <h2>6. Availability and changes</h2>
        <p>
          Shortlink is provided “as is” and “as available”, without warranties of any kind. It runs on free-tier infrastructure, may be briefly unavailable (for example while a
          sleeping server wakes up), and features may change or be discontinued. Do not rely on Shortlink for critical or emergency communication.
        </p>
      </section>
      <section>
        <h2>7. Limitation of liability</h2>
        <p>
          To the maximum extent permitted by law, the creator of Shortlink is not liable for any indirect, incidental or consequential damages, or for any loss of data, revenue
          or traffic, arising from your use of, or inability to use, the service.
        </p>
      </section>
      <section>
        <h2>8. Changes to these terms</h2>
        <p>
          We may update these terms. The current version is always available on this page with its “last updated” date. Continuing to use Shortlink after changes take effect
          means you accept them.
        </p>
      </section>
      <section>
        <h2>9. Privacy</h2>
        <p>
          How we handle information is described in the <Link to="/privacy">Privacy Policy</Link>.
        </p>
      </section>
    </Prose>
  );
}
