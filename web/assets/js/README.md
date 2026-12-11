# JavaScript düzeni

- `site.js`: ana sayfada modülleri başlatan giriş noktası.
- `modules/listing-search.js`: ilan arama, kategori ve konum filtreleri.
- `modules/favorites.js`: örnek favori düğmesi davranışı.
- `modules/search-tabs.js`: arama sekmelerinin demo davranışı.

Yeni bir davranış eklerken tek sorumluluklu modül oluştur ve `site.js` içinden başlat. Modüller ilgili HTML elemanları bulunmadığında hata vermeden çıkmalıdır. Ana sayfada ES module olarak yüklenir; diğer sayfalarda kullanılmayan modüller indirilmez.
