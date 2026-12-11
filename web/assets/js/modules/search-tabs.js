export function initSearchTabs(showToast) {
  const tabs = [...document.querySelectorAll('.search-tabs span')];
  tabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      tabs.forEach((item) => item.classList.remove('active'));
      tab.classList.add('active');
      showToast('Bu filtre demo aşamasında.');
    });
  });
}
