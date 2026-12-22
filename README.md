# Kaydet

Android'de birçok uygulama "Kaydet" yerine yalnızca **Paylaş** menüsünü açar. Kaydet bu menüye
bir seçenek ekler: dosyayı paylaşıp **Kaydet**'e dokunduğunuzda dosya, adı ve uzantısı korunarak
telefonun **İndirilenler/Kaydet** klasörüne kaydedilir. Ekran açılmaz, soru sorulmaz.

- Depolama izni istemez (Android'in MediaStore yolu kullanılır).
- İnternet izni yoktur; dosyalarınız telefondan çıkmaz.
- Tek dosya, çoklu dosya, her tür dosya (PDF, foto, video, ses, APK, ZIP…).
- Aynı adda dosya varsa `ad (1).pdf` diye kaydeder; üzerine yazmaz.
- Büyük dosyalarda ilerleme bildirimi ve **İptal** düğmesi; bitince **Kaydedildi · Aç** bildirimi.
- Hata olursa nedenini söyler (izin verilmedi, yer kalmadı, dosya bulunamadı…).
- Paylaşılan metni (not, bağlantı) `.txt` dosyası olarak kaydeder (ayardan kapatılabilir).
- Kaydetme yeri seçilebilir: İndirilenler/Kaydet, kendi seçtiğiniz bir klasör ya da her seferinde sor.
- Uygulama ekranında son 30 kaydedilenin listesi; dokununca açılır.
- Sonuç bildiriminde hızlı eylemler: **Yeniden adlandır** (bildirimin içinden yazarak; uzantı
  yazılmazsa eskisi korunur), **Klasörde göster** ve **Geri al**. Geri al yalnızca Kaydet'in o an
  kaydettiği dosyaları siler; başka hiçbir dosyaya dokunmaz.

Android 10 ve üstü gerekir. Galaxy S25+ (One UI) hedeflenerek yazıldı.

Arayüz Türkçe ve İngilizce (telefon dili Türkçeyse Türkçe). Android 12+'ta renkler duvar kâğıdından
gelir (Material You), açık/koyu temaya uyar. Büyük yazı boyutunda ve TalkBack ile kullanılabilir:
bölüm başlıkları başlık olarak okunur, tüm düğmeler en az 48 dp, son kaydedilenler satırları
"ad, konum, zaman" diye okunur.

## Kurulum

En son APK: `https://github.com/iwillcodesomething/kaydet/releases/latest/download/kaydet.apk`

Repo özel olduğu için bu bağlantı yalnızca repoya erişimi olan GitHub hesabıyla giriş yapılmış
tarayıcıda çalışır. Kurulum ve deneme adımları: [docs/S25-DENEME.md](docs/S25-DENEME.md).

## Kullanım

1. Herhangi bir uygulamada dosyayı açın ve **Paylaş**'a dokunun.
2. Listeden **Kaydet**'i seçin.
3. Dosya *Dosyalarım › İndirilenler › Kaydet* altında. Bildirimdeki **Aç** ile hemen açabilirsiniz.

### Paylaşım menüsünde en üste almak

- **Doğrudan paylaşım satırı:** Kaydet'i bir kez kullandıktan (ya da uygulamayı bir kez açtıktan)
  sonra paylaşım menüsünün en üstündeki kişiler/kısayollar satırında **İndirilenler'e kaydet**
  görünür. Android bu satırı kullanım sıklığına göre sıralar; sık kullandıkça öne gelir.
- **One UI'da sabitleme:** Paylaşım menüsünde **Kaydet** simgesine uzun basın ve **Sabitle**'yi
  seçin. Kaydet artık uygulama listesinin başında durur. Sabitlemeyi kaldırmak için yine uzun basın.

Bildirim izni vermezseniz uygulama yine çalışır; sonucu kısa bir yazıyla (Toast) gösterir.
İzni uygulama ekranındaki **Bildirimlere izin ver** düğmesiyle verebilirsiniz.

## Hızlı erişim

- **Hızlı Ayarlar kutucuğu:** Bildirim panelini aşağı çekin › kalem (düzenle) › **Kaydet**
  kutucuğunu panele sürükleyin. Dokununca "Panodakini kaydet" penceresi açılır: panodaki metni
  `.txt` olarak ya da panodaki dosyayı kaydeder. Pano yalnızca bu pencere öndeyken okunur ve
  **Kaydet**'e basmadan hiçbir şey kaydedilmez; arka planda pano okunmaz. Kutucuğa uzun basmak
  ayarları açar.
- **Uygulama kısayolları:** Kaydet simgesine uzun basın: *Panodakini kaydet*, *İndirilenler*,
  *Son kaydedilenler*. Kısayolu ana ekrana sürükleyebilirsiniz.
- **Tablet (Tab S10+):** Geniş ekranda ayarlar solda, son kaydedilenler sağda iki sütun görünür.

## Ayarlar (uygulama simgesine dokunun)

- **Nereye kaydedilsin?**
  - *İndirilenler/Kaydet (önerilen):* izin gerektirmez, hiçbir şey sormaz.
  - *Seçtiğim klasör:* telefonun klasör seçicisiyle bir klasör seçersiniz; dosyalar hep oraya gider.
    Klasör silinirse ya da erişim kalkarsa Kaydet uyarır ve İndirilenler/Kaydet'e kaydeder.
  - *Her seferinde sor:* tek dosyada "Farklı kaydet" ekranı açılır (klasörü ve adı siz seçersiniz),
    birden çok dosyada klasör seçici açılır. Seçici bir dahaki sefere son klasörde açılır.
    Android, İndirilenler klasörünün kendisini klasör olarak seçtirmez; içinde bir alt klasör seçin
    ya da oluşturun. Tek dosyada bu kısıt yoktur.
- **Alt klasörlere ayır (varsayılan kapalı):** *Türe göre* seçilirse dosyalar kaydetme yerinin
  içinde Resimler, Videolar, Sesler, Belgeler, Arşivler, Uygulamalar ya da Diğer klasörüne gider.
  *Paylaşan uygulamaya göre* seçilirse WhatsApp, Chrome gibi uygulama adıyla klasörlenir; uygulama
  anlaşılamazsa dosya ana klasöre gider. "Her seferinde sor"da uygulanmaz. Kapalıyken davranış
  önceki sürümlerle aynıdır.
- **Aynı dosya zaten kayıtlıysa:** *Yine kaydet* (varsayılan, yeni ada "(1)" eklenir), *Kaydetme,
  haber ver* ya da *Kaydet, bildirimde sor* ("Yeni kopyayı sil" ve "Öncekini aç" düğmeleriyle).
  Aynı dosya: Kaydet'in daha önce kaydettiği, hâlâ duran ve boyutu ile SHA-256 özeti birebir aynı
  olan dosya. Özet kopyalama sırasında hesaplanır; dosya ikinci kez okunmaz. Ölçüm: 500 MB'ta
  özet hesabı sunucu işlemcisinde ~0,4 sn ekledi; S25+'ta tahminen 0,3-0,8 sn (telefonda ölçülmedi).
- **Paylaşılan metni .txt olarak kaydet:** açıkken bir not ya da bağlantı paylaşıp Kaydet'i seçince
  metin, konusundan ya da ilk satırından adlandırılmış bir `.txt` dosyası olur. Paylaşımda dosya da
  varsa metin açıklama sayılır ve ayrıca kaydedilmez.
- **Son kaydedilenler:** son 30 kayıt; dokununca dosya açılır. *Listeyi temizle* dosyaları silmez.

## Tarayıcılar indirirken neden paylaşım açılıyor?

Tarayıcıda bir bağlantıya dokununca dosya bazen indirilmek yerine açılıyor ya da paylaşım menüsü
geliyorsa, bu tarayıcının ayarından kaynaklanabilir:

- **Chrome:** Ayarlar › İndirilenler bölümünde "dosyaların nereye kaydedileceğini sor" seçeneği
  açıksa her indirmede konum sorar. Kapatırsanız doğrudan İndirilenler'e iner.
- **Samsung Internet:** Ayarlar › Siteler ve indirmeler bölümündeki indirme seçeneklerinde
  "indirmeden önce sor" benzeri ayarı kapatın.

Menü adları tarayıcı sürümüne göre biraz değişebilir. Tarayıcı dosyayı yine de yalnızca
paylaşmayı öneriyorsa, paylaş › **Kaydet** yolu her zaman çalışır.

## Teknik

- Kotlin, harici kütüphane yok (APK ~85 KB).
- `ShareActivity`: ekransız aktivite (`Theme.NoDisplay`); `ACTION_SEND` / `ACTION_SEND_MULTIPLE`,
  tüm MIME türleri. Dosyalara erişim iznini `SaveService`'e devredip hemen kapanır.
- `SaveService`: `dataSync` türünde ön plan servisi; kopyalamayı arka planda yapar.
- `core/SaveEngine`: ad belirleme, kopyalama, hata sınıflandırma. Android'den bağımsız,
  JVM birim testleriyle sınanır (`./gradlew testDebugUnitTest`).
- Ad yoksa `kaydet_YYYYAAGG_SSDDss.uzantı`; uzantıyı MIME türünden alır.
- Klasör seçimi ve "her seferinde sor" Android'in Storage Access Framework'üyle çalışır; izinler
  kalıcı alınır, artık gerekmeyenler bırakılır.
- Güvenlik: yalnızca başka uygulamaların `content://` adresleri kabul edilir (`file://` ve
  uygulamanın kendi dosyaları reddedilir).

## Yayın

1.0 için Play/GitHub seçenekleri, Veri güvenliği taslağı ve mağaza metinleri: [docs/YAYIN.md](docs/YAYIN.md).
Gizlilik politikası: [docs/GIZLILIK.md](docs/GIZLILIK.md). Sürüm geçmişi: [CHANGELOG.md](CHANGELOG.md).

## Derleme

```
./gradlew testDebugUnitTest lintDebug assembleRelease   # APK
./gradlew bundleRelease                                  # Play için AAB
```

`signing.properties` dosyası yoksa release APK debug anahtarıyla imzalanır.

Testler iki katmanlı: `core/` için saf JVM testleri, Android tarafı (paylaşım intent'i, URI
okuma, ayarlar, servise izin devri) için Robolectric testleri. Robolectric yalnızca testte kullanılır,
APK'ye girmez.

## CI ve otomatik sürüm

`.github/workflows/ci.yml` her gönderimde test, lint ve derleme yapar:

- **Dallar ve PR'lar:** APK, iş akışı sayfasında *Artifacts* altında önizleme olarak durur (14 gün).
- **main:** `versionName` için `v<sürüm>` etiketi yoksa GitHub Release açılır ve `kaydet.apk`
  yüklenir. README'deki sabit bağlantı bu Release'i gösterir.

Özel repolarda Actions dakikaları kotaya tabidir; kota doluysa iş akışı çalışmaz.

### Kalıcı imza (isteğe bağlı, repo sahibinin adımı)

Sürümlerin birbirinin üstüne güncelleme olarak kurulması için hep aynı anahtarla imzalanmaları
gerekir. Repo ayarlarında *Secrets and variables › Actions* altına şu dört secret eklenirse CI
onlarla imzalar:

| Secret | İçerik |
|---|---|
| `KAYDET_KEYSTORE_B64` | `.jks` dosyasının base64 hâli (`base64 -w0 kaydet.jks`) |
| `KAYDET_STORE_PASSWORD` | anahtar deposu parolası |
| `KAYDET_KEY_ALIAS` | anahtar adı |
| `KAYDET_KEY_PASSWORD` | anahtar parolası |

Anahtar oluşturmak için:
`keytool -genkeypair -keystore kaydet.jks -alias kaydet -keyalg RSA -keysize 4096 -validity 36500`

Secret yoksa CI her çalışmada geçici bir debug anahtarı kullanır; o APK önceki sürümlerin üstüne
kurulmaz, önce eskisini kaldırmak gerekir.
