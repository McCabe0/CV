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
