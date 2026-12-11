# AracBasi — Mimari kararları

## 1. Platformlar

### Android
Flutter ve Dart kullanılacak. Mobil uygulama CodeAssist üzerinde geliştirilecek. CodeAssist'te Flutter projesi açmak için Dart/Flutter eklentisi kurulacak.

### Web
İlan platformunun herkese açık sayfaları PHP, HTML, CSS ve gerektiğinde JavaScript ile hazırlanacak. İlan detaylarının arama motorlarında bulunabilir olması önemli olduğu için ana ilan web sitesini Flutter Web yapmıyoruz. Flutter'ın resmi web dokümantasyonu, metin ağırlıklı ve SEO odaklı siteler için geleneksel HTML yaklaşımını öneriyor.

### Backend
PHP tabanlı API, hem Flutter uygulamasına hem web sitesine veri sağlayacak.

### Veritabanı
MySQL kullanılacak. Şema ve değişiklikler `database/` altında sürümlenecek.

## 2. Veri akışı

- Flutter Android uygulaması → PHP API → MySQL
- PHP web sitesi → aynı PHP servisleri/API → MySQL

İş kuralları tek yerde tutulacak; mobil ve web tarafında farklı ilan verileri oluşmayacak.

## 3. İlk sürüm kapsamı

1. Kayıt ve giriş
2. İlan kategorileri
3. İlan ekleme, düzenleme ve silme
4. Fotoğraf yükleme
5. Arama ve filtreleme
6. Favoriler
7. Kullanıcı profili
8. Şikayet ve yönetici moderasyonu

Mesajlaşma ve gönüllü bağış sonraki aşamalarda eklenecek.

## 4. Dağıtım

- Mobil APK, CodeAssist üzerinden oluşturulup test edilecek.
- PHP web/API dosyaları GitHub Actions FTP workflow'u ile cPanel'e aktarılacak.
- FTP parolaları yalnızca GitHub Actions Secrets içinde kalacak.
- Gerçek dağıtım workflow'u hazırlanırken hedef klasör ve yayınlanacak yollar ayrıca doğrulanacak.

## 5. Güvenlik

- Veritabanı bilgileri GitHub'a yazılmayacak.
- `.env` ve özel anahtarlar repoya eklenmeyecek.
- Şifreler güvenli parola hash'i ile saklanacak.
- API girişleri doğrulanacak; dosya yüklemeleri tür ve boyut kontrolünden geçirilecek.
- Yönetici yetkileri sunucu tarafında denetlenecek.
