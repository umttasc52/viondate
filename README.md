# AracBasi

Ücretsiz ilan platformu. Tüm kullanıcılar temel özellikleri ücretsiz kullanır; yalnızca isteğe bağlı gönüllü bağış desteği bulunur.

## Teknoloji kararı

- **Android uygulaması:** Flutter / Dart
- **Web sitesi:** PHP + HTML + CSS + JavaScript
- **API:** PHP
- **Veritabanı:** MySQL
- **Sunucu:** cPanel
- **Dağıtım:** GitHub Actions üzerinden FTP

Mobil uygulama ve web sitesi aynı PHP API'sini kullanır. Böylece ilanlar, kullanıcılar ve favoriler iki platformda ortak veritabanında tutulur.

## Proje klasörleri

- `mobile/` — CodeAssist ile oluşturulacak Flutter uygulaması
- `server/` — PHP web sitesi ve API
- `database/` — MySQL şeması ve veritabanı notları
- `docs/` — Mimari ve geliştirme belgeleri
- `.github/workflows/` — test ve dağıtım otomasyonları

## Geliştirme

Önce mobil uygulamanın temel Flutter projesi oluşturulacak. Ardından PHP API ve MySQL şeması hazırlanacak. FTP dağıtımı, gerçek proje klasörleri hazır olduğunda yalnızca yayınlanması gereken dosyaları gönderecek şekilde güncellenecek.

> FTP test workflow'u şu an yalnızca bağlantıyı sınamak içindir; gerçek site dosyalarını yayınlamaz.
