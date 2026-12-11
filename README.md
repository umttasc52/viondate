# AracBasi

Ücretsiz ilan platformu. Tüm kullanıcılar temel özellikleri ücretsiz kullanır; yalnızca isteğe bağlı gönüllü bağış desteği bulunur.

## Teknoloji

- **Mobil uygulama:** Flutter / Dart (CodeAssist IDE)
- **Web sitesi ve yönetim paneli:** PHP + HTML + CSS + JavaScript
- **API:** PHP
- **Veritabanı:** MySQL
- **Sunucu:** cPanel
- **Web dağıtımı:** GitHub Actions üzerinden FTP

## Depo düzeni

- `android/`, `lib/`, `pubspec.yaml`, `module.toml` — Flutter projesinin kökü. CodeAssist'te doğrudan bu repo kökünü aç.
- `web/` — Canlı web sitesi, yönetim paneli, PHP API ve web varlıkları. FTP ile yalnızca bu klasör yayınlanır.
- `database/` — MySQL şeması ve veritabanı notları.
- `docs/` — Mimari ve geliştirme belgeleri.
- `.github/workflows/deploy.yml` — Sadece `web/**` değişikliklerinde cPanel'e FTP dağıtımı.

## Geliştirme akışı

1. CodeAssist'te `umttasc52/AracBasi` reposunu klonla ve repo kökünü Flutter projesi olarak aç.
2. Flutter kaynak kodunu `lib/` altında geliştir.
3. Web sitesi ve yönetim panelini `web/` altında geliştir.
4. Değişiklikleri `main` dalına gönder.
5. Yalnızca `web/` içindeki değişiklikler FTP workflow'unu çalıştırır. Flutter dosyaları FTP ile sunucuya gönderilmez.

## FTP ayarı

GitHub Actions Secrets:
- `FTP_SERVER`
- `FTP_USERNAME`
- `FTP_PASSWORD`
- `FTP_SERVER_DIR`

`FTP_SERVER_DIR`, web sitesinin sunucudaki kök dizini olmalıdır (ör. cPanel'de `public_html/`). Workflow `web/` içeriğini bu dizine gönderir. İlk canlı dağıtımdan önce bu hedef dizini doğrula.

Yönetim paneli, kimlik doğrulama ve sunucu tarafı yetkilendirme eklenene kadar kapalı bir hazırlık ekranıdır.
