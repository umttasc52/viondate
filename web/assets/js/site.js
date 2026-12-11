import { initListingSearch } from './modules/listing-search.js';
import { initFavorites } from './modules/favorites.js';
import { initSearchTabs } from './modules/search-tabs.js';

function createToast() {
  const toast = document.getElementById('toast');
  let timer;

  return (message) => {
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add('show');
    window.clearTimeout(timer);
    timer = window.setTimeout(() => toast.classList.remove('show'), 2200);
  };
}

function initSite() {
  const showToast = createToast();
  initListingSearch();
  initFavorites(showToast);
  initSearchTabs(showToast);
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initSite, { once: true });
} else {
  initSite();
}
