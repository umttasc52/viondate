# Viondate — Uygulama Sistemi ve Yol Haritası

> Bu dosya projenin ana ürün/teknik planıdır. Planlanan özellikler kodlanıp test edilmeden tamamlanmış sayılmaz. Her aşama sonunda durum burada güncellenir.

## 1. Ürün vizyonu
Viondate; kullanıcıların profil oluşturduğu, ilgi alanlarına göre kişileri keşfettiği, karşılıklı beğeniyle eşleştiği ve eşleşme sonrasında mesajlaştığı mobil öncelikli tanışma uygulamasıdır.

Temel ilkeler: güvenlik ve gizlilik, açık rıza, sade mobil deneyim, sahte hesap/taciz/spam önlemleri, veri minimizasyonu ve kritik yönetici işlemlerinin kayıt altına alınması.

## 2. Teknoloji ve mimari
- Backend: PHP 8.1+ (tercihen 8.2/8.3), PDO.
- Veritabanı: MariaDB/MySQL, InnoDB, utf8mb4.
- Sunucu: cPanel/Apache, HTTPS.
- Dağıtım: GitHub Actions FTP; yalnızca `web/` klasörü gönderilir.
- Saat dilimi: Europe/Istanbul.
- İstemci: önce responsive web; API üzerinden ileride Android istemcisi.
- DB sorguları prepared statements ile; JSON API sürümlü (/api/v1).
- Gerçek şifre/anahtarlar repoya girmez; sunucu config'i ve GitHub Secrets kullanılır.

## 3. Repo yapısı
```
.github/workflows/deploy.yml
web/
  .htaccess
  index.php
  admin/                 # yönetim paneli
  api/v1/                # sürümlenmiş JSON API
  app/config/            # config.example.php; sunucuda local.php
  app/core/              # bootstrap, auth, layout
  assets/                # CSS, JS, görseller
  database/schema.sql
  storage/               # log/yükleme gibi web dışı tutulması gereken veriler
  README-DEPLOY.md
notes.md
```
`web/app/config/local.php` sunucuda oluşturulur, GitHub'a gönderilmez.

## 4. Mevcut durum (başlangıç iskeleti)
Hazır:
- PDO bootstrap ve yerel config yaklaşımı.
- Yönetici oturumu, CSRF doğrulaması, parola hash altyapısı.
- Tek seferlik ilk yönetici kurulumu; veritabanı kilidi ve kendini silme denemesi.
- Giriş denemesi sınırı ve audit log altyapısı.
- Admin ekran iskeleti: Genel Bakış, Kullanıcılar, Şikâyetler, Ayarlar.
- API'de yalnızca health kontrolü.
- İlk şema: admin_users, app_settings, login_attempts, audit_logs, users, reports, matches.
- FTP workflow; `dangerous-clean-slate: false`.

Henüz hazır olmayanlar:
- Üye kayıt/giriş, e-posta doğrulama, parola sıfırlama.
- Profil, fotoğraf yükleme/moderasyonu.
- Keşfet, beğeni, eşleşme, sohbet ve bildirim.
- Engelleme, şikâyet işleme ve yaptırım aksiyonları.
- MFA/TOTP, tam rol/izin yönetimi.
- API'nin gerçek kullanıcı işlevleri, otomatik testler, yedekleme/izleme.
- Gizlilik metinleri, veri indirme ve hesap silme akışları.

**Uyarı:** Şu anki repo tam bir tanışma uygulaması değil, başlangıç temelidir. Bu özellikler tamamlanıp test edilmeden gerçek kullanıcılara açılmaz.

## 5. Kullanıcı uygulaması modülleri

### 5.1 Üyelik ve güvenli hesap
1. E-posta ve parola ile kayıt.
2. E-posta doğrulanana kadar kısıtlı hesap.
3. Giriş/çıkış, oturum yenileme, parola sıfırlama.
4. Rate limit ve hesap varlığını açığa çıkarmayan hata mesajları.
5. Hesabı dondurma ve kalıcı silme talebi.

### 5.2 Profil
- Kullanıcı adı, görünen ad, doğum tarihi/yaş, biyografi, ilgi alanları.
- Fotoğraf yükleme: MIME/boyut doğrulama, güvenli yeniden kodlama, rastgele dosya adı, moderasyon.
- Doğum tarihi ve kesin konum herkese açık gösterilmez.
- Profil alanları için görünürlük tercihleri.
- Engelleme ve görünmez olma ayarları.

### 5.3 Keşfet ve eşleşme
- Yalnızca aktif, görünürlüğü açık ve uygun profiller listelenir.
- Beğeni tekrarlı kayıt üretmez; işlem idempotent olur.
- Eşleşme yalnızca karşılıklı beğeniyle oluşur.
- Engellenen kişiler birbirini keşfedemez.
- Konum filtreleri yaklaşık konum kullanır; kesin koordinat paylaşılmaz.
- İlk öneri algoritması basit ve açıklanabilir kurallarla başlar.

### 5.4 Mesajlaşma
- Yalnızca eşleşmiş ve engellenmemiş kişiler sohbet edebilir.
- Mesaj gönderme/alma, sayfalama, sohbeti kapatma ve engelleme.
- Spam/taciz bildirimi.
- İlk sürümde güvenilir polling; ihtiyaç oluşursa WebSocket/managed realtime değerlendirilir.

### 5.5 Bildirimler
- Uygulama içi eşleşme, mesaj ve güvenlik bildirimleri.
- E-posta/push bildirimleri kullanıcı tercihine bağlı.
- Kilit ekranında hassas mesaj içeriği gösterilmez.

## 6. Yönetim paneli

Mevcut:
- Genel Bakış: kullanıcı, açık şikâyet, eşleşme ve admin sayıları.
- Kullanıcılar: son 100 kullanıcı listesi.
- Şikâyetler: son 100 şikâyet listesi.
- Ayarlar: salt okunur liste.

Geliştirilecek:
- Kullanıcı arama, filtreleme ve detay.
- Uyarı, geçici askıya alma, kapatma, itiraz inceleme.
- Şikâyet durum güncelleme, not ve karar geçmişi.
- Profil/fotoğraf moderasyonu.
- Admin hesapları, rol/izin matrisi ve MFA.
- Audit log arama/dışa aktarma.
- Ayarları güvenli güncelleme ve kritik işlemde gerekçe/ikinci onay.

Hedef roller:
- `superadmin`: tüm yönetim ve sistem ayarları.
- `moderator`: profil, içerik ve şikâyet moderasyonu.
- `support`: destek ve sınırlı kullanıcı bilgileri.
Yetki kontrolü her istekte sunucuda yapılır; yalnızca menü gizlemek güvenlik değildir.

## 7. API tasarımı
- Tüm uçlar `/api/v1/` altında sürümlenir.
- Tutarlı JSON başarı/hata şeması ve doğru HTTP kodları.
- Auth, CSRF (cookie oturumu varsa), rate limit ve rol kontrolleri.
- Cursor tabanlı sayfalama; sınırsız listeleme yok.
- Tarihler UTC saklanır, Europe/Istanbul gösterilir.
- Hassas alanlar API yanıtına girmez.
- OpenAPI dokümantasyonu tutulur.

Planlanan gruplar:
| Grup | Örnek uçlar | İşlev |
|---|---|---|
| Auth | `/auth/register`, `/auth/login`, `/auth/logout`, `/auth/verify-email`, `/auth/forgot-password` | Hesap |
| Me | `/me`, `/me/profile`, `/me/preferences` | Kendi profilim |
| Profiles | `/profiles/{id}` | Profil görüntüleme |
| Discovery | `/discover` | Keşfet |
| Likes | `/likes` | Beğeni |
| Matches | `/matches` | Eşleşme |
| Chat | `/conversations`, `/conversations/{id}/messages` | Mesajlaşma |
| Blocks | `/blocks` | Engelleme |
| Reports | `/reports` | Şikâyet |
| Uploads | `/uploads/photos` | Fotoğraf |
| Notifications | `/notifications` | Bildirim |
| Health | `/health` | Servis kontrolü |

Bu uçlar yol haritasıdır; yalnızca kodlanıp test edilenler kullanılabilir kabul edilir.

## 8. Veritabanı planı
Mevcut tablolar: `admin_users`, `app_settings`, `login_attempts`, `audit_logs`, `users`, `reports`, `matches`.

İhtiyaç oldukça migration ile eklenecek tablolar:
- `user_profiles`, `user_photos`, `user_preferences`
- `email_verifications`, `password_resets`
- `likes`, `blocks`
- `conversations`, `conversation_members`, `messages`
- `notifications`, `moderation_actions`, `support_tickets`
- `user_consents`, `data_deletion_requests`

Şema kuralları: InnoDB/utf8mb4, foreign key, gerekli indeksler, UNIQUE kısıtları, açık silme/anonimleştirme davranışı. Şema değişiklikleri numaralı migration dosyalarıyla yapılır; mevcut veri gelişigüzel silinmez.

## 9. Güvenlik ve gizlilik kontrol listesi
- [ ] HTTPS, güvenli cookie ve doğru proxy yapılandırması.
- [ ] Güçlü parola hash'i; parola/token loglanmaz.
- [ ] CSRF, XSS çıktı kaçışlama, SQL injection önlemleri.
- [ ] Login/kayıt/mesaj/beğeni/upload için ayrı rate limit.
- [ ] Tek kullanımlık, süreli ve hashli doğrulama/sıfırlama tokenları.
- [ ] Oturum sabitleme önlemi; girişte ve rol değişiminde session ID yenileme.
- [ ] Fotoğraf doğrulama, yeniden kodlama ve çalıştırılamaz depolama.
- [ ] Config, SQL, log ve yedekler web'den erişilemez.
- [ ] Admin MFA ve kritik işlem audit logları.
- [ ] Engelleme, şikâyet ve moderasyon süreci.
- [ ] Veri minimizasyonu, saklama süresi, erişim/silme prosedürü.
- [ ] Şifreli yedek ve geri yükleme testi.
- [ ] Güvenlik başlıkları, bağımlılık güncellemeleri, zafiyet kontrolü.
- [ ] KVKK ve uygulanabilir diğer veri koruma yükümlülükleri için hukuki inceleme.

## 10. Tasarım ve deneyim
- Mobil öncelikli responsive arayüz, tutarlı Viondate marka dili.
- Kayıt/onboarding; alt navigasyon: Keşfet, Beğeniler/Eşleşmeler, Mesajlar, Profil.
- Profil kartları, okunabilir tipografi ve erişilebilir butonlar.
- Yükleniyor, boş, hata ve çevrimdışı durumları.
- İstemci ve sunucu tarafında form doğrulama.
- Erişilebilir kontrast, klavye ve ekran okuyucu desteği.
- Görsel optimizasyonu ve lazy loading.

## 11. Aşamalar ve yapılacak işler

### Aşama 0 — Kurulum/dağıtım
- [x] Repo ve web dizini başlangıç yapısı.
- [x] DB şeması başlangıcı ve local config yaklaşımı.
- [x] İlk yönetici kurulum/giriş iskeleti.
- [x] FTP deploy workflow başlangıcı.
- [ ] Canlı PHP/PDO/HTTPS/dosya izinlerini doğrula.
- [ ] İlk admin kurulduktan sonra `web/admin/setup.php` dosyasını main dalından sil.
- [ ] Workflow başarılı mı ve doğru dizine mi gönderiyor doğrula.
- [ ] Kurulum sonrası yedek al.

### Aşama 1 — Admin panelini tamamla
- [ ] Admin giriş/çıkış ve oturum testleri.
- [ ] MFA, rol/izin sistemi, admin yönetimi.
- [ ] Kullanıcı detayları ve moderasyon aksiyonları.
- [ ] Şikâyet iş akışı ve audit log ekranı.
- [ ] Ayarları güvenli güncelleme.
- [ ] Mobil admin testleri.

### Aşama 2 — Üyelik
- [ ] Kayıt, doğrulama, giriş/çıkış.
- [ ] Parola sıfırlama/kurtarma.
- [ ] Profil oluşturma/düzenleme.
- [ ] Hesap dondurma/silme.
- [ ] API ve otomatik testler.

### Aşama 3 — Profil/keşfet
- [ ] Fotoğraf yükleme ve moderasyon.
- [ ] İlgi alanları ve tercihleri.
- [ ] Keşfet, filtreler, yaklaşık konum.
- [ ] Beğeni ve karşılıklı eşleşme.
- [ ] Engelleme/görünürlük kuralları.

### Aşama 4 — Mesaj/bildirim
- [ ] Eşleşme sonrası sohbet.
- [ ] Mesajlaşma ve sayfalama.
- [ ] Spam/taciz bildirimi.
- [ ] Uygulama içi bildirim.
- [ ] Push bildirim kararı ve entegrasyonu.

### Aşama 5 — Güvenli yayın
- [ ] KVKK metinleri, gizlilik ve kullanım koşulları.
- [ ] Güvenlik ve performans testleri.
- [ ] Yedekleme/geri yükleme tatbikatı.
- [ ] İzleme, hata raporlama ve alarm.
- [ ] Kapalı beta, geri bildirim ve düzeltme.
- [ ] Üretim yayını.

### Aşama 6 — Ölçek ve gelir
- [ ] Kullanıcı geri bildirimine göre iyileştirme.
- [ ] Premium özellikleri temel ürün güvenliğinden sonra planla.
- [ ] Ödeme/abonelik entegrasyonunu hukuki ve teknik inceleme sonrası yap.
- [ ] Gizliliği koruyan analitik/A-B testleri.
- [ ] İhtiyaca göre cache, kuyruk ve ayrı medya depolama.

## 12. Test ve yayın standardı
Her özellikte başarılı, hatalı veri, yetkisiz erişim, mobil/tarayıcı, veri bütünlüğü ve tekrar istek senaryoları test edilir. Loglarda parola/token/hassas veri aranır. Kodun commit edilmesi veya workflow'un başlaması canlı dağıtım başarısı demek değildir. Özellik ancak test ve ortam doğrulaması sonrası tamamlandı işaretlenir.

## 13. Dağıtım ve operasyon
- `main` üretim dağıtım dalı; geliştirme mümkünse ayrı branch.
- FTP bilgileri yalnızca GitHub Actions Secrets'ta.
- Workflow yalnızca `web/` gönderir; uzak dizini temizlemez.
- `local.php`, loglar, kullanıcı yüklemeleri ve yedekler repoda tutulmaz.
- Her migration öncesi yedek; deploy sonrası ana sayfa, admin login, API health smoke test.
- Hata halinde workflow logu incelenir; körlemesine tekrar deploy yapılmaz.

## 14. Netleştirilecek ürün kararları
- Hedef kitle ve yaş sınırı.
- İlk sürüm web mi, Android de dahil mi?
- E-posta yanında telefon doğrulaması gerekli mi?
- Profil alanları ve görünürlük seçenekleri.
- Mesajlaşma yalnızca karşılıklı eşleşme sonrası mı? (Önerilen varsayılan: evet.)
- Konumun kapsamı ve hassasiyeti.
- Fotoğraf moderasyonu ve itiraz süreci.
- Premium kapsamı/ödeme sağlayıcısı.
- Hukuki metinler ve veri saklama süreleri.

## 15. Çalışma kuralları
1. Değişiklikten önce mevcut kod ve şema incelenir.
2. Büyük işler küçük, geri alınabilir commit'lere bölünür.
3. Her tablo için migration, indeks, ilişki ve silme davranışı planlanır.
4. UI yanında API ve sunucu tarafı yetkilendirme tamamlanır.
5. Gerçek kimlik bilgileri sohbete, koda veya commit'e yazılmaz.
6. Her aşama sonunda bu dosyadaki durum güncellenir.


## 16. Admin paneli kod incelemesi — 12.12.2026
Yapılan kod düzeltmeleri:
- Çıkış işlemi GET bağlantısı olmaktan çıkarıldı; yalnızca CSRF doğrulamalı POST isteğiyle oturum kapatılır.
- Giriş deneme sınırı IP adresine ek olarak hesap kimliğine göre de uygulanır; eski denemelerin temizliği her istekte değil seyrek yapılır.
- Başarılı yönetici girişinde `last_login_at` alanı güncellenir.
- Şifre değişiminden sonra oturum kimliği ve CSRF tokenı yenilenir.
- Admin ayar ekranı yalnızca açıkça izin verilen `app_name` ve `app_timezone` değerlerini gösterir; yeni eklenecek gizli ayarlar varsayılan olarak açığa çıkmaz.
- Yönetim yanıtlarına `Cache-Control: no-store, private` eklendi.
- CSS yenileme için eklenmiş geliştirme butonu ve ilişkili JavaScript kaldırıldı.
- Dolu `web/` dizininde artık anlamı kalmayan eski `.gitkeep` yer tutucusu silindi.
- FTP dağıtımından önce tüm PHP dosyalarına `php -l` sözdizimi kontrolü eklendi.

Kontrol sınırları:
- Kod değişiklikleri GitHub'a işlendi; canlı cPanel ortamında giriş/çıkış, şifre değiştirme ve mobil tarayıcı testi henüz yapılmadı.
- İlk yönetici kurulum dosyası (`web/admin/setup.php`) silinmedi. Veritabanındaki kurulum durumunu buradan doğrulayamıyoruz; ilk admin kurulumu tamamlandıktan ve canlı ortam yedeklendiğinden emin olunca ayrıca kaldırılmalı.
- Admin panelindeki kullanıcı/şikâyet ekranları hâlâ salt okunur listeleme yapar. MFA, rol/izin yönetimi ve moderasyon aksiyonları tamamlanmış değildir.
- `admin.css` dosyasında geçmiş tasarım denemelerinden kalan kademeli CSS override'ları var. Görsel regresyon testi olmadan topluca silinmedi.
- Dağıtım başarılı sayılmadan önce GitHub Actions PHP lint ve FTP adımlarının sonucu kontrol edilmelidir.


### Admin paneli ikinci temizlik turu
- `web/admin/setup.php` repodan kaldırıldı; ilk yönetici kurulum endpoint'i artık yayımlanmıyor.
- `web/admin/dashboard.php` içindeki artık kullanılamayan setup başarı bildirimi kaldırıldı.
- `web/assets/admin.css` çok sayıda üst üste eklenmiş eski tema, mobil menü ve hesap menüsü override'ından arındırıldı; mevcut premium admin görünümü tek bir düzenli stil dosyasında birleştirildi.
- `web/README-DEPLOY.md` setup dosyasının kaldırıldığı ve yeni kurulumda manuel güvenli admin oluşturma gerektiği bilgisiyle güncellendi.
- Canlı veritabanındaki yönetici hesabı/kurulum durumu bu kod deposundan doğrulanamaz. Mevcut yönetici girişinin çalıştığı canlı ortamda ayrıca kontrol edilmeli.


## 17. Native Android başlangıcı — 12.12.2026
- Android uygulaması, mevcut depo kökünde ayrı bir `app/` Gradle modülü olarak başlatıldı; mevcut `web/` sitesi korunur.
- İlk istemci iskeleti Java + XML tabanlıdır; paket adı `com.viondate.app`.
- İlk açılış ekranı: Viondate karşılama, marka alanı, tanışma illüstrasyonu, “Hemen başla” ve “Giriş yap” aksiyonları.
- Android istemci kaynakları `app/` altında tutulur. Web FTP workflow'u yalnızca `web/**` değişikliklerinde çalışır; Android kaynakları web sitesine yüklenmez.
- İlk ekrandaki kayıt/giriş butonları şimdilik sonraki ekranların hazırlanacağını bildiren geçici geri bildirim verir; gerçek üyelik akışı henüz uygulanmadı.
- CodeAssist üzerinde Gradle senkronizasyonu ve gerçek cihaz testi yapılmalıdır. Bu aşamada Android APK derlemesi yerel cihazda doğrulanmış değildir.

## 18. Dil ve yerelleştirme kararı — 12.12.2026
- Uygulamanın varsayılan ve ana dili **İngilizce (en)** olacaktır.
- İngilizce kaynak metinler temel alınacak; yeni ekranlardaki kullanıcıya görünen metinler kod içine sabit yazılmayacak, çeviri anahtarları üzerinden yönetilecektir.
- Türkçe (tr) ve daha sonra eklenecek diğer diller desteklenecektir. İngilizce, eksik çeviriler için varsayılan geri dönüş dili olacaktır.
- Yönetim paneline yetkili yöneticilerin yeni dil ekleyebileceği, dili etkin/pasif yapabileceği ve çeviri metinlerini düzenleyebileceği bir **Dil Yönetimi** modülü eklenecektir.
- Dil ve çeviri verileri sunucu tarafında saklanacak; mobil uygulama API üzerinden etkin dilleri ve çevirileri alacaktır. Uygulama çevrimdışı/ilk açılış durumları için son başarılı çevirileri yerel önbellekte tutacaktır.
- Kullanıcının seçtiği dil hesap tercihine kaydedilecek; oturum açılmadan önce cihaz dili destekleniyorsa kullanılacak, desteklenmiyorsa İngilizce açılacaktır.
- Dil ekleme sistemi güvenli yetkilendirme, girdi doğrulama, önbellek yenileme ve eksik çeviri kontrolüyle geliştirilecektir.
- **Durum:** Karar ve teknik yön belirlendi; admin arayüzü, veritabanı tabloları, API uçları ve Android dil altyapısı henüz uygulanmadı.
## 19. Android dil seçimi — ilk uygulama adımı
- Android uygulamasının varsayılan kaynak dili `en` (English) olarak eklendi.
- Türkçe kaynaklar `values-tr/strings.xml` altında tanımlandı.
- Karşılama ekranındaki sabit metinler Android string kaynaklarına taşındı.
- Karşılama ekranına dil seçme düğmesi eklendi; English/Türkçe seçimi yapılabiliyor.
- Kullanıcının seçimi `SharedPreferences` içinde saklanıyor ve uygulama yeniden açıldığında korunuyor.
- Seçim değişince ekran yeniden oluşturularak metinler anında güncelleniyor.
- **Sınır:** Bu ilk adım yalnızca karşılama ekranı metinlerini kapsar. Yeni ekranlar aynı string-resource yaklaşımını kullanmalı.
- **Henüz yapılmadı:** Admin paneli Dil Yönetimi, diller/çeviriler veritabanı tabloları, mobil çeviri API'si, hesap bazlı dil tercihi ve dinamik yeni dil indirme/önbellekleme.
- **Test:** GitHub Actions Android derlemesi ve CodeAssist gerçek cihaz testi bekleniyor.
 
## 20. Admin Dil Yönetimi — ilk backend adımı
- `app_languages` ve `app_translations` tabloları için numaralı/isimlendirilmiş SQL migration eklendi; yeni kurulum şeması da güncellendi.
- Admin menüsüne Dil Yönetimi eklendi. Sayfaya yalnızca `superadmin` erişebilir.
- Yeni dil ekleme: dil kodu, uluslararası dil adı ve yerel adı; kod doğrulaması ve benzersizlik kontrolü var.
- Diller etkin/pasif yapılabilir; varsayılan İngilizce devre dışı bırakılamaz.
- Çeviri anahtarı/metni ekleme ve mevcut çeviriyi güncelleme ekranı eklendi.
- Admin POST işlemleri CSRF korumalıdır ve işlemler audit log'a yazılır.
- API'ye etkin dil listesi (`?action=languages`) ve seçilen dilin çevirileri (`?action=translations&lang=xx`) GET uçları eklendi.
- **Canlı kurulum gereksinimi:** Mevcut veritabanında migration SQL dosyası phpMyAdmin üzerinden bir kez çalıştırılmalıdır. Kod deploy edilmesi DB migration'ını otomatik çalıştırmaz.
- **Henüz tamamlanmadı:** Android uygulamasının bu API'den dilleri/çevirileri indirip önbelleklemesi ve kullanıcıya admin panelinde eklenen dilleri otomatik göstermesi. Şu an Android tarafında English/Türkçe yerel seçenekleri sabittir.
- **Test durumu:** PHP syntax/deploy workflow ve canlı admin panel testi bekleniyor.
 
## 21. Android admin dil API bağlantısı
- Android API adresi kullanıcı tarafından verilen proje adresine göre `https://mobilprof.store/viondate/api/v1/` olarak ayarlandı.
- AndroidManifest'e INTERNET izni eklendi.
- Dil seçici artık sabit iki dil yerine sunucunun `?action=languages` uç noktasından etkin dilleri çekiyor.
- Dil listesi ve seçilen dil çevirileri uygulama özelindeki SharedPreferences alanında önbelleğe alınıyor.
- Seçilen dil için `?action=translations&lang=<code>` çağrılıyor; İngilizce çeviriler fallback olarak birleştiriliyor, seçilen dildeki anahtarlar bunların üzerine yazılıyor.
- Karşılama ekranında sunucudan gelen `welcome.title`, `welcome.description`, `welcome.start`, `welcome.login` ve `welcome.legal` anahtarları uygulanıyor. Anahtar yoksa Android'in yerel kaynak metni kullanılıyor.
- Ağ bağlantısı yoksa son başarılı önbellek; ilk kurulumda yerel English/Türkçe listesi kullanılıyor.
- **Gereksinim:** Web tarafındaki dil tabloları migration'ı canlı veritabanında çalıştırılmalı ve admin/API PHP değişiklikleri sunucuya deploy edilmiş olmalı.
- **Kontrol sınırı:** Web aracı verilen API adresine erişemedi; bu nedenle canlı API yanıtı bu oturumda doğrulanamadı. Android CI derlemesi ve gerçek cihazda yeni bir admin dili ekleyerek test bekleniyor.
 
## 22. İngilizce ana çeviri kataloğu
- `web/app/core/translation_catalog.php` içinde Android karşılama ekranı ve dil penceresi için İngilizce anahtar/değer kataloğu oluşturuldu.
- Admin Dil Yönetimi sayfasına İngilizce katalog senkronizasyon POST işlemi eklendi; kayıtlar English diline upsert edilir ve audit log'a yazılır.
- Dil editörü artık İngilizce kaynak metni hedef dil çevirisinin yanında gösterir.
- Çeviri tamamlanma sayısı İngilizce katalog anahtarlarıyla karşılaştırılarak hesaplanır; eksikler işaretlenir.
- Yeni uygulama metinleri için katalog dosyasına kararlı anahtar eklenmeli; yeni ekranlar API çeviri anahtarlarını kullanmalı.
- Android API bağlantısı halen karşılama ekranının `welcome.*` anahtarlarını uyguluyor; dil penceresi ve sonraki ekranlar için dinamik uygulama adımları ayrıca yapılmalı.
- **Canlı kullanım:** Web deploy tamamlandıktan sonra Admin → Dil Yönetimi → English bölümünde “Android İngilizce metinlerini senkronize et” düğmesine basılmalıdır.
 
## 23. Terms of Use ve Privacy Policy bağlantıları
- Admin → Uygulama Ayarları ekranına kullanım koşulları ve gizlilik politikası için HTTPS URL alanları eklendi.
- Değerler mevcut `app_settings` tablosunda `terms_url` ve `privacy_url` anahtarlarıyla saklanır; ayrı DB migration gerekmez.
- Admin kaydı superadmin yetkisi ve CSRF kontrolüyle yapılır; URL şeması HTTPS ile sınırlandırılır ve audit log'a yazılır.
- Public API `?action=legal` yalnızca doğrulanmış HTTPS bağlantılarını döndürür.
- Android karşılama ekranına markalı Terms of Use / Privacy Policy bağlantıları eklendi. Uygulama bağlantıları API'den indirip SharedPreferences'ta önbelleğe alır ve dokunulduğunda sistem tarayıcısında açar.
- Bağlantı boşsa ilgili link gizlenir; açılamazsa yerelleştirilmiş uyarı gösterilir.
- **Yayın öncesi:** Admin panelinden gerçek hukuki sayfa URL'leri girilmeli; henüz hukuki metinlerin kendisi hazırlanmış değildir.
