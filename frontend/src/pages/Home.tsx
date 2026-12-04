import { Link } from 'react-router';
import { ArrowRight, BarChart3, Code2, Hourglass, Link2, PencilLine, QrCode, ShieldCheck, Check, X } from 'lucide-react';
import { ShortenForm } from '../components/ShortenForm';
import { useAuth } from '../hooks/useAuth';
import { useDocumentTitle } from '../hooks/useDocumentTitle';

const features = [
  { icon: Link2, title: 'Custom aliases', body: 'Swap random codes for memorable back-halves like /spring-sale. Aliases are unique and checked instantly.' },
  { icon: QrCode, title: 'QR codes, built in', body: 'Every link gets a crisp QR code you can download as PNG for print or SVG for design tools.' },
  { icon: BarChart3, title: 'Click analytics', body: 'Daily clicks and unique visitors, plus top referrers, devices, browsers and operating systems.' },
  { icon: PencilLine, title: 'Edit any time', body: 'Change a destination, alias or title after sharing. Updates go live on the next click.' },
  { icon: Hourglass, title: 'Expiration & control', body: 'Set links to expire at a specific time, or pause them without deleting their history.' },
  { icon: ShieldCheck, title: 'Safety by default', body: 'Destinations are validated, private-network and redirect-chain links are blocked, and abuse is rate limited.' },
];

const steps = [
  { title: 'Paste your long URL', body: 'Drop in any http or https link. No account is needed for a quick short link.' },
  { title: 'Customise and share', body: 'Pick an alias, set an expiry and grab the QR code, then share it anywhere.' },
  { title: 'Watch the clicks', body: 'Sign in to see when your links were clicked, from which devices, and where visitors came from.' },
];

export default function Home() {
  const { user } = useAuth();
  useDocumentTitle();

  return (
    <>
      <section className="relative overflow-hidden border-b border-slate-200 dark:border-slate-800">
        <div className="bg-grid absolute inset-0 [mask-image:radial-gradient(ellipse_at_top,black_30%,transparent_75%)]" aria-hidden />
        <div className="absolute -top-40 left-1/2 h-80 w-[48rem] -translate-x-1/2 rounded-full bg-emerald-400/15 blur-3xl dark:bg-emerald-500/10" aria-hidden />
        <div className="relative mx-auto max-w-3xl px-4 pt-20 pb-20 text-center sm:px-6 sm:pt-28">
          <p className="mx-auto mb-6 inline-flex animate-fade-in items-center gap-2 rounded-full border border-slate-200 bg-white/70 px-3 py-1 text-xs font-medium text-slate-600 backdrop-blur dark:border-slate-700 dark:bg-slate-900/70 dark:text-slate-300">
            <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" aria-hidden /> Free URL shortener with built-in analytics
          </p>
          <h1 className="animate-rise text-4xl font-semibold tracking-[-0.03em] text-balance text-slate-900 sm:text-6xl dark:text-white">
            Short links that show you <span className="text-emerald-600 dark:text-emerald-400">what happens next.</span>
          </h1>
          <p className="mx-auto mt-5 max-w-xl animate-rise text-lg text-pretty text-slate-600 [animation-delay:60ms] dark:text-slate-300">
            Shorten any URL in a second, brand it with a custom alias, print it as a QR code, and see every click, without tracking cookies.
          </p>
          <div className="mt-10 animate-rise [animation-delay:120ms]">
            <ShortenForm user={user} />
          </div>
          <ul className="mt-6 flex flex-wrap justify-center gap-x-6 gap-y-2 text-sm text-slate-500 dark:text-slate-400">
            {['No account needed', 'QR code included', 'No ads, no tracking cookies'].map((item) => (
              <li key={item} className="flex items-center gap-1.5">
                <Check className="h-4 w-4 text-emerald-600 dark:text-emerald-400" aria-hidden /> {item}
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section id="features" className="scroll-mt-20 py-20 sm:py-24">
        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <div className="max-w-2xl">
            <p className="text-sm font-semibold text-emerald-700 dark:text-emerald-400">Everything in one place</p>
            <h2 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900 sm:text-4xl dark:text-white">More than a shorter URL</h2>
            <p className="mt-4 text-lg text-slate-600 dark:text-slate-300">
              A free account turns every short link into something you can manage, measure and change after it has been shared.
            </p>
          </div>
          <div className="mt-12 grid gap-px overflow-hidden rounded-2xl border border-slate-200 bg-slate-200 sm:grid-cols-2 lg:grid-cols-3 dark:border-slate-800 dark:bg-slate-800">
            {features.map(({ icon: Icon, title, body }) => (
              <div key={title} className="group bg-white p-7 transition-colors hover:bg-slate-50 dark:bg-slate-950 dark:hover:bg-slate-900">
                <span className="inline-flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-600/10 transition-transform group-hover:-translate-y-0.5 dark:bg-emerald-500/10 dark:text-emerald-300 dark:ring-emerald-400/20">
                  <Icon className="h-5 w-5" aria-hidden />
                </span>
                <h3 className="mt-5 font-semibold text-slate-900 dark:text-white">{title}</h3>
                <p className="mt-2 text-sm leading-relaxed text-slate-600 dark:text-slate-400">{body}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      <section className="border-y border-slate-200 bg-white py-20 sm:py-24 dark:border-slate-800 dark:bg-slate-900/40">
        <div className="mx-auto max-w-6xl px-4 sm:px-6">
          <h2 className="text-3xl font-semibold tracking-tight text-slate-900 sm:text-4xl dark:text-white">How it works</h2>
          <ol className="mt-12 grid gap-8 md:grid-cols-3">
            {steps.map((step, index) => (
              <li key={step.title} className="relative">
                <span className="font-mono text-sm font-semibold text-emerald-700 dark:text-emerald-400">0{index + 1}</span>
                <div className="mt-3 h-px bg-gradient-to-r from-slate-300 to-transparent dark:from-slate-700" aria-hidden />
                <h3 className="mt-5 text-lg font-semibold text-slate-900 dark:text-white">{step.title}</h3>
                <p className="mt-2 text-slate-600 dark:text-slate-400">{step.body}</p>
              </li>
            ))}
          </ol>
        </div>
      </section>

      <section className="py-20 sm:py-24">
        <div className="mx-auto grid max-w-6xl items-center gap-12 px-4 sm:px-6 lg:grid-cols-2">
          <div>
            <p className="text-sm font-semibold text-emerald-700 dark:text-emerald-400">Privacy-friendly analytics</p>
            <h2 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900 sm:text-4xl dark:text-white">Useful numbers, not surveillance</h2>
            <p className="mt-4 text-lg text-slate-600 dark:text-slate-300">
              Shortlink counts visits without cookies and never stores visitors’ IP addresses. Bots and link-preview crawlers are filtered out so your numbers reflect people.
            </p>
            <Link to="/privacy" className="mt-6 inline-flex items-center gap-1 text-sm font-semibold text-emerald-700 hover:underline dark:text-emerald-400">
              Read the privacy policy <ArrowRight className="h-4 w-4" aria-hidden />
            </Link>
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
              <h3 className="font-semibold text-slate-900 dark:text-white">What we record per click</h3>
              <ul className="mt-4 space-y-2.5 text-sm text-slate-600 dark:text-slate-300">
                {['Time of the click', 'Referring website (domain only)', 'Browser, OS and device type', 'A daily-rotating anonymous visitor hash'].map((item) => (
                  <li key={item} className="flex gap-2">
                    <Check className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600 dark:text-emerald-400" aria-hidden /> {item}
                  </li>
                ))}
              </ul>
            </div>
            <div className="rounded-2xl border border-slate-200 bg-white p-6 dark:border-slate-800 dark:bg-slate-900">
              <h3 className="font-semibold text-slate-900 dark:text-white">What we never store</h3>
              <ul className="mt-4 space-y-2.5 text-sm text-slate-600 dark:text-slate-300">
                {['IP addresses', 'Cookies on visitors’ devices', 'Full referrer URLs or search terms', 'Cross-site or cross-day profiles'].map((item) => (
                  <li key={item} className="flex gap-2">
                    <X className="mt-0.5 h-4 w-4 shrink-0 text-slate-400" aria-hidden /> {item}
                  </li>
                ))}
              </ul>
            </div>
          </div>
        </div>
      </section>

      <section className="px-4 pb-24 sm:px-6">
        <div className="relative mx-auto max-w-6xl overflow-hidden rounded-3xl bg-slate-900 px-6 py-14 text-center sm:px-12 dark:bg-slate-900 dark:ring-1 dark:ring-slate-800">
          <div className="absolute -right-24 -bottom-24 h-72 w-72 rounded-full bg-emerald-500/20 blur-3xl" aria-hidden />
          <h2 className="relative text-3xl font-semibold tracking-tight text-white sm:text-4xl">Ready to see where your clicks come from?</h2>
          <p className="relative mx-auto mt-4 max-w-lg text-slate-300">Create a free account to manage your links, choose aliases and unlock analytics.</p>
          <div className="relative mt-8 flex flex-wrap justify-center gap-3">
            <Link to={user ? '/dashboard' : '/register'} className="inline-flex h-12 items-center gap-2 rounded-xl bg-emerald-500 px-6 font-medium text-emerald-950 hover:bg-emerald-400">
              {user ? 'Open your dashboard' : 'Create a free account'} <ArrowRight className="h-4 w-4" aria-hidden />
            </Link>
            <a href="/api/docs" className="inline-flex h-12 items-center gap-2 rounded-xl border border-white/15 px-6 font-medium text-white hover:bg-white/10">
              <Code2 className="h-4 w-4" aria-hidden /> Explore the API
            </a>
          </div>
        </div>
      </section>
    </>
  );
}
