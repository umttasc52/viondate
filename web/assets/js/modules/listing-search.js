export function initListingSearch() {
  const form = document.getElementById('search-form');
  const query = document.getElementById('search-query');
  const category = document.getElementById('search-category');
  const location = document.getElementById('search-location');
  const cards = [...document.querySelectorAll('.listing-card')];
  const empty = document.getElementById('empty-state');
  const listings = document.getElementById('ilanlar');

  if (!form || !query || !category || !location || !empty || !listings) return;

  function filterListings() {
    const searchText = query.value.trim().toLocaleLowerCase('tr-TR');
    const selectedCategory = category.value;
    const locationText = location.value.trim().toLocaleLowerCase('tr-TR');
    let visibleCount = 0;

    cards.forEach((card) => {
      const cardText = (card.dataset.search || '').toLocaleLowerCase('tr-TR');
      const matches = (!searchText || cardText.includes(searchText)) &&
        (!selectedCategory || card.dataset.category === selectedCategory) &&
        (!locationText || cardText.includes(locationText));
      card.hidden = !matches;
      if (matches) visibleCount += 1;
    });

    empty.hidden = visibleCount > 0;
  }

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    filterListings();
    listings.scrollIntoView({ behavior: 'smooth' });
  });

  document.querySelectorAll('.category-card').forEach((button) => {
    button.addEventListener('click', () => {
      category.value = button.dataset.category || '';
      query.value = '';
      location.value = '';
      filterListings();
      listings.scrollIntoView({ behavior: 'smooth' });
    });
  });

  document.querySelectorAll('.popular-searches [data-search]').forEach((link) => {
    link.addEventListener('click', () => {
      query.value = link.dataset.search || '';
      filterListings();
    });
  });
}
