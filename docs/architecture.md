# AracBasi — Mimari kararları

## 1. Depo düzeni

- Repo kökü Flutter / Dart Android uygulamasıdır.
- `web/` PHP tabanlı web sitesi, yönetim paneli ve API alanıdır.
- `database/` MySQL şemalarını ve değişikliklerini tutar.
- `docs/` proje belgelerini tutar.

## 2. Platformlar

### Android
Flutter ve Dart kullanılacak. CodeAssist'te GitHub reposunun kökü açılacak; `lib/main.dart` uygulamanın giriş dosyasıdır.

### Web
Web sitesi PHP, HTML, CSS ve JavaScript ile `web/` altında geliştirilecek. İlan sayfaları sunucu tarafında HTML üretecek; arama motorları için uygun sayfa çıktısı hedeflenecek.

### Backend ve veri
PHP API, Flutter uygulamasına ve web sitesine ortak veri sağlayacak. MySQL kullanılacak. Veritabanı şemaları `database/` altında sürümlenecek.

## 3. Veri akışı

- Flutter Android uygulaması → PHP API → MySQL
- PHP web sitesi / yönetim paneli → PHP servisleri ve API → MySQL

İş kuralları sunucu tarafında ortak tutulacak.

## 4. İlk sürüm kapsamı

1. Kayıt ve giriş
2. İlan kategorileri
3. İlan ekleme, düzenleme ve silme
4. Fotoğraf yükleme
5. Arama ve filtreleme
6. Favoriler
7. Kullanıcı profilleri
8. Şikayet ve yönetici moderasyonu

Mesajlaşma ve gönüllü bağış sonraki aşamalarda eklenecek. Tüm temel özellikler ücretsiz kalacak.

## 5. Dağıtım

- Flutter uygulaması CodeAssist üzerinden geliştirilip Android cihazda test edilecek.
- FTP workflow'u yalnızca `web/` klasörünü cPanel'e gönderir.
- Workflow, `main` dalında yalnızca `web/**` değişince otomatik çalışır; ayrıca elle başlatılabilir.
- Flutter kaynak kodu FTP ile sunucuya gönderilmez.
- FTP parolaları yalnızca GitHub Actions Secrets içinde tutulur.

## 6. Güvenlik

- Veritabanı bilgileri ve özel anahtarlar repoya yazılmayacak.
- `.env` dosyaları Git'e eklenmeyecek.
- Şifreler güvenli parola hash'i ile saklanacak.
- API girişleri doğrulanacak; dosya yüklemeleri tür ve boyut kontrolünden geçirilecek.
- Yönetici yetkileri her istekte sunucu tarafında denetlenecek.
- Admin paneli kimlik doğrulama ve yetkilendirme tamamlanana kadar kapalı kalacak.
