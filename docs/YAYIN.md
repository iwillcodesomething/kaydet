# 1.0 ve yayın kararı

Kaydet 1.0.0 teknik olarak yayına hazır: `./gradlew bundleRelease` Play için AAB, `assembleRelease`
APK üretir. targetSdk/compileSdk 36 (Android 16); Google Play, 31 Ağustos 2026'dan beri yeni
uygulamalarda en az API 36 istiyor.

Aşağıdaki adımların hepsi repo sahibinin kararı ve işidir; hiçbiri otomatik yapılmadı.

## Seçenek A: Yalnızca GitHub (APK)

- En hızlısı. Kurulum "bilinmeyen kaynak" izniyle, Play Koruma uyarısı çıkabilir.
- Sürümlerin üst üste kurulması için kalıcı imza anahtarı gerekir (README › Kalıcı imza).
- Repo özel kaldıkça indirme bağlantısı yalnızca repoya erişimi olanlara çalışır.

## Seçenek B: Google Play

1. **Geliştirici hesabı:** play.google.com/console, tek seferlik kayıt ücreti, kimlik doğrulama.
2. **Kapalı test şartı:** Kasım 2023'ten sonra açılan kişisel hesaplarda, üretime çıkmadan önce en
   az 12 test kullanıcısının 14 gün kesintisiz kapalı testte olması gerekiyor. Takvime en az 2-3
   hafta eklenmeli.
3. **İmza:** Play App Signing açılır; yerelde bir *yükleme anahtarı* oluşturulur (README'deki
   keytool komutu) ve AAB onunla imzalanır. Anahtar ve parolalar repoya konmaz.
4. **Mağaza kaydı:** aşağıdaki metin taslakları, en az 2 ekran görüntüsü (S25+'tan alınabilir),
   512×512 simge, 1024×500 öne çıkan görsel.
5. **Uygulama içeriği formları:**
   - *Gizlilik politikası:* `docs/GIZLILIK.md` herkese açık bir adreste yayımlanmalı (repo özel
     olduğu için GitHub bağlantısı işe yaramaz; GitHub Pages ya da başka bir sayfa gerekir).
   - *Veri güvenliği:* aşağıdaki taslak.
   - *Ön plan servisi izni:* Android 14+ hedefleyen uygulamalar için Play, `dataSync` türünü neden
     kullandığınızı soruyor. Açıklama taslağı aşağıda; Play kısa bir video isteyebilir.
   - *İçerik derecelendirmesi* anketi, *hedef kitle* (13+ önerilir), reklam yok.
6. **Kapalı test → üretim** başvurusu.

### Veri güvenliği (Data safety) taslağı

| Soru | Cevap |
|---|---|
| Uygulama kullanıcı verisi topluyor ya da paylaşıyor mu? | Hayır |
| Veri aktarımda şifreleniyor mu? | Uygulanmaz (veri aktarımı yok, internet izni yok) |
| Kullanıcı verilerinin silinmesini isteyebilir mi? | Uygulanmaz (veri toplanmıyor); yerel liste uygulamadan temizlenebilir |
| Bağımsız güvenlik incelemesi | Hayır |

Not: Kaydedilen dosyalar ve yerel liste yalnızca cihazda kaldığı için Play tanımına göre "toplanan
veri" sayılmaz.

### Ön plan servisi açıklaması (taslak)

> Kaydet, kullanıcı paylaşım menüsünden bir dosyayı kaydetmeyi seçtiğinde dosyayı başka bir
> uygulamadan cihazın depolama alanına kopyalar. Büyük dosyalarda (ör. videolar) kopyalama birkaç
> dakika sürebileceği ve kullanıcı uygulamadan hemen ayrıldığı için `dataSync` türünde ön plan
> servisi kullanılır. Servis yalnızca kullanıcının başlattığı kopyalama süresince çalışır, ilerleme
> bildirimi gösterir ve iptal edilebilir.

### Mağaza metinleri (taslak)

**Kısa açıklama (TR, 80 karakter):** Paylaş menüsünden tek dokunuşla İndirilenler'e kaydet.
**Short description (EN):** Save any shared file to Downloads in one tap.

**Uzun açıklama (TR):**
Android'de birçok uygulama dosyayı kaydetmek yerine yalnızca paylaşmayı önerir. Kaydet bu menüye
bir seçenek ekler: Paylaş › Kaydet, dosya adı ve uzantısıyla İndirilenler/Kaydet klasörüne iner.

• İzin istemez, internet izni yoktur; dosyalarınız telefonunuzdan çıkmaz
• Tek dosya, çoklu dosya, foto, video, PDF, APK, metin
• İstediğiniz klasör ya da her seferinde sor
• Türe ya da paylaşan uygulamaya göre alt klasörler (isteğe bağlı)
• Bildirimden yeniden adlandır, klasörde göster, geri al
• Aynı dosyayı ikinci kez kaydetmeme seçeneği
• Hızlı Ayarlar kutucuğu ile panodakini kaydet
• Türkçe ve İngilizce, koyu tema, Material You, TalkBack desteği

**Long description (EN):**
Many Android apps only offer to share a file, not to save it. Kaydet adds a choice to the share
menu: Share › Kaydet saves the file with its name and extension to Downloads/Kaydet.

• No permissions to grant and no internet access: your files never leave your phone
• Single or multiple files: photos, videos, PDFs, APKs, text
• Your own folder, or ask every time
• Optional subfolders by type or by sharing app
• Rename, show in folder and undo right from the notification
• Option to skip files you already saved
• Quick Settings tile to save the clipboard
• English and Turkish, dark theme, Material You, TalkBack support

## Kapsam dışı

- **Bağlantıdan indirme (URL'den dosya):** INTERNET izni gerektirir; repo sahibi açıkça isterse
  ayrı bir sürümde, varsayılan kapalı olarak eklenir.
