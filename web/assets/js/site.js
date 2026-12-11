(() => {
  const form = document.getElementById('search-form');
  const query = document.getElementById('search-query');
  const category = document.getElementById('search-category');
  const location = document.getElementById('search-location');
  const cards = [...document.querySelectorAll('.listing-card')];
  const empty = document.getElementById('empty-state');
  const toast = document.getElementById('toast');
  let toastTimer;

  function showToast(message) {
    toast.textContent = message;
    toast.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => toast.classList.remove('show'), 2200);
  }

  function filterListings() {
    const q = query.value.trim().toLocaleLowerCase('tr-TR');
    const c = category.value;
    const l = location.value.trim().toLocaleLowerCase('tr-TR');
    let visible = 0;
    cards.forEach(card => {
      const text = card.dataset.search.toLocaleLowerCase('tr-TR');
      const matches = (!q || text.includes(q)) &&
        (!c || card.dataset.category === c) &&
        (!l || text.includes(l));
      card.hidden = !matches;
      if (matches) visible++;
    });
    empty.hidden = visible !== 0;
  }

  form.addEventListener('submit', event => {
    event.preventDefault();
    filterListings();
    document.getElementById('ilanlar').scrollIntoView({behavior:'smooth'});
  });

  document.querySelectorAll('.category-card').forEach(button => {
    button.addEventListener('click', () => {
      category.value = button.dataset.category;
      query.value = '';
      location.value = '';
      filterListings();
      document.getElementById('ilanlar').scrollIntoView({behavior:'smooth'});
    });
  });

  document.querySelectorAll('[data-search]').forEach(link => {
    link.addEventListener('click', () => {
      query.value = link.dataset.search;
      filterListings();
    });
  });

  document.querySelectorAll('.favorite-button').forEach(button => {
    button.addEventListener('click', () => {
      const active = button.getAttribute('aria-pressed') === 'true';
      button.setAttribute('aria-pressed', String(!active));
      button.textContent = active ? '♡' : '♥';
      showToast(active ? 'Favorilerden çıkarıldı' : 'Demo: Favorilere eklendi');
    });
  });

  document.querySelectorAll('.search-tabs span').forEach(tab => {
    tab.addEventListener('click', () => {
      document.querySelectorAll('.search-tabs span').forEach(item => item.classList.remove('active'));
      tab.classList.add('active');
      showToast('Bu filtre demo aşamasında.');
    });
  });
})();
