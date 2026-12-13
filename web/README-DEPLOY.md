# Viondate web dağıtımı ve yönetici erişimi

- PHP 8.1+ (öneri 8.2/8.3), PDO MySQL ve mbstring etkin olmalı.
- cPanel MySQL Databases bölümünden veritabanı ve ayrı DB kullanıcısı oluşturun.
- phpMyAdmin üzerinden `database/schema.sql` dosyasını içe aktarın.
- `app/config/config.example.php` dosyasını sunucuda `app/config/local.php` adıyla kopyalayın; DB bilgilerini girin. `local.php` GitHub'a gönderilmemelidir. İzinleri mümkünse 640 yapın.
- Yönetici hesabı kurulumunu tamamlamadan `web/admin/setup.php` dosyasını kaldırmayın. İlk yönetici oluşturulduktan sonra bu dosya repodan ve sunucudan silinmelidir. Bu dosya artık repoda bulunmuyor; yeni kurulumlarda ilk yönetici hesabı veritabanına güvenli/manuel bir kurulum prosedürüyle eklenmelidir.
- `/admin/login.php` üzerinden giriş yapın.

## Güvenlik ve dağıtım
HTTPS, HttpOnly/SameSite oturum çerezleri, oturum kimliği yenileme, CSRF doğrulaması, PDO prepared statements, parola hash'i, IP ve hesap kimliğine göre başarısız giriş sınırı, denetim kaydı ve yönetim yanıtlarında no-store önbellek politikası uygulanır. Çıkış yalnızca CSRF doğrulamalı POST isteğiyle yapılır.

GitHub Actions dağıtımından önce tüm PHP dosyaları PHP 8.2 ile sözdizimi kontrolünden geçirilir. FTP dağıtımında yalnızca `web/` klasörü gönderilir. Canlıya almadan önce veritabanı ve dosya yedeği alın, staging ortamında giriş/çıkış ve mobil görünümü test edin.

## Henüz tamamlanmayan işler
Kullanıcı ve şikâyet ekranları salt okunur listeleme yapar. Moderasyon aksiyonları, MFA/TOTP ve ayrıntılı yönetici rol/izin yönetimi sonraki geliştirme aşamasıdır.

## Dil yönetimi kurulumu
- İlk kurulumda `database/schema.sql` dil tablolarını da oluşturur.
- Mevcut veritabanında güncelleme yapıyorsanız `database/migrations/20261212_create_languages.sql` dosyasını phpMyAdmin üzerinden bir kez çalıştırın.
- Yönetim panelinde **Sistem → Dil Yönetimi** bölümüne yalnızca `superadmin` rolü erişebilir.
- Bu ekrandan dil kodu/adı/yerel adı eklenir, dil etkin/pasif yapılır ve çeviri anahtarı/metni kaydedilir.
- Mobil/istemci entegrasyonu için `/api/v1/?action=languages` ve `/api/v1/?action=translations&lang=es` GET uçları kullanılabilir. Uçlar yalnızca etkin dilleri ve çevirileri döndürür.
- Yeni dillerin mobil uygulamada otomatik görünmesi için Android istemcisinin bu API uçlarını tüketmesi ve çevirileri önbelleklemesi ayrıca tamamlanmalıdır.

## İngilizce ana çeviri kataloğu
- Admin → Dil Yönetimi → English → **Android İngilizce metinlerini senkronize et** düğmesi, `app/core/translation_catalog.php` içindeki anahtarları İngilizce dil kayıtlarına aktarır.
- Yeni uygulama ekranlarında kullanıcıya görünen metinler için kararlı anahtarlar eklenmelidir. Bu anahtarlar katalog dosyasına da eklenir.
- Diğer bir dili seçtiğinizde İngilizce kaynak metin her satırda gösterilir; altındaki alana hedef dildeki karşılığı yazılır.
- Çeviri yüzdesi, İngilizce katalogdaki anahtar sayısına göre hesaplanır. Boş çeviriler eksik sayılır.
- Android uygulaması API'den indirilen çevirileri anahtar üzerinden ekrana uygular; şu an dinamik API uygulaması karşılama ekranındaki `welcome.*` anahtarlarını kullanır. Yeni ekranların da aynı anahtar sistemine bağlanması gerekir.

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
