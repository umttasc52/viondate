# Viondate web dağıtımı ve yönetici erişimi

- PHP 8.1+ (öneri 8.2/8.3), PDO MySQL ve mbstring etkin olmalı.
- cPanel MySQL Databases bölümünden veritabanı ve ayrı DB kullanıcısı oluşturun.
- Yeni kurulumda phpMyAdmin üzerinden `database/schema.sql` dosyasını içe aktarın. Bu şema `match_queue` tablosunu da oluşturur.
- Mevcut kurulumlarda `schema.sql` dosyasını tekrar çalıştırmak yerine eksik tabloları kontrol edin. `match_queue` yoksa `database/azar-match-setup.sql`, `user_passes` yoksa `database/discovery-setup.sql` dosyasını bir kez çalıştırın. Eşleşme akışı `user_passes` tablosunu kullanır.
- `app/config/config.example.php` dosyasını sunucuda `app/config/local.php` adıyla kopyalayın; DB bilgilerini girin. `local.php` GitHub'a gönderilmemelidir. İzinleri mümkünse 640 yapın.
- Yönetici hesabı kurulumunu tamamlamadan `web/admin/setup.php` dosyasını kaldırmayın. İlk yönetici oluşturulduktan sonra bu dosya repodan ve sunucudan silinmelidir. Bu dosya artık repoda bulunmuyor; yeni kurulumlarda ilk yönetici hesabı veritabanına güvenli/manuel bir kurulum prosedürüyle eklenmelidir.
- `/admin/login.php` üzerinden giriş yapın.

## Güvenlik ve dağıtım
HTTPS, HttpOnly/SameSite oturum çerezleri, oturum kimliği yenileme, CSRF doğrulaması, PDO prepared statements, parola hash'i, IP ve hesap kimliğine göre başarısız giriş sınırı, denetim kaydı ve yönetim yanıtlarında no-store önbellek politikası uygulanır. Çıkış yalnızca CSRF doğrulamalı POST isteğiyle yapılır.

GitHub Actions dağıtımından önce tüm PHP dosyaları PHP 8.2 ile sözdizimi kontrolünden geçirilir. FTP dağıtımında yalnızca `web/` klasörü gönderilir. Canlıya almadan önce veritabanı ve dosya yedeği alın, staging ortamında giriş/çıkış ve mobil görünümü test edin.

## Henüz tamamlanmayan işler
Kullanıcı ve şikâyet ekranları salt okunur listeleme yapar. Moderasyon aksiyonları, MFA/TOTP ve ayrıntılı yönetici rol/izin yönetimi sonraki geliştirme aşamasıdır.

## Eşleşme sistemi

- Mobil istemcinin rastgele eşleşme akışı `match-queue` API action'ını kullanır.
- Eşleşme filtresi iki taraflı uygulanır: her iki kullanıcının cinsiyet tercihi de karşı tarafın profiliyle uyumlu olmalıdır.
- Geçilen eşleşme çifti tekrar önerilmemesi için `user_passes` tablosunda saklanır.
- Eski `match-next` ve `match-action` PHP dosyaları repoda geçmiş kayıt olarak durur ancak API router üzerinden yayımlanmaz. Eski `user_likes` tablosu da mevcut akışta kullanılmaz.

## API kod organizasyonu
- Mobil uygulamanın kullandığı temel adres değişmez: `/api/v1/?action=...`.
- `api/v1/index.php` yalnızca ortak bootstrap, güvenlik başlıkları ve action yönlendirmesini yapar.
- Her işlem `api/v1/routes/` altında kendi PHP dosyasında tutulur. Yeni endpoint eklerken ilgili route dosyasını oluşturup index.php içindeki izinli action listesine ekleyin.
- `routes/.htaccess` route dosyalarının doğrudan URL üzerinden çağrılmasını engeller; dosyalar yalnızca ana router tarafından include edilir.
- Ortak veritabanı bağlantısı ve uygulama yardımcıları `app/core/bootstrap.php` içindedir. E-posta gönderimi `app/core/mailer.php` üzerinden kullanılır.
- Route dosyaları mevcut JSON alanlarını, HTTP metotlarını ve hata kodlarını korur. API adresi ve action adları geriye dönük uyumluluk için değiştirilmez.

## Merkezi hata kaydı
- PHP hata kayıtları tek noktada `error/error_log` dosyasına yazılır. Bu yol `app/core/bootstrap.php` içindeki `error_log` ayarıyla belirlenir.
- `error/` dizini dağıtım paketinde bulunur; `.htaccess` ve web sunucusu kuralları üzerinden internetten erişim engellenir.
- Sunucuda PHP'nin bu dizine yazma izni olmalıdır. cPanel'de gerekirse `error/` dizinine PHP/hesap kullanıcısı için yazma izni verin; dosyayı herkese açık izinlerle açmayın.
- Eski konumlarda oluşmuş `error_log` dosyaları varsa, yeni merkezi kayıt dosyasına geçişten sonra güvenle arşivleyip kaldırabilirsiniz.
