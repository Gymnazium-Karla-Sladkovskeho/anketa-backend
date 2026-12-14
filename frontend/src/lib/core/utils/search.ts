/** Lower-case text without diacritics, so "zak" finds "Žák". */
function searchText(value: string): string {
  return value.normalize('NFD').replace(/\p{M}/gu, '').toLocaleLowerCase().trim();
}

/** True when every word of the query occurs in the text. */
export function matchesSearch(text: string, query: string): boolean {
  const haystack = searchText(text);
  return searchText(query)
    .split(/\s+/)
    .every((word) => haystack.includes(word));
}
