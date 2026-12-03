# Ticket: More job sources

Written 2026-12-03. Parked: not started.

## Summary

Today every job comes from a company we track, and we crawl that company's board on Greenhouse, Lever,
Ashby or Workable. That's a few dozen companies. This ticket adds sources that cover far more of the UK
market.

## Not Indeed

Indeed's Publisher API is closed to new keys. Its current APIs, such as Sponsored Jobs, are for employers
and only open to partners. Its terms forbid scraping, and it blocks scrapers.

## Options

1. **UK job aggregators. This is the biggest gain.**
   - [Adzuna](https://developer.adzuna.com/overview): a free, self-serve app ID and key. It
     [searches by keywords and location](https://developer.adzuna.com/docs/search) across the UK.
   - [Reed.co.uk](https://www.reed.co.uk/developers/jobseeker): a free Jobseeker API key, a search with
     100 results a page, and a separate call for each job's full description.
2. **More applicant-tracking-system boards.** SmartRecruiters, Recruitee, Personio and Teamtailor have
   public boards that work like the ones we crawl now. Each is one new source type, and companies are then
   added in the admin area. They bring fewer jobs, but every job comes straight from the employer.

**Recommendation:** start with Adzuna as one new source type, then add Reed once we've read its terms.

## What aggregators change in the design

- **Search, not boards:** each day, crawl by search terms within the UK, such as the target roles and
  skills on users' profiles.
- **The company is only a name:** a job can no longer require a tracked company. It needs a source of its
  own, and that means a database change.
- **Apply links:** Adzuna and Reed links pass through their own pages first, so the promise to "apply on
  the company's own site" changes.
- **Terms:** they may require a "Jobs by Adzuna" credit and limit how long we keep their data. Read the
  terms before building.

## Before starting

- Get an Adzuna key from developer.adzuna.com and put it in `.env`.
- Read Adzuna's and Reed's terms on storing their data and crediting them.

## Extension: jobs in every sector, not only tech

Added 2026-12-03. Parked: the app stays mostly tech focused for now.

The goal later is jobs for anyone, such as accounting, healthcare, admin, retail and trades. Two parts of
the app assume tech today:

- **Where jobs come from.** Greenhouse, Lever, Ashby and Workable are mostly used by tech companies, and
  companies are added one at a time. More boards of that kind, such as SmartRecruiters, do not change this.
  Aggregators do. Adzuna can search [by category](https://developer.adzuna.com/docs/categories) across
  every UK sector, eg accounting-finance-jobs or healthcare-nursing-jobs, and Reed covers every sector too.
- **How CVs are written.** `cv-api/adapters/src/main/resources/cv-guide/guide.md` is "What makes a strong
  tech CV", and all six examples are tech roles. An accountant's CV would follow tech norms, and leave out
  qualifications (ACCA, ACA, CIMA), software (Xero, Sage, SAP) and regulation.

Matching already works for any sector, as it looks for the profile's skills as whole words, eg "Xero" or
"IFRS". The agents' prompts say nothing about tech.

What it would take, in order:

1. **CV writing for every sector.** Mostly writing, with little code. Make `guide.md` a general UK CV guide,
   and move the tech-only advice into the tech examples. Add examples such as `accounting.md`,
   `healthcare.md`, `retail.md` and `admin.md`, each with its own `roles:` line, eg
   `roles: accountant, accounting, finance, audit, bookkeeper, payroll, tax`. `FileCvGuide` already gives
   the example whose roles best fit the target role, so a new file needs no code. Add a test to
   `FileCvGuideTest` for each, eg a target role of "Management Accountant" gets the accounting example.
2. **Adzuna, searched by category.** The admin tracks searches (a category, maybe with keywords), not
   companies. Each search is crawled daily up to a page limit, to stay within Adzuna's free limits. The
   design changes above apply: a job's company is only a name, apply links go through Adzuna, and Adzuna
   is credited. Write a short decision note first, as this touches the domain, the database and the admin
   zone.
3. **Reed**, once Adzuna works.
4. **Polish.** Some ui wording, and the profile's projects and portfolio fields, lean towards tech. They
   are optional, so this can wait.
