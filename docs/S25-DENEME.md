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
| 8 | Bir web sayfasının bağlantısını paylaşın › Kaydet | "Bu paylaşım bir dosya değil, metin…" mesajı (metin kaydetme sonraki sürümde) |
| 9 | Bildirim iznini kapatın, 1. adımı tekrarlayın | Bildirim yerine kısa yazı (Toast) görünür |
| 10 | Bildirimdeki **Aç** | Dosya uygun uygulamada açılır |
| 11 | (V1) Bir kez kaydettikten sonra paylaşım menüsünü yeniden açın | Üstteki doğrudan paylaşım satırında "İndirilenler'e kaydet" görünür (görünmezse bir-iki kaydetme daha yapın) |
| 12 | (V1) O kısayola dokunun | Dosya normal Kaydet gibi kaydedilir |
| 13 | (V1) Paylaşım menüsünde Kaydet'e uzun basın › Sabitle | Kaydet listenin başına geçer |

## 3. Sorun çıkarsa

Hangi adımda, hangi uygulamadan paylaşırken ve ekranda ne yazdığını bildirin. Ekran görüntüsü
yeterli olur.
