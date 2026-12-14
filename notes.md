# GPT Çalışma Planı

- Viondate üzerinde çalışırken her görevden önce ilgili dosyaların `main` dalındaki güncel hâlini oku; eski notlara veya önceki kod sürümlerine güvenerek değişiklik yapma.
- Android uygulaması için GitHub Actions/CI üzerinden Android build alınması gerekmiyor. Kullanıcı build işlemini CodeAssist üzerinden kendi ortamında yapacak ve oluşan hata mesajlarını GPT'ye iletecek. GPT, iletilen hataları ilgili güncel kaynak kodla karşılaştırarak çözecek.
- Android build hatalarını kullanıcı bildirmeden build başarılı varsayma; yerel/gerçek cihaz doğrulaması yapıldığını iddia etme.
- Son kullanıcı Android uygulaması ve e-posta doğrulama web ekranı yalnızca İngilizcedir. Dil seçici, yerelleştirme kaynakları, dinamik çeviri API'si ve admin dil yönetimi kaldırılmıştır. Admin paneli Türkçe kalır.
- Admin panelinin arayüz dili Türkçe olacak. Admin panelindeki menüler, başlıklar, formlar, durumlar ve hata/bilgi mesajları Türkçe hazırlanacak.
- Android'in hazır sistem ekranlarını veya varsayılan uygulama ekranlarını ürün arayüzü olarak kullanma. Uygulamanın bütün ekranlarını ve kullanıcı arayüzlerini Viondate için kendimiz tasarlayıp uygulayacağız; Android sistem seçicisi/izin penceresi gibi işletim sisteminin zorunlu pencereleri bunun dışındadır.
- Uygulama içi hata/bilgi bildirimleri, onay pencereleri, tarih seçiciler ve çevrimdışı durumlar Android Toast/AlertDialog/DatePickerDialog gibi hazır arayüzlerle gösterilmez; Viondate'e ait özel görsel bileşenler ve ekranlar kullanılır. Android View sistemi yalnızca özel tasarlanmış arayüzleri çizmek/etkileşim sağlamak için altyapıdır.
- Her ekranı tasarlarken tutarlı bir tasarım sistemi, gezinme yapısı, boş/yükleniyor/hata durumları, erişilebilirlik ve farklı ekran boyutlarını dikkate al.
- İstemci, API, backend ve veritabanı değişikliklerini birlikte değerlendir; gerekli endpoint, doğrulama, yetkilendirme ve veri akışını uçtan uca kontrol et.
- Değişiklikleri küçük ve geri alınabilir adımlarla yap; dosya güncellemeden önce güncel içeriği ve SHA değerini al.
- Android build/test sonucu gerektiğinde kullanıcıdan CodeAssist çıktısı olarak istenir. PHP tarafında uygun lint/denetimleri çalıştır; CI sonucunu gerçek cihaz veya canlı sunucu testi olarak sunma.
- Her anlamlı ve kalıcı mimari, sözleşme veya davranış değişikliğinde bu notları güncelle; geçici görev listelerini ve tamamlanma duyurularını ekleme.
- `# Sorunlar

- Canlı alan adı `mobilprof.store`; Viondate uygulaması ve PHP backend `/viondate` alt dizininde yayınlanır. Üretim web kök adresi `https://mobilprof.store/viondate`, API temel adresi `https://mobilprof.store/viondate/api/v1/?action={action}` olarak kullanılmalıdır. Eski test/önceki alan adı bağlantıları kullanıcıya verilmemelidir.
- Hobi SQL tabloları canlı veritabanında oluşturuldu ve `hobbies` tablosuna `slug`, `icon`, `sort_order` sütunları eklendi. Admin sayfası açılıyor ancak hobi listesi boş görünüyor. Öncelikle canlı `hobbies` tablosunda kayıt olup olmadığı kontrol edilmeli; boşsa katalog seed kayıtları eklenmeli. Ardından admin sorgusu ve `?action=hobbies` API yanıtı doğrulanmalı. Canlı sunucu henüz uçtan uca test edilmiş sayılmaz.

---

# Viondate — Proje Devam Notları

Bu dosya, yeni bir sohbette projeyi kaldığı yerden anlayabilmek için kaynak koddan çıkarılmış teknik referanstır. Kodun yerine geçmez: işe başlamadan önce ilgili dosyaların `main` dalındaki güncel hâli kontrol edilir. Canlı sunucu, veritabanı, SMTP ve cihaz durumu yalnızca GitHub kodundan doğrulanamaz.

## 1. Proje yapısı ve çalışma ortamı

- Android istemcisi Java + XML'dir; paket: `com.viondate.app`.
- PHP backend ve admin paneli `web/` altındadır. API giriş noktası `web/api/v1/index.php`, endpoint dosyaları `web/api/v1/routes/` içindedir.
- Veritabanı ana şeması: `web/database/schema.sql`; migration dosyaları `web/database/migrations/` altındadır.
- Android kaynakları `app/src/main/` altındadır. Başlıca Activity'ler:
  - `MainActivity.java`: internet doğrulaması, İngilizce karşılama ve yasal bağlantılar.
  - `OfflineActivity.java`: internet bağlantısı doğrulanmadığında özel çevrimdışı ekranı ve yeniden deneme.
  - `RegisterActivity.java`: kayıt akışı.
  - `LoginActivity.java`: giriş.
  - `HomeActivity.java`: ana ekran ve e-posta doğrulama uyarısı.
  - `ProfileActivity.java`: profil fotoğraf galerisi.
  - `AccountSettingsActivity.java`: parola değiştirme, hesap silme ve oturum kapatma.
  - `AuthSession.java`: mobil oturum/token yardımcıları.
- Yönetim paneli `web/admin/`; ortak PHP altyapısı `web/app/core/` içindedir. `web/app/config/local.php` sunucuya özel gizli yapılandırmadır ve repoda bulunmamalıdır.
- Profil fotoğrafları yalnızca `web/storage/profile-photos/{user_id}/{random}.webp` altında özel olarak saklanır. Eski `web/uploads/` ve `web/api/uploads/` yolları kaldırılmıştır; API eski dosya yolu fallback'i kullanmaz.
- `notes.md` proje hafıza dosyasıdır; `ANDROID-README.md` Android tarafındaki kurulum/bilgi dokümanıdır.

### CI ve dağıtım

- Android build işlemi GitHub Actions üzerinden yürütülmez; kullanıcı CodeAssist üzerinden build alır ve hata çıktılarını GPT'ye iletir.
- `.github/workflows/deploy.yml` PHP denetimi ve FTP dağıtımı yapar; yalnızca `web/` içeriğini yayınlar. Android uygulamasını dağıtmaz.
- CI başarısı gerçek cihaz testi veya canlı servis doğrulaması değildir.
- API temel adresi: `https://mobilprof.store/viondate/api/v1/?action={action}`.

## 2. Android istemcisi

| Ekran | Kaynak | Kodda bulunan davranış |
|---|---|---|
| Karşılama | `MainActivity.java`, `activity_main.xml` | İngilizce arayüz, kayıt/giriş yönlendirmesi, yasal bağlantılar |
| Kayıt | `RegisterActivity.java`, `activity_register.xml` | 5 adım: e-posta, kullanıcı adı, ad-soyad, doğum tarihi, parola/terms |
| Giriş | `LoginActivity.java`, `activity_login.xml` | E-posta/parola girişi |
| Ana sayfa | `HomeActivity.java`, `activity_home.xml` | Oturum kontrolü, kullanıcı karşılama metni, doğrulama banner'ı |
| Profil | `ProfileActivity.java`, `activity_profile.xml` | En fazla 4 fotoğraf; WebP sıkıştırma, yükleme ve silme |
| Hesap ayarları | `AccountSettingsActivity.java`, `activity_account_settings.xml` | Mevcut parolayı doğrulayarak parola değiştirme, hesap silme ve API üzerinden oturum kapatma |
| Alt gezinme | `view_bottom_navigation.xml` | Ana sayfa/profil; beğeni ve mesaj alanları yer tutucu |

Teknik davranışlar ve sınırlar:

- Ağ istekleri Activity sınıflarında `HttpURLConnection` ve ayrı executor'larla yürütülür; ortak bir API istemci katmanı bulunmaz. Login, kayıt kontrolleri ve profil/fotoğraf akışlarında HTTP/ağ hataları kullanıcıya hata bildirimiyle iletilir; bağlantılar `finally` bloklarında kapatılır ve timeout uygulanır.
- Oturum tokenı AES-256-GCM ile şifrelenir; anahtar Android Keystore içinde tutulur. Önceki `viondate_auth/access_token` değeri ilk erişimde şifreli depoya taşınır ve eski düz metin kaydı silinir. Keystore anahtarı kullanılamazsa token güvenli biçimde geçersiz kabul edilir ve yeniden giriş gerekir.
- Kayıt formu beş adımlıdır. Backend onboarding seed'inde `account`, `email_verification`, `photos`, `basic_info`, `identity`, `goals`, `profile`, `lifestyle`, `preferences`, `preview` adımları yer alır; istemci akışı bu modelle aynı değildir.
- Kayıt ekranı bio/fotoğraf/profil ayrıntılarını toplamıyor. Android kayıt isteği bio göndermiyor.
- Profil ekranındaki fotoğraf galerisi API ile çalışır. Profil düzenleme ekranı `me` endpoint'inden kullanıcı adı/ad/soyad/bio alanlarını yükler ve `update-profile` üzerinden günceller; e-posta ve doğum tarihi bu ekrandan değiştirilemez.
- Beğeni/mesaj alanları tamamlanmış işlev değildir. Parola değiştirme, mevcut parolanın doğrulanması ve yeni parolanın iki kez girilmesiyle API üzerinden uygulanır; değişiklikte tüm cihaz oturumları iptal edilir ve kullanıcı yeniden giriş yapar. Parola kurtarma ayrı e-posta kodu akışıdır.
- Uygulama içi bildirimler ve onaylar `ViondateOverlay` ile çizilir. Android kaynak metinleri yalnızca İngilizcedir (`values/strings.xml`); Türkçe `values-tr` kaynakları kaldırılmıştır. Activity kaynaklarında Toast/AlertDialog/DatePickerDialog kullanılmaz. Dosya seçimi `ACTION_OPEN_DOCUMENT` sistem seçicisidir.

## 3. API sözleşmesi

API, REST path yapısı yerine `?action=...` yönlendirmesi kullanır. Router, action değerini GET/POST parametresinden alır ve ilgili route dosyasına yönlendirir. Mobil bearer oturumu ile admin PHP session/cookie oturumu birbirinden ayrıdır.

| Action | HTTP | Kimlik doğrulama | İstek / davranış |
|---|---|---|---|
| `health` | GET | Yok | Servis sağlık bilgisi |
| `legal` | GET | Yok | HTTPS terms/privacy URL'leri |
| `check-email` | POST | Yok | JSON `email`; e-posta varlığını açığa çıkarmamak için genel uygunluk yanıtı |
| `check-username` | POST | Yok | JSON `username`; rate limit ile kullanıcı adı uygunluğunu döndürür |
| `register` | POST | Yok | JSON `username, first_name, last_name, email, password, birth_date, accepted_terms`; hesap oluşturma ve doğrulama e-postası; 202 `registration_received` yanıtı, otomatik oturum açma yok |
| `verify-email` | GET | Link tokenı | Tokenı tüketmeden HTML onay ekranı |
| `verify-email` | POST | Link tokenı | Tokenı tek kullanımlık tüketir ve e-postayı doğrular |
| `resend-verification` | POST | Bearer | Doğrulama bağlantısını yeniden gönderir; yalnızca başarılı SMTP gönderiminden sonra 60 saniye bekleme |
| `login` | POST | Yok | JSON `email, password`; bearer oturumu döndürür |
| `request-password-reset` | POST | Yok | JSON `email`; enumeration-safe yanıt, e-posta varsa 10 dakikalık 6 haneli kod gönderir |
| `update-profile` | POST | Bearer | JSON `username, first_name, last_name, bio`; alan doğrulaması ve kullanıcı adı benzersizliğiyle profil güncelleme |
| `reset-password` | POST | Yok | JSON `email, code, new_password`; kodu tek kullanımlık doğrular, parolayı değiştirir ve mevcut oturumları iptal eder |
| `change-password` | POST | Bearer | JSON `current_password, new_password`; mevcut parolayı doğrular, yeni parolayı hash'ler ve tüm oturumları iptal eder |
| `me` | GET | Bearer | Oturum sahibinin hesap özetini döndürür |
| `logout` | POST | Bearer başlığı | Oturumu iptal eder |
| `delete-account` | POST | Bearer | JSON `password`; parolayı yeniden doğrulayarak hesabı siler |
| `profile-photos` | GET | Bearer | Salt-okunur fotoğraf listesini ve yetkili `profile-photo` URL'lerini döndürür |
| `profile-photo` | GET | Bearer | Fotoğraf sahibinin oturumuyla özel fotoğraf baytlarını sunar |
| `upload-profile-photo` | POST multipart | Bearer | `slot=1..4`, JPEG/PNG/WebP `photo`; sunucuda GD ile WebP yeniden kodlama, metadata temizleme ve 12/saat/IP rate limit |
| `delete-profile-photo` | POST | Bearer | JSON `slot=1..4`; en az iki fotoğraf kuralı |

API davranışı:

- JSON yanıtların genel hata biçimi HTTP durum koduyla birlikte `ok=false` ve `error` alanıdır. E-posta doğrulama GET ekranı HTML döndürür.
- Bearer token 32 rastgele byte (64 hex karakter) olarak üretilir; veritabanında SHA-256 özeti saklanır. Login oturumu 30 gün geçerlidir.
- E-posta doğrulama tokenı 32 rastgele byte, tek kullanımlık ve 24 saat geçerlidir; DB'de SHA-256 özeti tutulur. `sent_at` yalnızca başarılı SMTP gönderiminden sonra yazılır; GET tokenı tüketmez, POST onayı tüketir. Başarılı yeniden gönderimde önceki kullanılmamış tokenlar geçersiz kılınır; başarısız gönderimde bekleyen token silinir ve cooldown başlamaz.
- Kayıt endpoint'i, yeni hesap oluşturulması ve e-posta/kullanıcı adı çakışması durumlarında aynı HTTP 202 `registration_received` yanıtını verir; e-posta varlığını yanıt üzerinden açığa çıkarmaz. Android e-posta kontrolünde genel yanıt kullanır; kullanıcı adı adımında rate-limited `check-username` endpoint'iyle çakışmayı bildirir. Ad ve soyad benzersiz alan değildir. Yeni kullanıcı doğrulama e-postasından sonra giriş yapar.
- API bootstrap PDO, ortak mailer ve güvenlik başlıklarını yükler. SQL sorgularında prepared statement kullanımı esastır.
- Mobil login, register ve check-email limitleri `api_request_attempts` tablosunda endpoint bazında tutulur; admin giriş denemelerinden ayrıdır. Mobil login yalnızca başarısız denemeleri kaydeder. Eski API rate-limit kayıtları 30 günden sonra, API trafiğinde günde en fazla bir kez çalışan kilitli ve 5.000 satırlık batch temizliğiyle silinir. Ek olarak `web/cron/cleanup-api-rate-limits.php` CLI bakım betiği aynı saklama politikasını uygular. Admin `login_attempts` tablosu bu temizliğin kapsamına dahil değildir.
- Cursor pagination, merkezi OpenAPI tanımı ve otomatik endpoint test paketi bulunmuyor.
- Parola kurtarma API'si 6 haneli kodu 10 dakika geçerli tutar, kullanıcı başına en fazla 5 kod denemesine izin verir, IP/e-posta bazında hız sınırı uygular ve başarılı sıfırlamada tüm mevcut oturumları iptal eder. Yanıt, e-posta hesabının varlığını açığa çıkarmaz. Android tarafında yeni parola iki ayrı girişte istenir; eşleşme kontrolü başarılı olmadan API'ye gönderilmez.
- Profil düzenleme API'si username, first_name, last_name ve bio alanlarını doğrular; kullanıcı adı çakışmalarını 409 ile bildirir ve hız sınırı uygular.
- Kaynak kodda onboarding devam ettirme, keşfet, like/pass, eşleşme, engelleme, sohbet/mesaj, bildirim, premium ve mobil şikâyet gönderme endpoint'leri bulunmuyor. Admin şikâyet listeleme ekranı mobil şikâyet API'si anlamına gelmez.

## 4. Veritabanı ve dosya saklama

### Ana şema tabloları

`web/database/schema.sql` içindeki tablolar:

| Tablo | Amaç / önemli ilişki |
|---|---|
| `app_settings` | Sistem ayarları; `setting_key` UNIQUE |
| `admin_users` | Admin hesapları; username/email UNIQUE, role, password_hash |
| `login_attempts` | IP/kimlik hash'i, başarı bilgisi ve deneme zamanı |
| `audit_logs` | Admin işlem kayıtları; admin FK |
| `users` | Mobil hesaplar; username/email UNIQUE |
| `user_sessions` | Bearer token hash'i, expiry/revoke; users FK CASCADE |
| `reports` | Şikâyet kayıtları; kullanıcı alanlarında FK yok |
| `matches` | Eşleşme kayıtları; kullanıcı FK ve çift UNIQUE yok |
| | `user_profiles` | Kullanıcı profil bilgileri; users FK CASCADE |
| `user_onboarding`, `user_onboarding_steps` | Kayıt ilerlemesi ve adım durumları |
| `email_verifications` | E-posta doğrulama token hash'leri, başarılı gönderim zamanı (`sent_at`); users FK CASCADE |
| `password_resets` | Süreli parola kurtarma kod hash'leri, deneme sayısı ve tüketim durumu; users FK CASCADE |
| `user_consents` | Terms/privacy onay kayıtları; users FK CASCADE |
| `user_photos` | Fotoğraf slotu (1–4) ve dosya metaverisi; users FK CASCADE |

Veritabanı için tek kaynak `web/database/schema.sql` dosyasıdır. Ayrı migration klasörü ve migration dosyaları kullanılmaz; veritabanı şeması değişiklikleri bu ana SQL şemasına işlenir. Canlı veritabanının şemayla aynı durumda olduğu ayrıca doğrulanmalıdır.

Veri ve dosya notları:

- Mobil ürün kuralı kullanıcı başına en fazla dört fotoğraf slotudur (1–4); veritabanı CHECK kısıtı ve API bu aralığı zorunlu tutar. API listelemesi ve kapasite/silme sayımları yalnızca 1–4 slotlarını kapsar. Eski 5./6. slot kayıtları GET isteğinde silinmez; 1–4 CHECK migration'ı bu kayıtlar varsa başarısız olur ve hiçbir fotoğrafı silmez.
- Yeni fotoğraflar rastgele dosya anahtarıyla `web/storage/profile-photos/{user_id}/` altında saklanır; DB'de `storage_key` tutulur. `public_url` eski kayıtlar için geçiş alanı olarak korunur; yeni kayıtlarda boş bırakılır.
- Yeni upload JPEG/PNG/WebP kabul eder; GD ile yeniden açılıp WebP olarak yeniden kodlanır, 2400 px uzun kenara ölçeklenir ve kaynak metadata/EXIF taşınmaz. 8 MB kaynak, 5 MB işlenmiş dosya, 20 MP ve 6000 px sınırları vardır. Sunucuda GD/WebP desteği zorunludur.
- Yeni fotoğraf dosyaları `web/.htaccess` ve `web/storage/.htaccess` ile doğrudan HTTP erişimine kapalıdır. Tek fotoğraf depolama yolu `web/storage/profile-photos/` olup eski upload klasörleri kaldırılmıştır.
- `profile-photos` GET salt-okunurdur. `profile-photo` endpoint'i Bearer oturumunu ve fotoğraf sahipliğini doğrulamadan dosya sunmaz; yanıtlar önbelleğe alınmaz.
- Upload ve delete işlemleri kullanıcı satırını `FOR UPDATE` ile kilitler; dört fotoğraf ve slot benzersizliği sunucu tarafında korunur. Upload 12/saat/IP rate limit uygular. Android tek iş parçacıklı ağ kuyruğu ve işlem kilidi kullanır.
- Android fotoğraf listesi hatasında özel retry bildirimi gösterir. Canlı sunucuda GD/WebP desteği, `.htaccess` etkisi, migration ve cihaz davranışı ayrıca doğrulanmalıdır.
- Hesap silme DB'deki ilişkili kayıtları transaction içinde temizler; kullanıcının tek özel fotoğraf klasörünü transaction sırasında geçici alana taşıyıp commit sonrası fiziksel olarak siler.
- `user_likes`, `user_blocks`, `user_matches`, `conversations`, `messages`, `notifications`, `moderation_actions`, `user_preferences`, `user_locations` ve premium tabloları ana şemada bulunmaz; beğeni/eşleşme veritabanı hazırlığı da şimdilik duraklatılmıştır.

## 5. Güvenlik ve operasyon

Kodda görülen kontroller:

- Mobil parolalar `password_hash` ile saklanır; admin girişinde `password_verify` ve session ID yenileme kullanılır.
- Admin cookie HttpOnly ve SameSite=Strict; HTTPS algılandığında Secure işaretlenir. Admin formlarında CSRF kontrolü ve sayfalarda rol kontrolü bulunur.
- PDO exception modu ve emulated prepares kapalıdır.
- API'de no-store/nosniff başlıkları; web tarafında HTTPS yönlendirmesi, dizin listeleme ve hassas dosya erişimi engelleri bulunur.
- Merkezi PHP hata kaydı `web/error/error_log` altındadır; HTTP erişimi engellenir.
- Fotoğraf yüklemesi bearer oturumu ister; dosya boyutu ve görüntü boyutları kontrol edilir, upload dizininde PHP çalıştırma engellenir.
- Hesap silme ve parola değiştirme mevcut parolayı yeniden doğrular. Parola değişikliği tüm aktif oturumları iptal eder.

Kaynak kodda görülen güvenlik/operasyon sınırları:

- Admin MFA yoktur; rol kontrolü sabit rol adlarına dayanır.
- `check-email` kayıtlı e-posta durumunu açığa çıkarır. Rate limit uygulamaları merkezi ve atomik değildir; login deneme sayımı başarılı denemeleri de kapsayabilir.
- Kayıt akışı kullanıcı/profil/onboarding ve doğrulama tokenını transaction içinde kaydeder; transaction commit edildikten sonra SMTP gönderir. Gönderim başarısızsa hesap/token korunur ve kullanıcı giriş yaparak doğrulama bağlantısını yeniden isteyebilir.
- SMTP kodu mevcuttur; gerçek SMTP yapılandırması ve teslimat durumu repodan doğrulanamaz.
- Fotoğraf URL'leri herkese açıktır; upload rate limit, sunucu tarafı görsel yeniden kodlama, EXIF temizleme ve içerik moderasyonu yoktur.
- Android bearer tokenı Android Keystore anahtarıyla AES-GCM şifreli SharedPreferences içinde saklanır; refresh-token rotasyonu ve cihaz oturum yönetimi yoktur.
- Log rotasyonu, saklama politikası ve disk kotası uyarıları kodda tanımlı değildir.
- Deploy workflow FTP kullanır; sunucudaki gerçek protokol/izinler dış ortam kontrolü gerektirir.
- Terms/privacy consent kayıtları oluşturulur; uygulama arayüzünde ayrı gizlilik metni ve sürümünün sunulması sınırlıdır.
- API 18+ yaş kontrolü yapar; tarih/saat sınırları istemci-sunucu arasında ayrıca test gerektirir.
- Canlı DB migration durumu, SMTP teslimatı, cPanel dosya izinleri ve gerçek cihaz davranışı kaynak koddan çıkarılamaz.

Bu bölüm kaynak kod incelemesidir; canlı penetrasyon testi veya sunucu denetimi değildir.

## 6. Hobi kataloğu ve profil seçimleri

- Hobiler `hobbies` tablosunda yönetilir; katalog yalnızca admin panelindeki süper yöneticiler tarafından `web/admin/hobbies.php` ekranından eklenir ve aktif/pasif yapılır.
- Kullanıcı seçimleri `user_hobbies` tablosunda user/hobby ilişkisi olarak tutulur. Hobi kaydı silinmez; pasife almak yeni seçimlerden kaldırır ve mevcut kullanıcı ilişki kayıtlarını korur.
- Hobi seçenekleri My Profile ekranında, Photos bölümünün hemen altında açılır/kapanır “Hobbies & Interests” alanında gösterilir ve burada seçilir. Kullanıcı My Profile ekranında en az 2, en fazla 5 hobi seçer; seçimler Save interests düğmesiyle kaydedilir. Edit Profile ekranında hobi alanı bulunmaz.
- Mobil API `?action=hobbies` GET ile aktif katalog ve oturum varsa kullanıcının seçili ID listesini döndürür; POST Bearer oturumuyla 2–5 aktif hobi ID'sini kaydeder; sınır API tarafında da doğrulanır.
- Veritabanı tabloları `web/database/schema.sql` içinde tanımlıdır; canlı veritabanına ayrıca uygulanmaları gerekir.

## 7. Cinsel yönelim alanı

- Edit Profile menüsünde Sexual Orientation alanı bulunur: Heterosexual, Gay, Lesbian, Bisexual, Pansexual, Asexual, Queer, Questioning, Prefer not to say.
- Seçim `user_profiles.sexual_orientation` alanına kaydedilir ve My Profile kartında herkese açık gösterilir (Prefer not to say seçilirse değer gizlenir).

## 8. Cinsiyet seçimi

- Edit Profile açılır menüsünde Gender alanı bulunur: Male, Female, Both, Non-binary, Other, Prefer not to say.
- Seçim `user_profiles.gender` alanına kaydedilir; `me` endpoint'i cinsiyeti döndürür.

## 9. Ülke ve şehir seçimi

- My Profile ekranındaki ayrı Edit Profile butonu kaldırılmıştır. Profil düzenleme formu, Photos, Hobbies ve Location bölümleriyle birlikte tek bir açılır/kapanır Edit Profile alanının içindedir; alan varsayılan olarak kapalıdır.
- Ülke ve şehir listeleri CountriesNow açık veri API'sinden alınır; ülke seçilince o ülkenin şehirleri getirilir. Liste arama destekler; ülke/şehir seçimi `user_profiles.country_code`, `country_name`, `city_name` alanlarına kaydedilir.
- Konum API action'ı `profile-location` Bearer oturumuyla kayıt yapar; `me` endpoint'i seçili konumu döndürür. CountriesNow servisinin erişilebilirliği dış bağımlılıktır.

## 10. Ana sayfa eşleşme filtreleri

- Ana sayfanın üst bölümünde profil kısayolunun yanında Match filters kısayolu bulunur; özel `MatchFilterActivity` ekranını açar.
- Kullanıcı arama tercihini Women, Men veya Everyone olarak seçebilir ve şehir adını girebilir.
- Seçimler `viondate_match_filters` adlı Android SharedPreferences alanında `gender` (`female`, `male`, `any`) ve `city` anahtarlarıyla yerel cihazda saklanır.
- Bu tercihler henüz backend/API veya eşleşme arama akışına bağlı değildir. Gerçek keşif/eşleşme sistemi ayrıca geliştirilmelidir.

## 11. Kod değişikliği ve doğrulama ilkeleri

- Her işe başlamadan önce ilgili Java/XML/PHP/SQL dosyaları, çağırdıkları endpoint'ler ve DB şeması birlikte incelenir. Bu notlar eski olabileceğinden güncel `main` kaynakları esas alınır.
- Bir davranışın varlığı yalnızca buton/ekran görünümünden çıkarılmaz; istemci, API ve DB akışı birlikte izlenir.
- API değişikliğinde action, HTTP metodu, auth, istek/yanıt biçimi, hata kodları ve Android çağrısı birlikte ele alınır.
- Android değişikliğinde XML ID'leri, Java referansları, manifest, SDK ayarları ve yalnızca İngilizce `values/strings.xml` kaynağı kontrol edilir.
- Veritabanı yapısının tek kaynak dosyası `web/database/schema.sql`'dir; ayrı migration dosyaları tutulmaz. SQL değişiklikleri bu şemada birleştirilir. Canlı DB işlemi öncesi yedek ve açık onay gerekir.
- Ağ isteklerinde timeout, hata yanıtı, bağlantı kapatma, çift dokunma, tekrar deneme ve Activity yaşam döngüsü değerlendirilir.
- Parola, ham token, SMTP sırrı veya kullanıcıya ait özel veri loga/repoya yazılmaz.
- Dosya güncellemesinden önce güncel içerik ve SHA alınır. Değişiklikler küçük ve geri alınabilir commit'lere ayrılır.
- Android build ve cihaz testleri kullanıcı tarafından CodeAssist ortamında yapılır; kullanıcı hata çıktılarını GPT'ye iletir. PHP lint/denetimleri uygun olduğunda kontrol edilir; CI başarısı gerçek cihaz/canlı sunucu testinin yerine geçmez.
- Her anlamlı kod değişikliğinden sonra bu dosyada yalnız kalıcı mimari, sözleşme veya davranış değişikliği güncellenir. Geçici görev listeleri ve tamamlanma duyuruları burada tutulmaz.


## Ana sayfa cinsiyet filtresi

- Eşleşme tercihi ana sayfada yuvarlak profil görselinin altında Filters düğmesiyle açılan küçük çerçeveli menüde gösterilir: Women, Men, Everyone. Menü seçimden sonra kapanır.
- Seçim `viondate_match_filters` SharedPreferences alanında `gender` anahtarıyla cihazda saklanır; şehir filtresi kaldırılmıştır.
- Filtre tercihi henüz backend/eşleşme arama akışına bağlı değildir; gerçek keşfet sistemi eklendiğinde API tarafına aktarılmalıdır.

## Eşleşme sonrası sesli ve görüntülü görüşme akışı

Eşleşme bulunduğunda kullanıcı 30 saniyelik sesli görüşme ekranına alınır. Arayüz WhatsApp benzeri bir arama tasarımında olur; karşı tarafın profil bilgileri, görüşme durumu ve geri sayım sayacı gösterilir.

### Sesli görüşme aşaması

- Görüşme ekranı açıldığı anda 30 saniyelik geri sayım başlar.
- İlk 7 saniye boyunca **Geç** ve **X** kontrolleri pasif olur.
- 7. saniyeden itibaren **Geç** ve **X** kontrolleri aktifleşir.
- **Geç:** Mevcut eşleşmeyi/görüşmeyi sonlandırır ve yeni eşleşme arama akışını başlatır. Görüntülü görüşmeye geçiş yapmaz.
- **X:** Eşleşme/görüşme akışını iptal eder ve kullanıcıyı ana ekrana döndürür.
- Kullanıcı herhangi bir kontrolü kullanmazsa 30 saniye dolduğunda aynı eşleşme üzerinden otomatik olarak görüntülü görüşmeye geçilir.

### Görüntülü görüşme aşaması

- 30 saniye sonunda görüntülü görüşme otomatik başlar; ek onay istenmez.
- Karşı tarafın görüntüsü ana alanı kaplar, kullanıcının kamera görüntüsü küçük önizleme olarak gösterilir.
- Mikrofonu aç/kapat, kamerayı aç/kapat ve görüşmeyi bitir kontrolleri bulunur.
- Görüşmeyi bitir çağrıyı sonlandırır ve kullanıcıyı ana ekrana döndürür.

### Uygulama ve altyapı notları

- Sayaç ekran yeniden oluşturulduğunda sıfırlanmamalı; kalan süre güvenilir biçimde korunmalıdır.
- Geç, X, zaman aşımı ve görüşmeyi bitir işlemleri tek seferlik ve çakışmaya dayanıklı olmalıdır.
- Gerçek sesli/görüntülü iletişim için Agora bağlantısı, geçerli App ID ve backend tarafından üretilen güvenli kanal tokenı gerekir. Mevcut Agora App ID yer tutucudur; eşleşme, kanal ve token backend akışları henüz hazır değildir.
- Tasarım/ekran akışı tamamlanmış olsa bile gerçek kullanıcılar arası çağrı, eşleşme ve çağrı altyapısı tamamlanmadan çalışıyor kabul edilmemelidir.

## Agora RTC token altyapısı

- Android Gradle bağımlılığı `io.agora.rtc:full-sdk:4.7.0` ve Agora Maven deposu zaten yapılandırılmıştır.
- PHP backend, Agora AccessToken2 kullanır. Resmî Agora PHP token builder kaynakları `web/app/lib/agora/` altında tutulur.
- `POST ?action=agora-token` Bearer oturumu ister ve yalnızca `matches` tablosunda `status='active'` olan, isteği yapan kullanıcının taraf olduğu bir eşleşme için token üretir.
- Kanal adı backend tarafından `viondate_match_{match_id}` olarak belirlenir; Android kanal adını veya UID'yi kendisi seçmez. RTC UID mevcut kullanıcı ID'sidir ve 32-bit signed aralığı aşarsa token verilmez.
- RTC token 30 dakika geçerlidir. App ID token endpoint yanıtıyla Android'e iletilir; App Certificate hiçbir zaman Android'e gönderilmez.
- Sunucuya özel `web/app/config/local.php` dosyasındaki dönen yapılandırma dizisine şu alanlar eklenmelidir: `'agora' => ['app_id' => 'AGORA_APP_ID', 'app_certificate' => 'AGORA_APP_CERTIFICATE']`. Gerçek değerler yalnızca sunucuda tutulur; repoya eklenmez.
- Android `AgoraCallLauncher.startForMatch(activity, matchId, videoEnabled)` metodu ile token alıp `AgoraCallActivity` ekranını açabilir. Bu launcher henüz bir eşleşme ekranına bağlanmamıştır.
- Mevcut `matches` tablosu dışında eşleşme oluşturma/arama API'si ve çağrı yaşam döngüsü endpoint'leri bulunmamaktadır. Bu nedenle iki kullanıcı arasında uçtan uca çağrı henüz çalışır kabul edilmez; önce gerçek eşleşme akışı ve ardından 30 saniyelik sesli görüşmeden görüntülü görüşmeye geçiş tamamlanmalıdır.
- App ID Android kaynak koduna sabit yazılmaz; token endpoint yanıtından alınır. App Certificate yalnızca PHP sunucu yapılandırmasında saklanır.


## Keşfet ve karşılıklı eşleşme altyapısı

- Ana ekrandaki merkez profil görseli artık MatchActivity ekranını açar ve yerel Women/Men/Everyone filtresini aktarır.
- match-next Bearer oturumlu GET endpoint'i; e-posta doğrulanmış, aktif, 18+, en az iki fotoğrafı ve iki aktif hobisi olan profiller arasından daha önce geçilmemiş/beğenilmemiş ve aktif eşleşmesi olmayan bir aday döndürür. Kendi profilinin de ad, soyad, biyografi, cinsiyet, doğum tarihi, şehir, en az iki fotoğraf ve en az iki hobi şartlarını sağlaması gerekir.
- match-action Bearer oturumlu POST endpoint'i user_id ve decision=like|pass kabul eder. Beğeniler user_likes, geçilen profiller user_passes tablolarında tutulur. Karşılıklı beğeni matches tablosunda active kayıt oluşturur ve Android ekranda eşleşme bildirimi gösterir.
- Yeni tablolar web/database/schema.sql içine eklendi: user_likes, user_passes. Mevcut canlı veritabanına otomatik uygulanmaz; canlı DB'de bu iki CREATE TABLE bölümü ayrıca çalıştırılmalıdır.
- Keşfet kartı şimdilik profil fotoğrafı göstermeden ad, yaş, şehir, biyografi ve hobi adlarını gösterir. Mevcut profil fotoğrafı endpoint'i yalnızca fotoğraf sahibinin oturumuna izin verdiğinden başka kullanıcının fotoğrafını istemciye açmaz.
- Eşleşme kaydı oluştuğunda Android, var olan Agora token endpoint'i üzerinden sesli görüşme başlatmayı teklif eder. Çağrı yaşam döngüsü (Geç/X, 30 saniye sonra otomatik video) ve canlı DB kurulumu ayrıca tamamlanıp test edilmelidir.
- Canlı veritabanına SQL uygulanmadan veya Android CodeAssist build'i alınmadan sistem uçtan uca çalışır kabul edilmez.
