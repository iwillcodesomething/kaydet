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

Android 10 ve üstü gerekir. Galaxy S25+ (One UI) hedeflenerek yazıldı.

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

## Ayarlar (uygulama simgesine dokunun)

- **Nereye kaydedilsin?**
  - *İndirilenler/Kaydet (önerilen):* izin gerektirmez, hiçbir şey sormaz.
  - *Seçtiğim klasör:* telefonun klasör seçicisiyle bir klasör seçersiniz; dosyalar hep oraya gider.
    Klasör silinirse ya da erişim kalkarsa Kaydet uyarır ve İndirilenler/Kaydet'e kaydeder.
  - *Her seferinde sor:* tek dosyada "Farklı kaydet" ekranı açılır (klasörü ve adı siz seçersiniz),
    birden çok dosyada klasör seçici açılır. Seçici bir dahaki sefere son klasörde açılır.
    Android, İndirilenler klasörünün kendisini klasör olarak seçtirmez; içinde bir alt klasör seçin
    ya da oluşturun. Tek dosyada bu kısıt yoktur.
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

## Derleme

```
./gradlew testDebugUnitTest assembleRelease
```

`signing.properties` dosyası yoksa release APK debug anahtarıyla imzalanır.
