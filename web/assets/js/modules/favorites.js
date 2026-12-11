export function initFavorites(showToast) {
  document.querySelectorAll('.favorite-button').forEach((button) => {
    button.addEventListener('click', () => {
      const isActive = button.getAttribute('aria-pressed') === 'true';
      button.setAttribute('aria-pressed', String(!isActive));
      button.textContent = isActive ? '♡' : '♥';
      showToast(isActive ? 'Favorilerden çıkarıldı' : 'Demo: Favorilere eklendi');
    });
  });
}
