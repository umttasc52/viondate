# AracBasi

Ücretsiz ilan platformu. Tüm kullanıcılar temel özellikleri ücretsiz kullanır; yalnızca isteğe bağlı gönüllü bağış desteği bulunur.

## Teknoloji

- **Android uygulaması:** Flutter / Dart (CodeAssist IDE)
- **Web sitesi:** PHP + HTML + CSS + JavaScript
- **API:** PHP
- **Veritabanı:** MySQL
- **Sunucu:** cPanel
- **Dağıtım:** GitHub Actions üzerinden FTP

Mobil uygulama ve web sitesi aynı PHP API'sini kullanacak. Böylece ilanlar, kullanıcılar ve favoriler iki platformda ortak veritabanında tutulacak.

## Proje klasörleri

- `mobile/` — CodeAssist'te oluşturduğun Flutter projesinin repodaki kopyası
- `server/` — PHP web sitesi ve API
- `database/` — MySQL şeması ve veritabanı notları
- `docs/` — Mimari ve geliştirme belgeleri
- `.github/workflows/` — test ve dağıtım otomasyonları

## CodeAssist ile çalışma

CodeAssist'te mevcut projeyi açarken repodaki `mobile/` klasörünü proje kökü olarak kullan. Flutter kaynak kodu `mobile/lib/main.dart` dosyasındadır. Değişiklik yapmadan önce GitHub'dan güncel `main` dalını al; sonra değişikliklerini commit ve push et.

## Dağıtım notu

FTP workflow'u şu an yalnızca bağlantı testi içindir ve `.deploy-test/` klasörünü ayrı bir test dizinine gönderir. Gerçek PHP web/API dosyaları hazır olduğunda canlı yayın workflow'u ayrıca yapılandırılacak.
