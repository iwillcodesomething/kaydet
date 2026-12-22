# Galaxy S25+ üzerinde deneme

Bu sürüm bir telefonda **denenmedi**; yalnızca derlendi ve birim testleri geçti.
Aşağıdaki adımlar 10-15 dakika sürer.

## 1. Kurulum

1. Telefonda tarayıcıyla GitHub'a, repoya erişimi olan hesapla giriş yapın.
2. Şu bağlantıyı açın: `https://github.com/iwillcodesomething/kaydet/releases/latest/download/kaydet.apk`
3. İndirilen `kaydet.apk`'ye dokunun. "Bilinmeyen uygulamaları yükle" izni sorulursa tarayıcıya izin verin.
4. Play Koruma uyarı verirse **Yine de yükle**'yi seçin (uygulama Play Store'dan gelmediği için).

## 2. Denemeler

Her denemede sonucu *Dosyalarım › İndirilenler › Kaydet* klasöründe kontrol edin.

| # | Ne yapılır | Beklenen |
|---|---|---|
| 1 | Galeri'de bir fotoğraf › Paylaş › Kaydet | Fotoğraf aynı adla kaydedilir, "Kaydedildi · Aç" bildirimi gelir |
| 2 | Galeri'de 3-4 foto seçin › Paylaş › Kaydet | "4 dosya kaydedildi" bildirimi |
| 3 | WhatsApp'ta bir PDF › Paylaş › Kaydet | PDF orijinal adıyla kaydedilir |
| 4 | Aynı dosyayı iki kez kaydedin | İkincisi `ad (1).uzantı` olur, ilki silinmez |
| 5 | 500 MB+ bir video › Paylaş › Kaydet | Bildirimde ilerleme çubuğu ve İptal düğmesi; bitince Aç |
| 6 | 5. adımda İptal'e dokunun | "Kaydetme iptal edildi"; yarım dosya kalmaz |
| 7 | Ekran görüntüsü alıp önizlemeden Paylaş › Kaydet (adı olmayan dosya) | `kaydet_YYYYAAGG_SSDDss.png` gibi bir ad |
| 8 | Bir web sayfasının bağlantısını paylaşın › Kaydet | Bağlantı `.txt` dosyası olarak kaydedilir |
| 9 | Bildirim iznini kapatın, 1. adımı tekrarlayın | Bildirim yerine kısa yazı (Toast) görünür |
| 10 | Bildirimdeki **Aç** | Dosya uygun uygulamada açılır |
| 11 | (V1) Bir kez kaydettikten sonra paylaşım menüsünü yeniden açın | Üstteki doğrudan paylaşım satırında "İndirilenler'e kaydet" görünür (görünmezse bir-iki kaydetme daha yapın) |
| 12 | (V1) O kısayola dokunun | Dosya normal Kaydet gibi kaydedilir |
| 13 | (V1) Paylaşım menüsünde Kaydet'e uzun basın › Sabitle | Kaydet listenin başına geçer |
| 14 | (V2) Kaydet'i açın › "Seçtiğim bir klasör…" › örn. Documents içinde yeni klasör › Bu klasörü kullan | Ayar "Seçtiğim klasör: Documents/…" olur |
| 15 | (V2) 14'ten sonra bir dosya paylaşıp Kaydet | Dosya o klasöre gider; bildirimde konum yazar |
| 16 | (V2) Seçili klasörü Dosyalarım'dan silin, tekrar bir dosya kaydedin | "Seçili klasöre erişim kalmadı…" uyarısı, dosya İndirilenler/Kaydet'e gider |
| 17 | (V2) "Her seferinde sor" › tek dosya paylaşıp Kaydet | "Farklı kaydet" ekranı açılır; ad değiştirilebilir |
| 18 | (V2) "Her seferinde sor" › 3 dosya paylaşıp Kaydet | Klasör seçici açılır; üçü de seçilen klasöre gider |
| 19 | (V2) "Her seferinde sor"da seçiciyi geri tuşuyla kapatın | "Kaydetme iptal edildi" |
| 20 | (V2) Kaydet'i açın › Son kaydedilenler | Son kayıtlar görünür, dokununca dosya açılır |
| 21 | (V2) "Paylaşılan metni .txt olarak kaydet"i kapatıp bir metin paylaşın | Kaydedilmez, ayarı hatırlatan mesaj çıkar |

### 0.5.0 ek denemeler (saha düzeltmeleri)

| # | Ne yapılır | Beklenen |
|---|---|---|
| 22 | Google Fotoğraflar'da yalnızca bulutta duran eski bir fotoğraf › Paylaş › Kaydet | İndirilip kaydedilir; bağlantı koparsa yarım dosya kalmaz, neden yazar |
| 23 | 1 GB+ video kaydederken ekranı kilitleyin | Kopyalama durmadan biter |
| 24 | Kopyalama sürerken uygulamayı son uygulamalardan kaydırıp kapatın, sonra tekrar kaydedin | Yarım dosya en geç bir saat sonra temizlenir; yeni kayıt sorunsuz |
| 25 | Dosyalarım ya da bir dosya yöneticisinden bir ses dosyası paylaşın | Orijinal adıyla kaydedilir |

### 0.6.0 ek denemeler (akıllı klasörleme)

| # | Ne yapılır | Beklenen |
|---|---|---|
| 26 | Kaydet'i açın › Alt klasörlere ayır › Türe göre; bir foto ve bir PDF kaydedin | Download/Kaydet/Resimler ve Download/Kaydet/Belgeler'e gider |
| 27 | Paylaşan uygulamaya göre; WhatsApp'tan bir dosya kaydedin | Download/Kaydet/WhatsApp'a gider (uygulama anlaşılamazsa Download/Kaydet'e) |
| 28 | Ayar "Ayırma"dayken bir dosya kaydedin | 0.5.0'daki gibi doğrudan Download/Kaydet'e gider |

### 0.7.0 ek denemeler (bildirim eylemleri)

| # | Ne yapılır | Beklenen |
|---|---|---|
| 29 | Bir PDF kaydedin › bildirimde **Yeniden adlandır** › "Aralık faturası" yazıp gönderin | Dosya "Aralık faturası.pdf" olur; son kaydedilenler listesi de güncellenir |
| 30 | Bildirimde **Klasörde göster** | Dosyanın klasörü açılır (açılamazsa İndirilenler) |
| 31 | 3 foto kaydedin › bildirimde **Geri al** | "Geri alındı: 3 dosya silindi"; başka dosya silinmez |

### 0.8.0 ek denemeler (yinelenen dosya)

| # | Ne yapılır | Beklenen |
|---|---|---|
| 32 | Ayar "Kaydetme, haber ver"; aynı fotoğrafı iki kez kaydedin | İkincisinde "Zaten kayıtlı (1)" bildirimi, yeni dosya oluşmaz |
| 33 | Ayar "Kaydet, bildirimde sor"; aynı PDF'i iki kez kaydedin | "Kaydedildi, ama bu dosya zaten vardı"; **Yeni kopyayı sil** ikinci kopyayı siler |
| 34 | İlk kopyayı Dosyalarım'dan silin, aynı dosyayı tekrar kaydedin | Yinelenen sayılmaz, normal kaydedilir |
| 35 | 500 MB+ video kaydedin; süreyi 0.7.0 ile karşılaştırın | Fark en fazla ~1 saniye olmalı |

### 0.9.0 ek denemeler (hızlı erişim)

| # | Ne yapılır | Beklenen |
|---|---|---|
| 36 | Hızlı Ayarlar › düzenle › Kaydet kutucuğunu ekleyin; bir metin kopyalayıp kutucuğa dokunun | "Panodaki metin .txt olarak kaydedilsin mi?" penceresi; Kaydet'e basınca kaydedilir |
| 37 | Aynı pencerede Vazgeç | Hiçbir şey kaydedilmez |
| 38 | Kaydet simgesine uzun basın › İndirilenler / Son kaydedilenler | İlgili ekran açılır |
| 39 | Tab S10+'ta uygulamayı açın (yatay) | Ayarlar solda, son kaydedilenler sağda |

### 0.10.0 ek denemeler (arayüz ve erişilebilirlik)

| # | Ne yapılır | Beklenen |
|---|---|---|
| 40 | Duvar kâğıdını değiştirip Kaydet'i açın | Seçim düğmelerinin rengi duvar kâğıdına uyar |
| 41 | Koyu temaya geçin | Ekran koyu, yazılar okunaklı |
| 42 | Ayarlar › Ekran › Yazı tipi boyutu en büyük | Yazılar taşmaz, kaydırılabilir |
| 43 | TalkBack'i açın, uygulamada gezin | Başlıklar "başlık" diye okunur; son kaydedilen satırı ad, konum ve zamanla okunur |
| 44 | Telefon dilini İngilizce yapın | Arayüz ve bildirimler İngilizce |

### 1.0.0 son kontrol

| # | Ne yapılır | Beklenen |
|---|---|---|
| 45 | 0.10.0'ın üstüne 1.0.0'ı kurun | Ayarlar ve son kaydedilenler korunur |
| 46 | 1-10 arası temel adımları bir kez daha yapın | Hepsi çalışır (Android 16 hedefine geçişte gerilemeyi yakalamak için) |

## 3. Sorun çıkarsa

Hangi adımda, hangi uygulamadan paylaşırken ve ekranda ne yazdığını bildirin. Ekran görüntüsü
yeterli olur.
