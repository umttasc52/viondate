# AraçBaşı Web

Bu klasör cPanel web köküne FTP ile yayınlanan uygulama köküdür. Dosyaları görevlerine göre ayır; mevcut public URL'leri ve yönlendirmeleri koru.

## Klasör haritası

```text
web/
├── index.php                 # Ana sayfa / giriş noktası
├── giris.php                 # Kullanıcı girişi
├── kayit.php                 # Kullanıcı kaydı
├── hesabim.php               # Kullanıcı hesabı
├── cikis.php                 # Oturum kapatma işlemi
├── cikis-onay.php            # Çıkış onay ekranı
├── admin/                    # Yönetim paneli ve admin yetkilendirmesi
├── api/                      # JSON API uç noktaları
├── config/                   # Uygulama yapılandırması (gizli bilgiler web dışında)
├── database/                 # SQL şeması ve veritabanı belgeleri
├── includes/                 # Birden fazla sayfanın kullandığı PHP parçaları
└── assets/
    ├── css/
    │   ├── site.css          # CSS giriş dosyası; import sırasını yönetir
    │   ├── base.css          # Temel tasarım ve ana sayfa
    │   ├── auth.css          # Giriş, kayıt ve hesap ekranları
    │   └── navigation.css    # Ortak alt menü
    └── js/
        ├── site.js           # JS başlangıç noktası
        └── modules/
            ├── listing-search.js
            ├── favorites.js
            └── search-tabs.js
```

## Kod düzeni

- Yeni ortak PHP fonksiyonları ve tekrar kullanılan arayüz parçaları `includes/` içine eklenir.
- Veritabanı bağlantısı yalnızca `config/database.php` üzerinden alınır. Gerçek DB parolası `web/` dışında tutulur.
- CSS sayfaları `base.css`, `auth.css`, `navigation.css` dosyalarını ayrı ve sürüm numaralı bağlantılarla yükler. `site.css` geriye dönük tek dosya bağlantısı için manifest olarak korunur. Değişiklik ilgili modülde yapılır.
- JavaScript davranışları tek sorumluluklu modüllere ayrılır. Yeni modül `assets/js/modules/` altında oluşturulur ve `site.js` içinden başlatılır.
- Sayfa adreslerini bozmamak için kökteki mevcut PHP dosyaları şimdilik taşınmaz. Yeni sayfalar mevcut temiz URL kuralıyla yayınlanır.
- Admin ve API kodları kendi klasörlerinde kalır. Admin erişim kontrolü her korumalı endpoint'te sunucu tarafında yapılır.

## Yayınlama ve güvenlik

Apache mod_rewrite PHP sayfalarını `.php` uzantısı olmadan yayınlar. Eski GET/HEAD `.php` adresleri temiz URL'ye yönlendirilir. FTP workflow'u yalnızca `web/` içeriğini `FTP_SERVER_DIR` hedefine gönderir.

Veritabanı kimlik bilgileri public web kökünün dışında bulunmalıdır. SQL dosyaları doğrudan web üzerinden sunulmamalıdır. Değişiklik sonrası ana sayfa, giriş/kayıt, hesap, admin ve API sağlık kontrolü test edilmelidir.
