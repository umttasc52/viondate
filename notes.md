# Viondate — Uygulama Sistemi ve Yol Haritası

> Bu dosya projenin tek çalışma planıdır. Geliştirme yalnızca Bölüm 25'teki sıra ve kapı kurallarına göre ilerler. Planlanan özellikler kodlanıp test edilmeden tamamlanmış sayılmaz. Her aşama sonunda durum burada güncellenir.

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


## 24. Nihai ürün kararları ve uygulama öncesi SQL/API mimarisi — 12.12.2026

Bu bölüm önceki taslaklardaki farklı varsayımların yerine geçer ve backend geliştirmesinde bağlayıcı ürün kararıdır.

### 24.1 Kesinleşen kararlar
- Hedef kitle: kapsayıcı sistem. Farklı cinsiyet kimlikleri ve yönelimler desteklenir; eşleşme yalnızca iki tarafın karşılıklı tercihleri uyumluysa mümkündür. Hassas alanlar isteğe bağlı ve varsayılan olarak gizlidir.
- Kullanım amacı: tüm ilişki amaçları. Kullanıcı ciddi ilişki, evlilik, flört, arkadaşlık, yeni insanlarla tanışma ve henüz karar vermedim seçeneklerinden bir veya birkaçını seçebilir.
- Fotoğraf: keşfette yayınlanmak için en az iki onaylı fotoğraf zorunludur.
- Konum: şehir + yaklaşık mesafe. Cihaz konumu açık izinle alınır. Kesin koordinat asla profil API yanıtına veya başka kullanıcılara verilmez.
- Beğeni: karşılıklı beğeni eşleşme oluşturur. Premium üyeler kendilerini beğenenleri ayrı listede görebilir; premium güvenlik ve karşılıklı tercih kurallarını aşamaz.
- Mesajlaşma: eşleşme öncesi mesaj isteği gönderilebilir. Alıcı kabul ederse sohbet açılır; reddetme, engelleme, raporlama ve oran sınırları uygulanır. Eşleşme olursa sohbet otomatik açılabilir.
- Profil görünürlüğü: varsayılan herkese açık/keşfedilebilir. Kullanıcı keşfetten geçici olarak çıkabilir. Engelleme ve moderasyon kısıtları her zaman önceliklidir.
- Yaş: yalnızca 18+. Doğum tarihi gizlidir; diğer kullanıcılara hesaplanan yaş gösterilir.
- Dil: ana dil English (en); Türkçe ve admin tarafından eklenen diller desteklenir.

### 24.2 Kayıt ve onboarding akışı
1. Hesap: kullanıcı adı, isim, soy isim, e-posta, parola, parola tekrarı ve hukuki metin onayları.
2. E-posta doğrulama: süreli, tek kullanımlık kod/bağlantı. Doğrulanana kadar keşfet, beğeni ve mesajlaşma kapalı.
3. Fotoğraflar: en az iki fotoğraf, ana fotoğraf, sıralama, değiştirme ve moderasyon.
4. Temel bilgiler: doğum tarihi (18+ kontrolü), ülke/şehir ve isteğe bağlı cihaz konumu.
5. Kimlik ve eşleşme: cinsiyet kimliği, isteğe bağlı zamirler, eşleşmek istediği cinsiyetler ve gizlilik tercihleri.
6. İlişki amacı: çoklu seçim.
7. Kişisel profil: biyografi, meslek, eğitim, diller ve isteğe bağlı alanlar.
8. Yaşam tarzı ve ilgi alanları: çoklu seçim; hassas olabilecek alanlar isteğe bağlı ve gizlilik kontrollü.
9. Keşif tercihleri: yaş aralığı, maksimum mesafe, cinsiyet/ilişki amacı tercihleri.
10. Önizleme ve onay: profil kartı, eksik alanlar ve yayın onayı.
Her adım taslak olarak kaydedilir; kullanıcı kaldığı yerden devam eder. Geri/İleri navigasyonu korunur. İki onaylı fotoğraf, doğrulanmış e-posta, 18+ ve zorunlu tercih alanları tamamlanmadan profil keşfete açılmaz.

### 24.3 SQL hedef modeli
Mevcut tablolar korunur; canlı veriye zarar verecek DROP/yeniden oluşturma yapılmaz. Bütün değişiklikler sıralı migration dosyalarıyla uygulanır.

**Hesap ve onboarding**
- users: mevcut username, email, password_hash, status alanları; email_verified_at gibi gerekli alanlar migration ile eklenir. E-posta ve kullanıcı adı normalize edilerek unique tutulur.
- user_profiles: user_id PK/FK, first_name, last_name, birth_date, bio, country_code, city_id/şehir metaverisi, occupation, education, isteğe bağlı height_cm ve profile_completed.
- user_onboarding: user_id unique FK, current_step, tamamlanan adımlar, status ve updated_at. Asıl profil verisinin tek kaynağı kendi tablolarıdır.
- email_verifications ve password_resets: token hash'i, son kullanma ve kullanma zamanı.
- user_consents: onay türü, metin sürümü ve zaman.

**Fotoğraf**
- user_photos: user_id, storage_key, MIME/boyut/ölçüler, sıra, is_primary, moderation_status ve created_at.
- Fotoğraflar web kökü dışında veya özel medya depolamasında saklanır. SQL'e yalnızca storage key/yol ve metaveri yazılır. Yüklemede MIME ve gerçek dosya türü doğrulama, yeniden kodlama, EXIF temizleme, rastgele dosya adı ve moderasyon uygulanır.

**Kimlik, tercihler ve profil**
- gender_options + user_gender_identities.
- orientation_options + user_orientation_preferences.
- relationship_goals + user_relationship_goals.
- interests + user_interests.
- lifestyle_options + user_lifestyle.
- languages + user_languages.
- profile_prompts + user_prompt_answers.
- user_preferences: yaş alt/üst sınırı, maksimum mesafe ve arama filtreleri.
- user_privacy_settings: keşfedilebilirlik ve profil alanı görünürlüğü. Varsayılan discoverable=true.

**Konum**
- user_locations: user_id, kısıtlı erişimli yaklaşık koordinat/geohash veya hücre kodu, source (manual/device), izin zamanı ve updated_at.
- countries/cities veya doğrulanmış şehir kataloğu.
- Mesafe sunucuda hesaplanır; API yalnızca yuvarlanmış mesafe bandı döndürür. İzin geri çekilince cihaz konumu kullanımı durur ve saklama politikası uygulanır.

**Beğeni, eşleşme ve premium**
- likes veya profile_actions: actor_user_id, target_user_id, action (like/pass), created_at; aynı yönlü çift için unique constraint.
- Mevcut matches tablosu korunur; iki kullanıcı çifti canonical/sıralı tutulup unique yapılır. Mevcut veriler migration öncesi incelenir.
- blocks: blocker_user_id, blocked_user_id, unique çift.
- premium_entitlements veya subscriptions/purchases: sağlayıcı referansı, başlangıç/bitiş, durum. Premium yetkisi her zaman sunucuda doğrulanır.

**Mesaj isteği ve sohbet**
- message_requests: sender, recipient, ilk mesaj, status (pending/accepted/rejected/cancelled), yanıt ve oluşturulma zamanı. Bekleyen çift başına yinelenen istek engellenir.
- conversations, conversation_members, messages, message_attachments.
- İstek kabul edilmeden normal sohbet mesajı gönderilemez. Eşleşme oluşursa uygun sohbet transaction içinde açılabilir. Engelleme/raporlama her akışta geçerlidir.

**Güvenlik, moderasyon ve bildirim**
- notifications ve notification_preferences.
- Mevcut reports tablosu hedef türü, ilgili mesaj/fotoğraf, kategori ve karar metaverisiyle genişletilir.
- moderation_actions, user_sessions/refresh token kayıtları, account_deletion_requests ve data_export_requests.
- Tokenlar yalnızca hash'li tutulur; parola, token ve hassas mesaj içeriği loglanmaz.

### 24.4 SQL kuralları ve migration sırası
- InnoDB, utf8mb4, foreign key, unique constraint ve sorgu indeksleri.
- Tarihler UTC saklanır; kullanıcıya yerel saat diliminde gösterilir.
- Silme davranışı tablo bazında açıkça tanımlanır; audit/güvenlik kayıtları gelişigüzel cascade ile silinmez.
- Önerilen migration sırası:
  1. Hesap doğrulama, onboarding ve consent.
  2. Profil genişletme, fotoğraf ve medya.
  3. Kimlik, yönelim, amaç, ilgi alanı, yaşam tarzı katalogları.
  4. Tercihler, gizlilik ve yaklaşık konum.
  5. Like/pass, block ve matches tablo güçlendirmesi.
  6. Premium entitlement/abonelik.
  7. Message requests, conversations, members, messages, attachments.
  8. Bildirim, rapor genişletme, moderasyon, veri dışa aktarma ve silme.
- 002_user_profiles.sql daha önce repoya eklenmiştir. Canlıda çalışıp çalışmadığı doğrulanmadan değiştirilmez. Yeni migration user_profiles tablosunu ALTER ile genişletir; eski avatar_url alanı geçiş süresince korunabilir. Yeni fotoğraflar user_photos üzerinden yönetilir.
- Migration öncesi yedek alınır. cPanel/phpMyAdmin migration'ları manuel uygulanır; deploy workflow SQL'i otomatik çalıştırmaz.

### 24.5 REST API sözleşmesi — /api/v1
Tüm uçlarda JSON, doğru HTTP kodları, prepared statements, sunucu doğrulaması, yetkilendirme ve rate limit zorunludur. Android SQL'e doğrudan bağlanmaz.

| Grup | Uçlar | İşlev |
|---|---|---|
| Auth | POST /auth/register, /auth/verify-email, /auth/resend-verification | Kayıt ve e-posta doğrulama |
| Auth | POST /auth/login, /auth/logout, /auth/refresh | Oturum |
| Auth | POST /auth/forgot-password, /auth/reset-password | Parola kurtarma |
| Onboarding | GET /onboarding, PATCH /onboarding/steps/{step}, POST /onboarding/complete | Taslak, adım ve yayın kontrolü |
| Me/Profile | GET /me, PATCH /me/profile | Hesap ve profil |
| Photos | POST /me/photos, PATCH /me/photos/order, PATCH /me/photos/{id}/primary, DELETE /me/photos/{id} | Fotoğraf yönetimi |
| Preferences | GET/PATCH /me/preferences | Eşleşme tercihleri |
| Privacy | GET/PATCH /me/privacy | Görünürlük ve alan gizliliği |
| Location | PUT/DELETE /me/location | İzinli yaklaşık konum |
| Catalogs | GET /catalogs/{name} | Cinsiyet, amaç, ilgi ve yaşam tarzı katalogları |
| Discovery | GET /discover | Karşılıklı filtreli cursor sayfalama |
| Likes | POST /profiles/{id}/like, POST /profiles/{id}/pass | Beğeni/geçme |
| Likes | GET /likes/received | Premium yetkisiyle gelen beğeniler |
| Matches | GET /matches, DELETE /matches/{id} | Eşleşme listesi/sonlandırma |
| Requests | POST /message-requests, GET /message-requests/incoming, GET /message-requests/outgoing | Mesaj istekleri |
| Requests | POST /message-requests/{id}/accept, POST /message-requests/{id}/reject, DELETE /message-requests/{id} | İstek kararı |
| Chat | GET /conversations, GET /conversations/{id}/messages, POST /conversations/{id}/messages, POST /conversations/{id}/read | Sohbet |
| Safety | POST /blocks, DELETE /blocks/{id}, POST /reports | Engelleme ve şikâyet |
| Notifications | GET /notifications, PATCH /notifications/{id}/read, GET/PATCH /notification-preferences | Bildirimler |
| Premium | GET /entitlements, POST /purchases/validate | Sunucu doğrulamalı premium |
| Account | POST /account/export, POST /account/deletion-request | Veri ve hesap talepleri |

- Profil/keşfet API'si kesin doğum tarihi, kesin koordinat, e-posta, parola hash'i, gizli yönelim veya moderasyon notu döndürmez.
- Premium kontrolü sunucu tarafındadır; istemci kilidi yetkilendirme değildir.
- Mesaj isteği kabulü ve eşleşme oluşturma transaction içinde yapılır; unique constraint yinelenen kayıtları önler.
- Fotoğraf yükleme MIME/boyut sınırı, gerçek dosya türü kontrolü, yeniden kodlama, EXIF temizliği, rastgele storage key ve moderasyon gerektirir.
- Liste uçları cursor pagination kullanır; hassas uçlarda genel hata mesajı ve IP/hesap bazlı rate limit uygulanır.

### 24.6 Uygulama ve test sırası
1. Canlı DB envanteri ve 002 migration durumu doğrulanır; yedek alınır.
2. ERD ve SQL migration'lar hazırlanır; FK, unique ve indeks testleri yapılır.
3. PHP auth, e-posta doğrulama, oturum ve onboarding API'leri.
4. Android 9 aşamalı kayıt sihirbazının API ile çalışması ve taslak kaydı.
5. Fotoğraf yükleme, moderasyon ve iki onaylı fotoğraf kuralı.
6. Profil, katalog, gizlilik ve konum.
7. Keşfet, like/pass, karşılıklı eşleşme ve premium received-likes.
8. Mesaj isteği kabul/ret, sohbet, engelleme ve raporlama.
9. Bildirim, moderasyon, veri dışa aktarma/silme ve admin araçları.
10. Yetkisiz erişim, 18+, fotoğraf, tercih uyumu, premium, mesaj isteği, konum gizliliği, rate limit ve yedekten dönüş testleri.

**Mevcut durum:** Android kayıt ekranı henüz nihai 9 aşamalı akış değildir; önceki 4 adımlı UI prototipi ve geçici backend mesajı vardır. Gerçek kayıt API'si, fotoğraf depolama, doğrulama, eşleşme ve mesaj istekleri tamamlanmış değildir. Bu bölüm hedef mimaridir; kodlanıp test edilmeden tamamlandı işaretlenmez.


## 25. Zorunlu çalışma düzeni ve aşama kapıları

Bu bölüm, proje geliştirmesinin nasıl ilerleyeceğini belirler. Bölüm 11 ve 24'teki listeler teknik kapsam/referans olarak korunur; günlük çalışma sırasını yalnızca bu bölüm yönetir. Aynı anda birden fazla ana aşamaya başlanmaz.

### 25.1 Değişmez çalışma kuralları
1. Her seferinde yalnızca bir aktif aşama ve o aşamada yalnızca bir aktif görev yürütülür.
2. Bir aşamanın tüm teslimleri, testleri ve kullanıcı onayı tamamlanmadan sonraki aşamaya geçilmez.
3. Önce mevcut dosyalar, DB şeması, migration geçmişi ve ilgili API incelenir; incelemeden tablo veya endpoint varsayılmaz.
4. Her SQL değişikliği numaralı migration ile yapılır. Canlı DB'de uygulanma durumu bilinmeyen migration değiştirilmez; önce envanter ve yedek gerekir.
5. Her görev için kapsam, değişecek dosyalar, kabul kriterleri, test ve geri dönüş yöntemi yazılır.
6. Kod değişikliğinden sonra otomatik build/lint/test sonuçları kontrol edilir. CI başarısı cihaz veya canlı sunucu testi yerine geçmez.
7. Görev ancak ilgili testler başarılı ve kullanıcı sonucu doğrulamışsa tamamlandı yapılır. Commit veya dosyanın repoda bulunması tek başına tamamlanma değildir.
8. Kullanıcıdan gereken manuel adım açıkça belirtilir. Canlı DB, e-posta, dosya izni ve cPanel işlemleri yapılmış gibi gösterilmez.
9. Bir hata çıkarsa yeni özelliğe geçilmez; önce hata düzeltilir ve aynı test yeniden çalıştırılır.
10. Tasarım, API ve SQL aynı kabul edilmiş ürün kararlarına göre ilerler. Yeni ürün kararı çıkarsa önce bu not güncellenir, sonra kodlanır.

### 25.2 Aşama geçiş kapıları

| Sıra | Aşama | Teslim | Geçiş koşulu |
|---|---|---|---|
| 0 | Mevcut sistemi envanterle | Repo, canlı DB durumu, migration ve API envanteri | Çalışan şema ile dosya durumu belgeli; yedek planı net |
| 1 | Veri modelini kesinleştir | ERD, tablo sözlüğü, FK/unique/index ve silme politikası | Her ilişki ve hassas veri saklama kararı incelendi |
| 2 | SQL migration temeli | Sıralı migration'lar ve test veritabanı uygulaması | Temiz DB ve mevcut DB yükseltme testleri başarılı |
| 3 | Üyelik backend'i | Register, verify email, login/logout, refresh, password reset | Güvenlik, rate limit, doğrulama ve API testleri başarılı |
| 4 | Onboarding backend'i | Adım taslağı, devam etme, tamamlama kuralları | Her adım sunucuda doğrulanıp kaydediliyor |
| 5 | Android onboarding | Nihai adım adım kayıt arayüzü ve API bağlantısı | Geri/ileri, uygulamayı kapatıp sürdürme ve hata durumları cihazda testli |
| 6 | Fotoğraf ve profil | İki onaylı fotoğraf, profil alanları, moderasyon | Güvenli yükleme, sıralama, silme ve yayın şartları testli |
| 7 | Tercihler ve konum | Kapsayıcı kimlik/tercih, ilişki amacı, şehir ve yaklaşık mesafe | Hassas veri ve konum gizliliği testli |
| 8 | Keşfet ve eşleşme | Karşılıklı tercih filtresi, like/pass, matches, premium beğeniler | İki yönlü uygunluk, engel ve tekrar kayıt senaryoları testli |
| 9 | Mesaj istekleri ve sohbet | İstek, kabul/ret, sohbet, mesajlar | Kabul öncesi mesaj engeli, rate limit ve engelleme testli |
| 10 | Güvenlik ve yönetim | Rapor, moderasyon, bildirim, veri dışa aktarma/silme | Yetki, audit, gizlilik ve hesap yaşam döngüsü testli |
| 11 | Yayına hazırlık | Güvenlik, performans, yedekleme, beta ve yayın kontrolü | Tüm kritik testler ve canlı ortam smoke testleri başarılı |

### 25.3 Her görev için zorunlu mini şablon
- Görev: tek cümlelik sonuç.
- Ön koşul: önceki aşamadan gereken onay/çıktı.
- İnceleme: dokunulacak mevcut dosyalar ve tablolar.
- Değişiklik: tam olarak eklenecek/güncellenecek işler.
- Kabul kriterleri: gözlemlenebilir tamamlanma koşulları.
- Test: otomatik test, CI ve gerekiyorsa CodeAssist/canlı ortam testi.
- Geri dönüş: hatalı değişiklikte nasıl güvenle geri alınacağı.
- Durum: Bekliyor, Devam ediyor, Engellendi, Test bekliyor veya Tamamlandı.

### 25.4 Güncel proje panosu

**Aktif ana aşama: Aşama 1 — Veri modelini kesinleştir.**

| İş | Durum |
|---|---|
| Nihai ürün kararlarını notes.md'ye yazma | Tamamlandı |
| SQL hedef modelini ve API sözleşmesini dokümante etme | Tamamlandı |
| Repo SQL tabloları ve migration dosyalarını karşılaştırma | Tamamlandı — dosya envanteri aşağıda; canlı DB ile karşılaştırıldı |
| Canlı DB yapısını SQL yedeğiyle doğrulama | Tamamlandı — 13.12.2026 tarihli yapı/veri dökümü incelendi |
| Migration dosyalarının canlıya uygulanma geçmişini doğrulama | Bilinmiyor — DB'de migration geçmiş tablosu yok; tabloların varlığı dosyanın çalıştırıldığını kanıtlamaz |
| Mevcut API/auth altyapısını dosya bazında inceleme | Tamamlandı — API yalnızca health/legal/languages/translations GET uçlarını içeriyor |
| Yedekleme ve güvenli migration yöntemi belirleme | Geliştirme aşaması için tam yapı+veri yedeği kullanıcı tarafından doğrulandı |

**Şu an yapılmayacaklar:** SQL migration yazmak/çalıştırmak veya canlı DB şemasını değiştirmek. Önce Aşama 1 veri modeli onaylanacak.

### 25.5 Sıradaki tek görev — 0.1 Mevcut veritabanı ve migration envanteri
**Amaç:** Kod deposundaki gerçek şema ile canlı veritabanının durumunu birbirinden ayırıp güvenli başlangıç noktası oluşturmak.

Yapılacaklar:
1. web/database/schema.sql ve tüm migration dosyalarını listele.
2. Her migration'ın oluşturduğu/değiştirdiği tablo ve alanları çıkar.
3. users, matches, reports, app_settings, app_languages, app_translations ve user_profiles tablolarının gerçek kolon/FK/indeks durumunu kaynak dosyalardan doğrula.
4. 002_user_profiles.sql dahil her migration için canlıda uygulanma durumunu bilinmiyor olarak işaretle; cPanel/phpMyAdmin doğrulaması gelmeden uygulanmış varsayma.
5. Çakışan/tekrarlanan şema tanımlarını ve mevcut tablolarla migration farklarını raporla.
6. Canlı DB yedeği alınmadan migration çalıştırma.
7. Sonuçları bu dosyadaki envanter tablosuna ekle.

**0.1 kabul kriterleri:** Dosya tabanlı şema envanteri tamam; canlı DB için doğrulanmamış noktalar açıkça listelenmiş; migration sırası ve yedek gereksinimi belirlenmiş. Bu görev tamamlanınca kullanıcıya rapor sunulur ve yalnızca ondan sonra Aşama 1'e geçilir.

### 25.5.1 Görev 0.1 — repo kaynaklarına dayalı envanter (13.12.2026)

**İncelenen kaynaklar:** `web/database/schema.sql`, `web/database/migrations/002_user_profiles.sql`, `web/database/migrations/20261212_create_languages.sql`, `web/api/v1/index.php`, `web/app/core/bootstrap.php`, `web/app/core/auth.php`, `web/admin/settings.php` ve `web/admin/languages.php`.

**Migration dosyaları**
| Dosya | Etkisi | Repo/şema ilişkisi | Canlı durum |
|---|---|---|---|
| `002_user_profiles.sql` | `user_profiles` tablosunu oluşturur; `users(id)` alanına CASCADE FK | Ana `schema.sql` içinde bu tablo yok. Önce temel `users` tablosu kurulmuş olmalı. | Bilinmiyor |
| `20261212_create_languages.sql` | `app_languages`, `app_translations` tabloları ve en/tr seed kayıtları | İki tablo ve seed kayıtları ana `schema.sql` içinde de mevcut. Tanımlar işlevsel olarak aynı; yeni kurulumda migration tekrar çalıştırılırsa `IF NOT EXISTS` ve `INSERT IGNORE` nedeniyle tekrar oluşturma/seed çakışması beklenmez. Ancak migration geçmişi kaydı tutulmuyor. | Bilinmiyor |

**Ana şema — `schema.sql`**
- Tanımlanan tablolar: `app_settings`, `admin_users`, `login_attempts`, `audit_logs`, `users`, `reports`, `matches`, `app_languages`, `app_translations`.
- `users`: id, username, email, password_hash, status, created_at; username ve email UNIQUE; status/created_at indeksi.
- `matches`: id, user_one_id, user_two_id, status, created_at; yalnızca created_at indeksi. İki kullanıcı alanında FK veya çift bazlı UNIQUE tanımı görünmüyor.
- `reports`: id, reporter_user_id, reported_user_id, reason, status, created_at; status/created_at indeksi. Kullanıcı referanslarında FK görünmüyor.
- `app_settings`: setting_key UNIQUE, setting_value ve updated_at. Başlangıçta admin_setup_complete, app_name ve app_timezone ekleniyor. Ayarlar ekranı ayrıca terms_url ve privacy_url anahtarlarını kullanıyor.
- `app_languages`: language_code UNIQUE, aktif/varsayılan alanları ve aktif dil indeksi.
- `app_translations`: language_id + translation_key UNIQUE, translation_key indeksi ve app_languages(id) alanına ON DELETE CASCADE FK.
- `audit_logs` tablosunda admin_users(id) alanına ON DELETE SET NULL FK vardır. `login_attempts` IP ve kimlik hash'leri için zaman indeksleri içerir.
- `user_profiles` ana şemada bulunmaz; yalnızca ayrı migration dosyasında tanımlıdır. user_id hem PK hem users(id) FK'dir; first_name/last_name zorunlu, birth_date/bio/avatar_url nullable, profile_completed varsayılan 0.

**Kod bağlantıları**
- `web/api/v1/index.php`: GET `health`, `legal`, `languages`, `translations` eylemleri mevcut. Üye register/login/verify-email, profil kaydetme veya onboarding endpoint'i bu dosyada yok.
- `web/app/core/bootstrap.php`: local config veya DB_* ortam değişkenleriyle PDO bağlantısı, oturum başlatma, CSRF ve yönetici rol kontrolü sağlar.
- `web/app/core/auth.php`: login deneme sınırı ve deneme kaydı yardımcıları içerir; mevcut kodda bu dosya kullanıcı üyeliği API'si olarak kullanılmıyor.
- `web/admin/settings.php`: app_settings üzerinden app_name, app_timezone, terms_url, privacy_url okur; yasal URL'leri HTTPS ile kaydeder.
- `web/admin/languages.php`: app_languages/app_translations tablolarına bağlıdır; tablolar yoksa tarihli dil migration dosyasının elle çalıştırılmasını ister.

**Tespit edilen riskler / açık noktalar**
1. Canlı DB tabloları, kolonları, indeksleri, FK'leri ve migration'ların uygulanma geçmişi repo üzerinden okunamaz; hepsi doğrulanmamış olarak kalır.
2. `20261212_create_languages.sql` ana şema ile yinelenen tablo/seed tanımları içerir. İdempotent tasarlanmış olsa da kurulum prosedüründe tek kaynak seçilmeli ve migration takibi netleştirilmeli.
3. `002_user_profiles.sql` temel `users` tablosuna bağımlıdır; canlı DB'de users tablosu/kolonları doğrulanmadan çalıştırılmamalı.
4. `matches` ve `reports` kullanıcı ilişkileri için mevcut şemada FK görünmüyor; matches için çift sıralama/benzersizlik kısıtı da görünmüyor. Bunlar veri modelleme aşamasında mevcut veri incelenerek kararlaştırılmalı; bu aşamada değiştirilmemeli.
5. Migration geçmiş tablosu veya uygulama kaydı repo kaynaklarında görünmüyor. Dosya adından migration'ın canlıda çalıştığı sonucu çıkarılamaz.

**Yedek ve güvenli ilerleme**
- Canlı DB üzerinde hiçbir SQL çalıştırılmadı ve migration uygulanmadı.
- Önce cPanel/phpMyAdmin üzerinden tam veritabanı dışa aktarımı alınmalı; dosya güvenli yerde saklanmalı ve geri yüklenebilirliği doğrulanmalı.
- Sonra canlı tablo/kolon/FK/indeks envanteri alınarak yukarıdaki repo şemasıyla karşılaştırılmalı.
- Canlı doğrulama gelene kadar her iki migration'ın durumu **bilinmiyor** olarak kalacak.

**Canlı DB dökümü incelemesi — 13.12.2026**

Kullanıcının yüklediği `sev1d0store_viondate.sql` dosyası phpMyAdmin 5.2.3 tarafından MariaDB 10.11.20 üzerinde alınmış bir dökümdür. Döküm hem yapı hem veri içerir; bu nedenle aşağıdaki kayıt/veri ayrıntıları yalnızca envanter için incelenmiştir, hassas kimlik bilgileri notlara aktarılmamıştır.

| Tablo | Canlı dökümde var mı? | Repo şemasıyla durum |
|---|---|---|
| `admin_users` | Evet | Kolonlar uyumlu |
| `app_settings` | Evet | Kolonlar uyumlu; terms_url/privacy_url kayıtları mevcut |
| `login_attempts` | Evet | Kolonlar ve indeksler uyumlu |
| `audit_logs` | Evet | Kolonlar ve indeksler uyumlu; admin FK mevcut |
| `users` | Evet | Kolonlar ve indeksler uyumlu; kullanıcı tablosunda henüz kayıt görünmüyor |
| `reports` | Evet | Kolonlar uyumlu; kullanıcı FK'leri yok |
| `matches` | Evet | Kolonlar uyumlu; kullanıcı FK'leri ve çift UNIQUE kısıtı yok |
| `app_languages` | Evet | Kolonlar/indeksler uyumlu; en, tr ve pasif es kayıtları var |
| `app_translations` | Evet | Kolonlar/indeksler ve app_languages FK uyumlu; English katalog kayıtları mevcut |
| `user_profiles` | **Hayır** | `002_user_profiles.sql` uygulanmış görünmüyor; tablo dökümde yok |

**Önemli yorum:** Kullanıcının belirttiği gibi migration dosyaları ayrıca canlı veritabanına uygulanmamış. Dökümde dil tablolarının mevcut olması, bu tabloların `schema.sql` ile veya başka bir işlemle kurulmuş olabileceğini gösterir; `20261212_create_languages.sql` dosyasının çalıştırıldığını kanıtlamaz. Migration geçmişi tablosu bulunmadığından dosya bazında çalıştırılma kaydı doğrulanamıyor. `002_user_profiles.sql` için hedef tablo mevcut değil; bu migration canlıda uygulanmamış görünüyor.

**Canlı DB'de görülen FK'ler:** `app_translations.language_id → app_languages.id ON DELETE CASCADE`; `audit_logs.admin_id → admin_users.id ON DELETE SET NULL`. `matches` ve `reports` için kullanıcı FK'si görünmüyor.

**Güncel güvenlik notu:** Yüklenen dökümde yönetici hesabı ve parola hash'i gibi hassas alanlar bulunduğundan dosya paylaşımında dikkatli olunmalı. Bu değerler notes.md'ye kopyalanmadı.

**Görev 0.1 durumu:** Repo envanteri, API/auth incelemesi ve canlı DB dökümünün tablo/kolon/indeks/FK karşılaştırması tamamlandı. Migration çalıştırma geçmişi kesin olarak ispatlanamıyor; ancak canlı şemada `user_profiles` eksik. Aşama 0'ın repo ve canlı şema envanteri tamamlandı; kullanıcı tam yapı+veri SQL yedeğini doğruladı. Yedek geri yükleme testi yapılmadı. Herhangi bir migration öncesinde aynı güncel yedek yeniden alınmalı; geri yükleme yöntemi/erişimi ayrıca doğrulanmalı. Aşama 0, yedek dosyasının güvenli saklandığı ve geri yükleme erişiminin mevcut olduğu teyit edilince kapatılacak.

### 25.6 Durum güncelleme kuralı
Her görev sonunda yalnızca ilgili satırın durumu ve kısa kanıtı güncellenir. Yeni kararlar Bölüm 24'e, çalışma sırası değişiklikleri Bölüm 25'e eklenir. Eski bölümler silinmez; çelişen eski varsayımlar yeni karar bölümüyle geçersiz kılınır.


### 25.7 Aşama 1 — Veri modelini kesinleştir

**Aşama 0 kapanış notu:** Repo şeması, migration dosyaları, API/auth kodu ve kullanıcının sağladığı tam SQL dökümü karşılaştırıldı. Kullanıcı tam yedeğin saklandığını doğruladı. Geliştirme aşamasında olduğumuz ve henüz üye verisi bulunmadığı dikkate alınarak Aşama 0 kapatıldı. Geri yükleme tatbikatı yayın öncesi operasyon kontrolüne bırakıldı. Bu karar canlı DB'de değişiklik yapma izni değildir.

**Aktif görev 1.1 — ERD ve tablo sözlüğü ilk taslağı**

- Amaç: Ürün kararlarına uygun ilişkisel veri modelini tek yerde tanımlamak.
- Ön koşul: Aşama 0 envanteri tamamlandı.
- Kapsam: ERD, tablo/alan sorumlulukları, PK/FK, UNIQUE/INDEX, silme ve hassas veri politikaları.
- Kapsam dışı: SQL migration yazmak, DB'ye bağlanmak/değişiklik yapmak, API veya Android kodlamak.
- Kabul kriteri: Her ana ürün alanının veri sahibi tablo belli; ilişkiler ve silme davranışları açık; çakışan adlar çözülmüş; açık ürün kararları ayrı listelenmiş.
- Test: Şema taslağının mevcut tablolarla uyumu ve ilişki bütünlüğü masa başı kontrolü.
- Geri dönüş: Taslak yalnızca bu dokümanda değişir; henüz veritabanına etkisi yoktur.
- Durum: **İlk taslak hazırlanıyor; kullanıcı incelemesi bekleniyor.**

#### 1.1.1 Veri modelleme kuralları
1. Her tablo InnoDB ve utf8mb4 kullanır; PK olarak BIGINT UNSIGNED AUTO_INCREMENT veya ilişki tablosunda bileşik PK/UNIQUE seçilir.
2. Zaman damgaları UTC saklanır. Kullanıcıya gösterim Europe/Istanbul veya hesap/cihaz tercihine göre yapılır.
3. E-posta ve kullanıcı adı normalize edilmiş değerler üzerinden benzersiz tutulur; parola yalnızca güçlü hash olarak saklanır.
4. Kesin doğum tarihi, e-posta, kesin koordinat, yönelim ve moderasyon içeriği herkese açık profil yanıtına girmez.
5. Kullanıcıya ait operasyonel içeriklerde hesap silme politikası tablo bazında uygulanır. Güvenlik/audit kayıtları otomatik ve kontrolsüz CASCADE ile silinmez.
6. Katalog tabloları uygulama dili tablolarından ayrıdır. Mevcut app_languages yalnızca arayüz çevirileridir; kullanıcının konuştuğu diller için profile_languages adı kullanılır.
7. Kullanıcı tarafından seçilen katalog seçenekleri ID ile bağlanır; serbest metin yalnızca gerçekten gerekli alanlarda tutulur.
8. Keşfet ve mesaj erişimi her zaman sunucu tarafında; görünürlük, karşılıklı tercih, engel ve moderasyon kuralları birlikte değerlendirilir.

#### 1.1.2 ERD — mantıksal ilişki taslağı
```mermaid
erDiagram
  users ||--|| user_profiles : owns
  users ||--|| user_onboarding : progresses
  users ||--o{ user_consents : accepts
  users ||--o{ email_verifications : verifies
  users ||--o{ password_resets : resets
  users ||--o{ user_photos : uploads
  users ||--o{ user_gender_identities : identifies
  gender_options ||--o{ user_gender_identities : catalog
  users ||--o{ user_orientation_preferences : selects
  orientation_options ||--o{ user_orientation_preferences : catalog
  users ||--o{ user_relationship_goals : chooses
  relationship_goals ||--o{ user_relationship_goals : catalog
  users ||--o{ user_interests : chooses
  interests ||--o{ user_interests : catalog
  users ||--o{ user_lifestyle : selects
  lifestyle_options ||--o{ user_lifestyle : catalog
  users ||--o{ user_languages : speaks
  profile_languages ||--o{ user_languages : catalog
  users ||--o{ user_prompt_answers : writes
  profile_prompts ||--o{ user_prompt_answers : prompt
  users ||--|| user_preferences : configures
  users ||--|| user_privacy_settings : configures
  users ||--o| user_locations : has
  cities ||--o{ user_locations : locates
  users ||--o{ likes : acts
  users ||--o{ likes : receives
  users ||--o{ blocks : blocks
  users ||--o{ blocks : blocked
  users ||--o{ matches : participant
  users ||--o{ reports : reporter
  users ||--o{ reports : reported
  users ||--o{ premium_entitlements : owns
  users ||--o{ message_requests : sends
  users ||--o{ message_requests : receives
  conversations ||--o{ conversation_members : contains
  users ||--o{ conversation_members : joins
  conversations ||--o{ messages : contains
  users ||--o{ messages : sends
  messages ||--o{ message_attachments : attaches
  users ||--o{ notifications : receives
  users ||--o{ notification_preferences : configures
  users ||--o{ moderation_actions : subject
  admin_users ||--o{ moderation_actions : performs
  users ||--o{ user_sessions : owns
  users ||--o{ account_deletion_requests : requests
  users ||--o{ data_export_requests : requests
```

#### 1.1.3 Tablo sözlüğü — hesap ve profil
| Tablo | Sorumluluk | Anahtar/ilişki ve önemli kurallar |
|---|---|---|
| users (mevcut) | Kimlik, giriş ve hesap durumu | PK id; username/email normalize UNIQUE; password_hash; status; email_verified_at eklenir. |
| user_profiles (mevcut migration) | Kullanıcıya ait profilin tek ana kaynağı | PK/FK user_id → users CASCADE; first/last name, birth_date, bio, occupation, education, city_id; eski avatar_url geçişte korunur. |
| user_onboarding | Taslak adım ve ilerleme | PK/FK user_id → users CASCADE; current_step, completed_steps JSON veya ilişkisel adım tablosu kararı açık; status, updated_at. |
| user_consents | Hukuki metin ve izin kayıtları | PK id; FK user_id → users; consent_type + document_version + accepted_at; geçmiş kayıt güncellenmez, yeni sürüm yeni satır. |
| email_verifications | E-posta doğrulama tokenları | PK id; FK user_id; token_hash UNIQUE; expires_at, used_at; ham token saklanmaz. |
| password_resets | Parola sıfırlama tokenları | PK id; FK user_id; token_hash UNIQUE; expires_at, used_at; ham token saklanmaz. |
| user_sessions | Yenilenebilir oturum/refresh tokenları | PK id; FK user_id; token_hash UNIQUE; expires_at, revoked_at, device metadata; token hash saklanır. |

#### 1.1.4 Tablo sözlüğü — fotoğraf, kimlik ve kataloglar
| Tablo | Sorumluluk | Anahtar/ilişki ve önemli kurallar |
|---|---|---|
| user_photos | Profil fotoğrafı ve moderasyon | PK id; FK user_id; storage_key UNIQUE; mime, byte_size, width, height, sort_order, is_primary, moderation_status; kullanıcı silinince kayıt CASCADE, dosya fiziksel temizliği kuyruk/işlemle. |
| gender_options / user_gender_identities | Cinsiyet kimliği kataloğu ve kullanıcının çoklu seçimi | Katalog PK id + stable code UNIQUE; ilişki tablosu bileşik UNIQUE(user_id, option_id); hassas, varsayılan gizli. |
| orientation_options / user_orientation_preferences | Yönelim seçenekleri ve kullanıcının eşleşme tercihleri | Katalog + kullanıcı-katalog ilişkisi; isteğe bağlı; hassas ve yalnızca eşleşme motoru için gerekli kadar erişim. |
| relationship_goals / user_relationship_goals | İlişki amacı kataloğu ve çoklu seçim | Stable code UNIQUE; ilişki çifti UNIQUE; keşfet uygunluğunda kullanılabilir. |
| interests / user_interests | İlgi alanları ve çoklu seçim | Katalog stable code UNIQUE; user/catalog çifti UNIQUE; katalogda is_active/sort_order. |
| lifestyle_options / user_lifestyle | Yaşam tarzı seçenekleri | Katalog stable code UNIQUE; kullanıcı/katalog UNIQUE; hassas alanlar için visibility veya ayrı privacy kuralı. |
| profile_languages / user_languages | Konuşulan dil kataloğu ve seviye | profile_languages kodu UNIQUE; user_languages UNIQUE(user_id, language_id), proficiency nullable. app_languages ile karıştırılmaz. |
| profile_prompts / user_prompt_answers | Profil soru kataloğu ve yanıtlar | Prompt kodu UNIQUE; kullanıcı/prompt UNIQUE; yanıt uzunluk sınırı ve moderasyon. |

#### 1.1.5 Tablo sözlüğü — tercihler, konum ve etkileşim
| Tablo | Sorumluluk | Anahtar/ilişki ve önemli kurallar |
|---|---|---|
| user_preferences | Keşfet ve eşleşme filtreleri | UNIQUE/FK user_id; min_age, max_age, max_distance_km; tutarlı aralık CHECK/uygulama doğrulaması. |
| user_privacy_settings | Görünürlük ve alan gizliliği | UNIQUE/FK user_id; discoverable DEFAULT true; alan görünürlükleri; engel/moderasyon her zaman üstün. |
| countries / cities | Doğrulanmış ülke/şehir kataloğu | ISO country code UNIQUE; cities için country FK + stable city key; şehir adı tek başına global UNIQUE yapılmaz. |
| user_locations | Özel erişimli yaklaşık konum | UNIQUE/FK user_id; city_id FK; coarse geohash/grid veya yaklaşık koordinat; source, permission_at, updated_at; kesin koordinat API'de asla açılmaz. |
| likes | Like/pass eylemleri | PK id; actor/target FK; CHECK(actor != target); UNIQUE(actor_user_id,target_user_id); action ve created_at; yeniden beğenme davranışı ayrıca tanımlanır. |
| blocks | Engelleme ilişkisi | PK id veya bileşik PK; blocker/blocked FK; CHECK farklı kullanıcı; UNIQUE yönlü çift; karşılıklı görünmezlik sunucuda. |
| matches (mevcut) | Karşılıklı beğeni sonucu eşleşme | Mevcut tablo korunur; user_one_id < user_two_id canonical sırası, UNIQUE çift; iki users FK; status/created_at indeksleri. Mevcut veri migration öncesi normalize edilir. |
| premium_entitlements | Sunucu taraflı premium yetkisi | PK id; FK user_id; provider + provider_reference UNIQUE; status, starts_at, ends_at; entitlement kontrolü backend'de. |

#### 1.1.6 Tablo sözlüğü — mesaj, güvenlik ve yaşam döngüsü
| Tablo | Sorumluluk | Anahtar/ilişki ve önemli kurallar |
|---|---|---|
| message_requests | Eşleşme öncesi ilk mesaj talebi | PK id; sender/recipient FK; pending çift için yinelenen açık istek engeli; status, first_message, responded_at; blok varsa reddedilir. |
| conversations | Sohbet kapsayıcısı | PK id; source (match/request), source_id uygun benzersizlik; status, created_at. |
| conversation_members | Sohbet üyeliği | PK id; FK conversation/user; UNIQUE(conversation_id,user_id); joined_at, last_read_at, left_at. |
| messages | Sohbet mesajları | PK id; FK conversation/sender; body, status, created_at; cursor index(conversation_id,id); üye olmayan gönderemez. |
| message_attachments | Mesaj dosyaları | PK id; FK message; storage_key UNIQUE, MIME/boyut; güvenli medya depolama. |
| notifications | Uygulama içi olaylar | PK id; FK user; type, payload JSON, read_at, created_at; user/read/id indeksi. |
| notification_preferences | Bildirim tercihleri | PK id; FK user; channel/type; UNIQUE(user_id,channel,type). |
| reports (mevcut, genişletilecek) | Kullanıcı/fotoğraf/mesaj şikâyeti | Mevcut reporter/reported FK'leri eklenecek; target_type/target_id, category, details, status; audit/moderasyon ilişkisi. |
| moderation_actions | Moderasyon kararı ve geçmişi | PK id; subject user FK; admin FK; action, reason, expires_at, created_at; geçmiş kayıt korunur. |
| account_deletion_requests | Hesap silme talebi ve bekleme süreci | PK id; FK user; status, requested_at, scheduled_at, completed_at. |
| data_export_requests | Kullanıcı veri dışa aktarma talebi | PK id; FK user; status, requested_at, expires_at, completed_at; dışa aktarma dosyası süreli ve özel erişimli. |

#### 1.1.7 İndeks ve silme politikası ilkeleri
- Her FK alanı için sorgu planına göre indeks; UNIQUE kısıtları iş kuralını DB seviyesinde korur.
- likes: UNIQUE(actor_user_id,target_user_id), ayrıca target_user_id + action + created_at indeks.
- matches: UNIQUE(user_one_id,user_two_id), iki kullanıcı alanı FK; listeleme için user_one/status ve user_two/status indeksleri.
- messages: (conversation_id,id) cursor indeksi; notifications: (user_id,read_at,id); reports: (status,created_at).
- Kullanıcıya ait profil, onboarding, tercihler, fotoğraf metaverisi ve ilişki tabloları hesap silmede CASCADE adayıdır. Fiziksel fotoğraf dosyaları DB transaction'ından ayrı güvenli temizlenir.
- Audit log, moderation_actions ve finansal satın alma kayıtları doğrudan users CASCADE ile silinmez; kullanıcı referansı anonimleştirme/SET NULL ve saklama süresi politikasına göre ele alınır.
- Mesajların ve raporların silinmesi hukuki saklama, güvenlik ve karşı tarafın kayıt bütünlüğü değerlendirilmeden otomatik CASCADE yapılmaz.
- Katalog kayıtları geçmiş kullanıcı seçimlerini bozmamak için hard delete yerine is_active=false ile kapatılır.

#### 1.1.8 Netleştirilmesi gereken teknik kararlar
1. `user_onboarding_steps` ayrı tablo olarak kullanılacak. Her kullanıcı/adım çifti UNIQUE olacak; adım durumu ve tamamlanma zamanı bağımsız saklanacak. Kullanıcı onayı: 13.12.2026.
2. likes tablosunda pass kayıtları kalıcı mı, belirli süre sonra tekrar öneriye izin verilecek mi? İlk modelde aynı yönlü çift tek satır; tekrar eylem UPDATE ve updated_at ile tutulabilir.
3. user_locations kesin koordinat tutacak mı, yalnızca şehir + coarse geohash mi? Gizlilik gereği kesin koordinatı kalıcı tutmamak tercih edilir; cihazdan gelen hassas koordinat işlem belleğinde mesafe hücresine çevrilip atılabilir.
4. conversations source_id yaklaşımı yerine match_id/message_request_id ayrı nullable FK alanları mı? Veri bütünlüğü için ayrı FK alanları daha güvenlidir.
5. Mevcut users.username zorunluluğu korunacak mı, görünen ad ayrı mı? username login/benzersiz handle; user_profiles display_name olarak ayrı tutulabilir.
6. Premium satın alma kayıtları ve entitlement ayrılmalı mı? Ödeme sağlayıcısı belirlendiğinde purchases/transactions tablosu ayrıca modellenmeli.

**Görev 1.1 durumu:** İlk mantıksal ERD ve tablo sözlüğü taslağı notes.md'ye eklendi. İlk açık karar kullanıcı onayıyla kapatıldı: onboarding adımları ayrı `user_onboarding_steps` tablosunda tutulacak. Kalan teknik kararlar sırayla kullanıcıyla netleştirilecek. SQL yazılmadı, veritabanına bağlanılmadı ve mevcut canlı şemada değişiklik yapılmadı.


### 25.8 Kayıt sistemi — backend ve veritabanı

- `web/api/v1/index.php`: POST `?action=register` ve POST `?action=verify-email` uçları mevcut. Kayıt; kullanıcı/e-posta doğrulaması, 18+ kontrolü, parola hash'i, profil, onay kayıtları, onboarding başlangıcı ve süreli tek kullanımlık e-posta kodunu kapsar.
- `web/app/config/config.example.php`: `app.mail_from` örnek ayarı bulunur. Gerçek sunucu ayarı `web/app/config/local.php` içinde tutulur; bu dosya repoya eklenmez.
- Kullanıcı, `002_user_profiles.sql` ve `003_registration_onboarding.sql` migration dosyalarını canlı veritabanına uyguladığını bildirdi.
- Bu iki migration'ın tanımları `web/database/schema.sql` ana şemasına taşındı: `users.email_verified_at`, `user_profiles`, `user_onboarding`, `user_onboarding_steps`, `email_verifications`, `user_consents`.
- Birleştirme sonrası `002_user_profiles.sql` ve `003_registration_onboarding.sql` dosyaları repodan silindi. Yeni kurulumlarda tek kaynak `web/database/schema.sql` dosyasıdır. Bu değişiklik mevcut canlı DB'ye tekrar SQL çalıştırmaz.
- E-posta gönderimi şu anda PHP `mail()` kullanır. Sadece `mail_from` tanımlamak yeterli değildir; hosting üzerinde çalışan bir gönderim servisi gerekir. SMTP yapılandırması ve gerçek teslimat testi bekleniyor.
- Android kayıt ekranı API'ye bağlıdır; fotoğraf seçimi henüz sunucuya yüklenmez. Login/logout, parola kurtarma ve kalan onboarding adımları kapsam dışı/sonraki işlerdir.

**Durum:** Migration tanımları ana şemada birleştirildi ve iki migration dosyası kaldırıldı. E-posta taşıma yapılandırması ve uçtan uca kayıt/doğrulama testi bekliyor.

### 25.9 Android kayıt bağlantısı ve test durumu

- `RegisterActivity` son adımda POST `?action=register` çağrısı yapar; başarılı kayıt cevabından sonra 6 haneli doğrulama kodunu alıp POST `?action=verify-email` çağrısı yapar.
- İngilizce/Türkçe doğrulama ve hata mesajları eklendi.
- Kayıt formu kullanıcı adı, ad/soyad, e-posta, parola, doğum tarihi, bio ve koşul kabulünü API'ye gönderir.
- Fotoğraf seçimi bu bağlantı aşamasında sunucuya yüklenmez.
- Android derlemesi, gerçek cihaz testi ve e-posta teslimat testi kullanıcı tarafından henüz doğrulanmadı. Test sonucu gelmeden kayıt akışı tamamlandı sayılmaz.


### 25.10 TürkTicaret SMTP entegrasyonu

- TürkTicaret'in resmî destek dokümanındaki kimlik doğrulamalı SMTP ayarları esas alındı: `smtp.turkticaret.net`, SSL portu `465`; alternatif STARTTLS portu `587`.
- `web/app/core/mailer.php` eklendi. SMTP AUTH LOGIN, SSL/TLS doğrulaması ve UTF-8 doğrulama e-postası gönderimini yapar.
- Kayıt API'sindeki PHP `mail()` çağrısı kaldırılarak `viondate_send_mail()` ile değiştirildi.
- `config.example.php` içine SMTP alanları eklendi. Gerçek SMTP parolası yalnızca sunucudaki `web/app/config/local.php` içinde tutulmalı; GitHub'a kesinlikle eklenmemeli.
- Sunucu `local.php` için gereken `app` ayarları:
  - `mail_from` = `support@mobilprof.store`
  - `smtp_host` = `smtp.turkticaret.net`
  - `smtp_port` = `465`
  - `smtp_encryption` = `ssl`
  - `smtp_username` = `support@mobilprof.store`
  - `smtp_password` = e-posta hesabının gerçek parolası
- SMTP kimlik bilgisi bu oturumda mevcut olmadığı ve sunucudaki `local.php` dosyasına erişim bulunmadığı için gerçek gönderim testi yapılmadı. Bu nedenle SMTP entegrasyonu kodlandı; canlı teslimat doğrulanmadı.

### 25.11 Android — temel ana sayfa ve profil arayüzü

- HomeActivity ve activity_home.xml eklendi. İlk sürümde sade keşfet alanı, boş durum açıklaması ve profil ekranına geçiş bulunur.
- ProfileActivity ve activity_profile.xml eklendi. Profil özeti, biyografi, fotoğraflar, profil bilgileri ve ayarlar için temel bölümler oluşturuldu.
- Ana sayfa ve profil arasında alt gezinme eklendi. Beğeniler ve mesajlar sekmeleri şimdilik yer tutucudur.
- Metinler İngilizce ve Türkçe Android kaynaklarına eklendi.
- Bu commit yalnızca arayüz iskeletidir. Login API/oturum henüz mevcut olmadığı için giriş sonrası yönlendirme, gerçek kullanıcı verisi, profil düzenleme, fotoğraf yükleme ve keşfet API bağlantısı bağlanmadı.
- Veritabanı veya canlı sunucu üzerinde değişiklik yapılmadı.


### 25.12 Android giriş, oturum ve yönlendirme

- POST action=login: e-posta/parola doğrulaması, e-posta doğrulama ve hesap durumu kontrolü, başarısız deneme sınırı ve 30 günlük rastgele bearer token üretimi.
- user_sessions tablosunda yalnızca SHA-256 token özeti saklanır; ham token Android özel SharedPreferences alanında tutulur.
- GET action=me Bearer token ile oturumu doğrular; POST action=logout tokenı iptal eder.
- Android giriş başarılı olduğunda oturum kaydedilir ve geri gezinme yığını temizlenerek HomeActivity açılır. Uygulama yeniden başlatıldığında kayıtlı oturum ana sayfaya yönlendirilir; HomeActivity sunucuda oturumu doğrular, geçersiz oturumu temizleyip giriş ekranına döner.
- E-posta doğrulaması tamamlanan kayıt akışı, e-posta alanı doldurulmuş LoginActivity'ye yönlendirilir. Kullanıcı parolasıyla giriş yaptığında ana sayfa açılır.
- Canlı DB için 004_user_sessions.sql migration'ı bir kez uygulanmalıdır. Canlı DB migration'ı çalıştırılmadan giriş akışı canlıda tamamlanmış sayılmaz.
