import {
  LOCATION_MAX_LENGTH,
  QUERY_MAX_LENGTH,
  hrefFor,
  readFilter,
  skillsLine,
  workplaceLabel,
  type Filter,
} from './jobs'

const recommended: Filter = {
  view: 'recommended',
  query: '',
  remoteOnly: false,
  location: '',
  page: 1,
}

describe('readFilter', () => {
  it('is the recommended jobs, anywhere, from the first page, when nothing is asked for', () => {
    expect(readFilter({})).toEqual(recommended)
  })

  it('reads remote only from its ticked box, and the place, trimmed', () => {
    expect(readFilter({ remoteOnly: 'on', location: '  London ' })).toEqual({
      ...recommended,
      remoteOnly: true,
      location: 'London',
    })
  })

  it('reads a search, and what was typed, trimmed', () => {
    expect(readFilter({ view: 'search', q: ' backend engineer ' })).toEqual({
      ...recommended,
      view: 'search',
      query: 'backend engineer',
    })
  })

  it('takes any other view as the recommended jobs', () => {
    expect(readFilter({ view: 'everything' }).view).toBe('recommended')
  })

  it('reads the page, from 1 to 1000, taking anything else as the first', () => {
    expect(readFilter({ page: '3' }).page).toBe(3)
    expect(readFilter({ page: '1000' }).page).toBe(1000)
    for (const page of ['0', '-2', '1001', 'two', '2.5', '']) {
      expect(readFilter({ page }).page).toBe(1)
    }
  })

  it('takes the first of a value given twice, as a url can carry', () => {
    expect(readFilter({ location: ['UK', 'Spain'] }).location).toBe('UK')
  })

  it('cuts a place or a search longer than the api takes, rather than failing the page', () => {
    expect(readFilter({ location: 'x'.repeat(200) }).location).toHaveLength(LOCATION_MAX_LENGTH)
    expect(readFilter({ q: 'x'.repeat(300) }).query).toHaveLength(QUERY_MAX_LENGTH)
  })
})

describe('hrefFor', () => {
  it('is the bare page for the recommended jobs, with nothing narrowed', () => {
    expect(hrefFor(recommended)).toBe('?')
  })

  it('carries the view, the search, the filter and the page, as the form would', () => {
    expect(
      hrefFor({
        view: 'search',
        query: 'kotlin & go',
        remoteOnly: true,
        location: 'London',
        page: 2,
      }),
    ).toBe('?view=search&q=kotlin+%26+go&location=London&remoteOnly=on&page=2')
  })

  it('leaves out the first page, and a search on the recommended jobs', () => {
    expect(hrefFor({ ...recommended, query: 'kotlin', page: 1 })).toBe('?')
  })
})

describe('workplaceLabel', () => {
  it('says where the job is done, in plain words', () => {
    expect(workplaceLabel('REMOTE')).toBe('Remote')
    expect(workplaceLabel('HYBRID')).toBe('Hybrid')
    expect(workplaceLabel('ONSITE')).toBe('On site')
  })

  it('says nothing when the board did not say', () => {
    expect(workplaceLabel(undefined)).toBeUndefined()
  })
})

describe('skillsLine', () => {
  it('lists the skills the job asks for, as a sentence', () => {
    expect(skillsLine(['Kotlin'])).toBe('Asks for Kotlin')
    expect(skillsLine(['Kotlin', 'Kafka'])).toBe('Asks for Kotlin and Kafka')
    expect(skillsLine(['Kotlin', 'Kafka', 'PostgreSQL'])).toBe(
      'Asks for Kotlin, Kafka and PostgreSQL',
    )
  })
})
